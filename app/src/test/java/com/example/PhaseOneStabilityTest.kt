package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackupPrefs
import com.example.data.BackupSerializer
import com.example.data.DeckEntity
import com.example.data.FeynmanTopicEntity
import com.example.data.FlashcardEntity
import com.example.data.SpacedRepetition
import com.example.data.StudyDatabase
import com.example.data.StudyRepository
import com.example.data.SubjectEntity
import com.example.data.SubjectFilter
import com.example.data.encodeKeyPoints
import com.example.ui.StudyUiState
import com.example.ui.StudyViewModel
import com.example.ui.components.AppTab
import com.example.ui.screens.resolveSwipeAnswer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PhaseOneStabilityTest {

    private lateinit var context: Context
    private lateinit var database: StudyDatabase
    private lateinit var repository: StudyRepository
    private lateinit var backupPrefs: BackupPrefs
    private val testDispatcher = UnconfinedTestDispatcher()
    private var fakeNowMillis: Long = 1_750_000_000_000L

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("lumen_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(context, StudyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = StudyRepository(database)
        backupPrefs = BackupPrefs(context)
        fakeNowMillis = 1_750_000_000_000L
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun createViewModel(): StudyViewModel {
        return StudyViewModel(
            repository = repository,
            backupPrefs = backupPrefs,
            clock = { fakeNowMillis }
        )
    }

    private suspend fun awaitState(
        vm: StudyViewModel,
        predicate: (StudyUiState) -> Boolean
    ): StudyUiState = withTimeout(5_000L) {
        vm.uiState.first(predicate)
    }

    // --- 1. Swipe resolution (screen-space horizontal drag) ---

    @Test
    fun resolveSwipeAnswer_mapsRightTrueLeftFalseAndMiddleNull() {
        val threshold = 105f
        assertEquals(true, resolveSwipeAnswer(105f, threshold))
        assertEquals(true, resolveSwipeAnswer(220f, threshold))
        assertEquals(false, resolveSwipeAnswer(-105f, threshold))
        assertEquals(false, resolveSwipeAnswer(-240f, threshold))
        assertNull(resolveSwipeAnswer(0f, threshold))
        assertNull(resolveSwipeAnswer(104.9f, threshold))
        assertNull(resolveSwipeAnswer(-104.9f, threshold))
    }

    // --- 2. BackupSerializer hardened validation ---

    @Test
    fun backupSerializer_rejectsMissingOrForeignApp() {
        val missingApp = """{ "version": 2, "subjects": [], "decks": [], "flashcards": [] }"""
        val otherApp = """{ "app": "OtraApp", "version": 2, "subjects": [], "decks": [], "flashcards": [] }"""

        assertTrue(BackupSerializer.parseAndValidate(missingApp).isFailure)
        val foreignError = BackupSerializer.parseAndValidate(otherApp).exceptionOrNull()?.message.orEmpty()
        assertTrue(foreignError.contains("OtraApp"))
    }

    @Test
    fun backupSerializer_rejectsUnsupportedOrInvalidVersion() {
        val v0 = """{ "app": "Lumen", "version": 0, "decks": [], "flashcards": [] }"""
        val v5 = """{ "app": "Lumen", "version": 5, "decks": [], "flashcards": [] }"""
        val vFloat = """{ "app": "Lumen", "version": 2.5, "decks": [], "flashcards": [] }"""
        val vString = """{ "app": "Lumen", "version": "2", "decks": [], "flashcards": [] }"""
        val vMissing = """{ "app": "Lumen", "decks": [], "flashcards": [] }"""

        assertTrue(BackupSerializer.parseAndValidate(v0).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(v5).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(vFloat).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(vString).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(vMissing).isFailure)
    }

    @Test
    fun backupSerializer_rejectsInvalidContainerAndItemTypes() {
        val decksNotArray = """{ "app": "Lumen", "version": 2, "decks": {}, "flashcards": [] }"""
        val deckNotObject = """{ "app": "Lumen", "version": 2, "decks": ["bad"], "flashcards": [] }"""
        val negativeId = """{ "app": "Lumen", "version": 2, "decks": [{ "id": -5, "name": "M" }], "flashcards": [] }"""
        val nonNumericSubjectId = """{ "app": "Lumen", "version": 2, "decks": [{ "id": 1, "name": "M", "subjectId": "abc" }], "flashcards": [] }"""

        assertTrue(BackupSerializer.parseAndValidate(decksNotArray).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(deckNotObject).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(negativeId).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(nonNumericSubjectId).isFailure)
    }

    @Test
    fun backupSerializer_rejectsDuplicateIdsAcrossAllSections() {
        val dupSubjects = """
            {
              "app": "Lumen", "version": 2,
              "subjects": [{ "id": 1, "name": "A" }, { "id": 1, "name": "B" }],
              "decks": [], "flashcards": []
            }
        """.trimIndent()
        val dupDecks = """
            {
              "app": "Lumen", "version": 2, "subjects": [],
              "decks": [{ "id": 2, "name": "A" }, { "id": 2, "name": "B" }],
              "flashcards": []
            }
        """.trimIndent()
        val dupCards = """
            {
              "app": "Lumen", "version": 2, "subjects": [],
              "decks": [{ "id": 1, "name": "M" }],
              "flashcards": [
                { "id": 9, "deckId": 1, "front": "Q1", "back": "A1" },
                { "id": 9, "deckId": 1, "front": "Q2", "back": "A2" }
              ]
            }
        """.trimIndent()
        val dupTopics = """
            {
              "app": "Lumen", "version": 2, "subjects": [],
              "decks": [{ "id": 1, "name": "M" }],
              "flashcards": [],
              "feynmanTopics": [
                { "id": 4, "title": "T1", "keyPoints": ["p1"] },
                { "id": 4, "title": "T2", "keyPoints": ["p2"] }
              ]
            }
        """.trimIndent()

        assertTrue(BackupSerializer.parseAndValidate(dupSubjects).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(dupDecks).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(dupCards).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(dupTopics).isFailure)
    }

    @Test
    fun backupSerializer_rejectsOversizedPayload() {
        val padding = "x".repeat(BackupSerializer.MAX_BACKUP_BYTES + 10)
        val result = BackupSerializer.parseAndValidate(padding)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("MB"))
    }

    // --- 3. StudyViewModel: global practice-all resets empty review filter ---

    @Test
    fun startPracticeAllGlobal_resetsEmptyReviewFilterAndShowsAllCards() = runBlocking {
        val dao = database.studyDao()
        val bioId = dao.insertSubject(SubjectEntity(name = "Biología", createdAt = fakeNowMillis))
        val emptySubId = dao.insertSubject(SubjectEntity(name = "Vacía", createdAt = fakeNowMillis))
        val deckId = dao.insertDeck(
            DeckEntity(name = "Célula", description = "", colorIndex = 0, subjectId = bioId, createdAt = fakeNowMillis)
        )
        // Not due yet (scheduled in the future)
        val cardId = dao.insertFlashcard(
            FlashcardEntity(
                deckId = deckId,
                front = "¿Qué es ATP?",
                back = "Moneda energética",
                box = 2,
                nextReviewAt = fakeNowMillis + 3L * SpacedRepetition.DAY_MILLIS,
                createdAt = fakeNowMillis
            )
        )

        val vm = createViewModel()
        val collector: Job = launch { vm.uiState.collect {} }
        try {
            awaitState(vm) { it.flashcards.size == 1 }
            // Simulate user leaving an empty subject filter active on Review tab
            vm.setReviewSubjectFilter(emptySubId)
            val filtered = awaitState(vm) { it.reviewSubjectFilter == emptySubId }
            assertNull(filtered.currentReviewCardId)

            // User taps "Repasar todas igual" from Home
            vm.startPracticeAllGlobal()
            val practicing = awaitState(vm) {
                it.currentTab == AppTab.REVIEW &&
                    it.reviewSubjectFilter == SubjectFilter.ALL &&
                    it.practiceAllMode
            }
            assertEquals(cardId, practicing.currentReviewCardId)
            assertEquals(1, practicing.reviewSessionTotal)
        } finally {
            collector.cancel()
        }
    }

    // --- 4. StudyViewModel: Undo scoped to session & clears on filter/deck switch ---

    @Test
    fun undo_restoresInSameSession_andClearsWhenChangingFilterOrDeck() = runBlocking {
        val dao = database.studyDao()
        val subA = dao.insertSubject(SubjectEntity(name = "Historia", createdAt = fakeNowMillis))
        val subB = dao.insertSubject(SubjectEntity(name = "Física", createdAt = fakeNowMillis))
        val deckA = dao.insertDeck(DeckEntity(name = "Roma", description = "", colorIndex = 0, subjectId = subA, createdAt = fakeNowMillis))
        val deckB = dao.insertDeck(DeckEntity(name = "Óptica", description = "", colorIndex = 1, subjectId = subB, createdAt = fakeNowMillis))

        val cardA = dao.insertFlashcard(
            FlashcardEntity(deckId = deckA, front = "A?", back = "RA", box = 1, nextReviewAt = fakeNowMillis - 1000L, createdAt = fakeNowMillis)
        )
        dao.insertFlashcard(
            FlashcardEntity(deckId = deckB, front = "B?", back = "RB", box = 1, nextReviewAt = fakeNowMillis - 1000L, createdAt = fakeNowMillis)
        )

        val vm = createViewModel()
        val collector: Job = launch { vm.uiState.collect {} }
        try {
            awaitState(vm) { it.flashcards.size == 2 }
            vm.startReviewForDeck(deckA)
            awaitState(vm) { it.currentReviewCardId == cardA }

            vm.flipCurrentCard()
            awaitState(vm) { it.isCardFlipped }
            vm.answerCurrentCard(knewIt = true)

            val afterAnswer = awaitState(vm) {
                it.canUndoReview &&
                    it.reviewSessionCompleted == 1 &&
                    it.flashcards.firstOrNull { c -> c.id == cardA }?.box == 2
            }
            val updatedCard = afterAnswer.flashcards.first { it.id == cardA }
            assertEquals(2, updatedCard.box)

            // Undo inside same session restores card & progress
            vm.undoLastReviewAnswer()
            val afterUndo = awaitState(vm) {
                !it.canUndoReview &&
                    it.reviewSessionCompleted == 0 &&
                    it.flashcards.firstOrNull { c -> c.id == cardA }?.box == 1
            }
            assertEquals(1, afterUndo.flashcards.first { it.id == cardA }.box)
            assertEquals(cardA, afterUndo.currentReviewCardId)

            // Answer again, then switch subject filter -> Undo must clear and NOT affect cardA
            vm.flipCurrentCard()
            awaitState(vm) { it.isCardFlipped }
            vm.answerCurrentCard(knewIt = true)
            awaitState(vm) {
                it.canUndoReview &&
                    it.flashcards.firstOrNull { c -> c.id == cardA }?.box == 2
            }

            vm.setReviewSubjectFilter(subB)
            val afterFilterSwitch = awaitState(vm) { it.reviewSubjectFilter == subB && !it.canUndoReview }
            assertEquals(2, afterFilterSwitch.flashcards.first { it.id == cardA }.box)
            vm.undoLastReviewAnswer()
            assertEquals(2, vm.uiState.value.flashcards.first { it.id == cardA }.box)
        } finally {
            collector.cancel()
        }
    }

    // --- 5. StudyViewModel: refreshTimeAndPrefs updates due counts & 7-day backup reminder ---

    @Test
    fun refreshTimeAndPrefs_updatesDueCardsAndSevenDayReminder() = runBlocking {
        val dao = database.studyDao()
        val deckId = dao.insertDeck(DeckEntity(name = "General", description = "", colorIndex = 0, createdAt = fakeNowMillis))
        dao.insertFlashcard(
            FlashcardEntity(
                deckId = deckId,
                front = "Pronto",
                back = "Respuesta",
                box = 1,
                nextReviewAt = fakeNowMillis + SpacedRepetition.DAY_MILLIS,
                createdAt = fakeNowMillis
            )
        )
        backupPrefs.recordExportNow(fakeNowMillis)

        val vm = createViewModel()
        val collector: Job = launch { vm.uiState.collect {} }
        try {
            val initial = awaitState(vm) { it.flashcards.size == 1 }
            assertEquals(0, initial.totalDueToday)
            assertFalse(initial.showBackupReminder)

            // Advance fake clock by 8 days
            fakeNowMillis += 8L * SpacedRepetition.DAY_MILLIS
            vm.refreshTimeAndPrefs()

            val refreshed = awaitState(vm) { it.totalDueToday == 1 && it.showBackupReminder }
            assertEquals(1, refreshed.totalDueToday)
            assertTrue(refreshed.showBackupReminder)
        } finally {
            collector.cancel()
        }
    }

    // --- 6. StudyViewModel: two-step staged JSON backup import (cancel vs confirm) ---

    @Test
    fun stagedImport_doesNotTouchDbUntilConfirmed_andCancelPreservesExistingData() = runBlocking {
        val dao = database.studyDao()
        dao.insertDeck(DeckEntity(name = "Local", description = "Original", colorIndex = 0, createdAt = fakeNowMillis))

        val incomingJson = BackupSerializer.exportToJson(
            subjects = listOf(SubjectEntity(id = 11, name = "Filosofía", createdAt = fakeNowMillis)),
            decks = listOf(DeckEntity(id = 21, name = "Ética", description = "Importado", colorIndex = 2, subjectId = 11, createdAt = fakeNowMillis)),
            flashcards = listOf(FlashcardEntity(id = 31, deckId = 21, front = "¿Qué es virtud?", back = "Hábito bueno", box = 1, nextReviewAt = fakeNowMillis, createdAt = fakeNowMillis)),
            topics = listOf(FeynmanTopicEntity(id = 41, title = "Aristóteles", deckId = 21, subjectId = 11, keyPointsJson = encodeKeyPoints(listOf("Justo medio")), createdAt = fakeNowMillis)),
            exportedAt = fakeNowMillis
        )

        val vm = createViewModel()
        val collector: Job = launch { vm.uiState.collect {} }
        try {
            awaitState(vm) { it.decks.size == 1 && it.decks.first().name == "Local" }

            // Step 1: stage import -> summary populated, DB untouched
            vm.stageImportBackupJson(incomingJson)
            val staged = awaitState(vm) { it.pendingImportSummary != null }
            assertNotNull(staged.pendingImportSummary)
            assertEquals(4, staged.pendingImportSummary?.version)
            assertEquals(1, staged.pendingImportSummary?.decksCount)
            assertEquals("Local", staged.decks.first().name)

            // Cancel leaves DB untouched
            vm.cancelPendingImport()
            val afterCancel = awaitState(vm) { it.pendingImportSummary == null }
            assertEquals("Local", afterCancel.decks.first().name)

            // Stage again and confirm -> DB replaced
            vm.stageImportBackupJson(incomingJson)
            awaitState(vm) { it.pendingImportSummary != null }
            vm.confirmPendingImport()

            val afterConfirm = awaitState(vm) {
                it.pendingImportSummary == null &&
                    it.subjects.size == 1 &&
                    it.decks.size == 1 &&
                    it.decks.first().name == "Ética" &&
                    it.flashcards.size == 1 &&
                    it.topics.size == 1
            }
            assertEquals(1, afterConfirm.subjects.size)
            assertEquals("Filosofía", afterConfirm.subjects.first().name)
            assertEquals(1, afterConfirm.flashcards.size)
            assertEquals(1, afterConfirm.topics.size)
        } finally {
            collector.cancel()
        }
    }
}
