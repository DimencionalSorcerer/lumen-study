package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AcademicPeriodStatus
import com.example.data.BackupPrefs
import com.example.data.BackupSerializer
import com.example.data.DeckEntity
import com.example.data.FeynmanExplanationLogEntity
import com.example.data.FeynmanTopicEntity
import com.example.data.FlashcardEntity
import com.example.data.ReviewLogEntity
import com.example.data.SpacedRepetition
import com.example.data.StatsScopeFilter
import com.example.data.StudyDatabase
import com.example.data.StudyRepository
import com.example.data.StudyStatsCalculator
import com.example.data.SubjectEntity
import com.example.data.SubjectFilter
import com.example.data.SubjectStatus
import com.example.ui.FeynmanStep
import com.example.ui.SearchUiState
import com.example.ui.StudyViewModel
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AuditRegressionTest {

    private lateinit var context: Context
    private lateinit var database: StudyDatabase
    private lateinit var repository: StudyRepository
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, StudyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = StudyRepository(database, database.studyDao())
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun backupSerializer_rejectsZeroIds() {
        val zeroIdPeriod = """
            { "app": "Lumen", "version": 4,
              "academicPeriods": [{ "id": 0, "name": "P1", "status": "ACTIVE" }],
              "subjects": [], "decks": [], "flashcards": [] }
        """.trimIndent()
        assertTrue(BackupSerializer.parseAndValidate(zeroIdPeriod).isFailure)

        val zeroIdDeck = """
            { "app": "Lumen", "version": 4,
              "academicPeriods": [], "subjects": [],
              "decks": [{ "id": 0, "name": "Mazo" }],
              "flashcards": [] }
        """.trimIndent()
        assertTrue(BackupSerializer.parseAndValidate(zeroIdDeck).isFailure)
    }

    @Test
    fun backupSerializer_rejectsV4MissingPeriodsWithDanglingPeriodId() {
        val json = """
            { "app": "Lumen", "version": 4,
              "subjects": [{ "id": 1, "name": "Álgebra", "periodId": 99, "status": "IN_PROGRESS" }],
              "decks": [], "flashcards": [] }
        """.trimIndent()
        assertTrue(BackupSerializer.parseAndValidate(json).isFailure)
    }

    @Test
    fun backupSerializer_rejectsOverflowedVersionAndInvalidYear() {
        val overflowVersion = """
            { "app": "Lumen", "version": 4294967300,
              "decks": [], "flashcards": [] }
        """.trimIndent()
        assertTrue(BackupSerializer.parseAndValidate(overflowVersion).isFailure)

        val invalidYear = """
            { "app": "Lumen", "version": 4,
              "academicPeriods": [{ "id": 1, "name": "P1", "year": 99999, "status": "PLANNED" }],
              "subjects": [], "decks": [], "flashcards": [] }
        """.trimIndent()
        assertTrue(BackupSerializer.parseAndValidate(invalidYear).isFailure)
    }

    @Test
    fun backupSerializer_rejectsNonPositiveLogTimestamps() {
        val badReviewTs = """
            { "app": "Lumen", "version": 4,
              "academicPeriods": [], "subjects": [],
              "decks": [{ "id": 1, "name": "M" }],
              "flashcards": [{ "id": 1, "deckId": 1, "front": "Q", "back": "A", "box": 1, "nextReviewAt": 1000 }],
              "feynmanTopics": [],
              "reviewLogs": [{ "id": 1, "flashcardId": 1, "reviewedAt": 0, "knewIt": true, "previousBox": 1, "newBox": 2 }],
              "feynmanExplanationLogs": [] }
        """.trimIndent()
        assertTrue(BackupSerializer.parseAndValidate(badReviewTs).isFailure)

        val badExplanationTs = """
            { "app": "Lumen", "version": 4,
              "academicPeriods": [], "subjects": [],
              "decks": [], "flashcards": [],
              "feynmanTopics": [{ "id": 1, "title": "T", "keyPoints": ["K"], "lastExplanation": "E" }],
              "reviewLogs": [],
              "feynmanExplanationLogs": [{ "id": 1, "topicId": 1, "explanation": "E", "keyPointsSnapshot": ["K"], "createdAt": -5 }] }
        """.trimIndent()
        assertTrue(BackupSerializer.parseAndValidate(badExplanationTs).isFailure)
    }

    @Test
    fun statsCalculator_ignoresFutureAndInvalidTimestampsInStreaksAndLastActivity() {
        val tz = TimeZone.getTimeZone("UTC")
        val now = 1_760_000_000_000L
        val oneDay = SpacedRepetition.DAY_MILLIS
        val subject = SubjectEntity(id = 1L, name = "Historia", createdAt = now - 10 * oneDay)
        val deck = DeckEntity(id = 10L, name = "Roma", subjectId = 1L, createdAt = now - 10 * oneDay)
        val card = FlashcardEntity(id = 20L, deckId = 10L, front = "Q", back = "A", box = 1, nextReviewAt = now, createdAt = now - 10 * oneDay)
        val topic = FeynmanTopicEntity(id = 30L, title = "República", subjectId = 1L, deckId = 10L, keyPointsJson = "[\"Senado\"]", lastExplanation = "Ok", createdAt = now - 10 * oneDay)

        val reviewLogs = listOf(
            ReviewLogEntity(id = 1L, flashcardId = 20L, reviewedAt = now - oneDay, knewIt = true, previousBox = 1, newBox = 2, subjectIdAtReview = 1L, deckIdAtReview = 10L, subjectNameAtReview = "Historia"),
            ReviewLogEntity(id = 2L, flashcardId = 20L, reviewedAt = now, knewIt = true, previousBox = 2, newBox = 3, subjectIdAtReview = 1L, deckIdAtReview = 10L, subjectNameAtReview = "Historia"),
            // Future & invalid timestamps
            ReviewLogEntity(id = 3L, flashcardId = 20L, reviewedAt = now + 5 * oneDay, knewIt = false, previousBox = 3, newBox = 1, subjectIdAtReview = 1L, deckIdAtReview = 10L, subjectNameAtReview = "Historia"),
            ReviewLogEntity(id = 4L, flashcardId = 20L, reviewedAt = 0L, knewIt = true, previousBox = 1, newBox = 2, subjectIdAtReview = 1L, deckIdAtReview = 10L, subjectNameAtReview = "Historia")
        )
        val explanationLogs = listOf(
            FeynmanExplanationLogEntity(id = 1L, topicId = 30L, explanation = "Hoy", keyPointsSnapshotJson = "[\"Senado\"]", createdAt = now),
            FeynmanExplanationLogEntity(id = 2L, topicId = 30L, explanation = "Futuro", keyPointsSnapshotJson = "[\"Senado\"]", createdAt = now + 2 * oneDay)
        )

        val snapshot = StudyStatsCalculator.calculate(
            periods = emptyList(),
            subjects = listOf(subject),
            decks = listOf(deck),
            cards = listOf(card),
            topics = listOf(topic),
            reviewLogs = reviewLogs,
            explanationLogs = explanationLogs,
            nowMillis = now,
            timeZone = tz,
            scopeFilter = StatsScopeFilter.All
        )

        assertEquals(2, snapshot.activeDaysCount)
        assertEquals(2, snapshot.currentStreakDays)
        assertEquals(2, snapshot.bestStreakDays)
        assertEquals(now, snapshot.subjectStats.single().lastActivityAt)
        assertEquals(now, snapshot.feynmanHistory.single().lastExplanationAt)
        assertEquals(4, snapshot.totalReviews)
    }

    @Test
    fun deletePeriodWithSubjects_returnsDeletedIdsAndClearsDeckAndTopicLinks() = runTest(testDispatcher) {
        val periodId = repository.createAcademicPeriod(
            name = "2026-1",
            year = 2026,
            startDate = null,
            endDate = null,
            status = AcademicPeriodStatus.ACTIVE
        ).getOrThrow()
        val subjectId = repository.createSubjectInSpecificPeriod(
            name = "Biología",
            code = "BIO1",
            description = null,
            periodId = periodId,
            status = SubjectStatus.IN_PROGRESS
        )
        val deckId = repository.createDeck("Célula", "", 0, subjectId)
        val topicId = repository.createFeynmanTopic("Mitosis", deckId, subjectId, listOf("Fases"))

        val deletedIds = repository.deletePeriodWithSubjects(periodId)
        assertEquals(listOf(subjectId), deletedIds)
        assertNull(database.studyDao().getAllDecksOnce().single { it.id == deckId }.subjectId)
        assertNull(database.studyDao().getAllFeynmanTopicsOnce().single { it.id == topicId }.subjectId)
    }

    @Test
    fun viewModel_creatingNewActivePeriodStagesConfirmation_andDeletingPeriodClearsFilters() = runTest(testDispatcher) {
        val p1 = repository.createAcademicPeriod(
            name = "2026-1",
            year = 2026,
            startDate = null,
            endDate = null,
            status = AcademicPeriodStatus.ACTIVE
        ).getOrThrow()
        val s1 = repository.createSubjectInSpecificPeriod(
            name = "Filosofía",
            code = null,
            description = null,
            periodId = p1,
            status = SubjectStatus.IN_PROGRESS
        )

        val prefs = BackupPrefs(context)
        val viewModel = StudyViewModel(repository, prefs, clock = { 1_760_000_000_000L })
        val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        val initialState = viewModel.uiState.first { it.activePeriod != null }
        assertEquals("2026-1", initialState.activePeriod?.name)

        // Creating a second ACTIVE period must stage confirmation instead of silently replacing p1
        viewModel.createAcademicPeriod(
            name = "2026-2",
            year = 2026,
            startDate = null,
            endDate = null,
            status = AcademicPeriodStatus.ACTIVE
        )
        advanceUntilIdle()

        val staged = viewModel.uiState.first { it.pendingPeriodActivation != null }.pendingPeriodActivation
        assertNotNull(staged)
        assertEquals("2026-1", staged?.currentActivePeriod?.name)
        assertEquals("2026-2", staged?.targetPeriod?.name)
        assertEquals(1, database.studyDao().getAllAcademicPeriodsOnce().size)

        // Confirm switching with previous period set to ARCHIVED
        viewModel.confirmActivatePeriod(staged!!.targetPeriod.id, AcademicPeriodStatus.ARCHIVED)
        advanceUntilIdle()
        viewModel.uiState.first { it.academicPeriods.size == 2 }

        val periodsAfter = database.studyDao().getAllAcademicPeriodsOnce()
        assertEquals(2, periodsAfter.size)
        assertEquals(AcademicPeriodStatus.ARCHIVED.name, periodsAfter.first { it.id == p1 }.status)
        assertEquals(AcademicPeriodStatus.ACTIVE.name, periodsAfter.first { it.name == "2026-2" }.status)
        val afterSwitch = viewModel.uiState.first { it.pendingPeriodActivation == null }
        assertNull(afterSwitch.pendingPeriodActivation)

        // Set stale subject filters referencing s1 inside p1, then delete p1 with its subjects
        viewModel.setHomeSubjectFilter(s1)
        viewModel.setReviewSubjectFilter(s1)
        viewModel.setFeynmanSubjectFilter(s1)
        advanceUntilIdle()
        viewModel.deletePeriodWithSubjects(p1)
        advanceUntilIdle()

        val cleanedState = viewModel.uiState.first { it.homeSubjectFilter == SubjectFilter.ALL }
        assertEquals(SubjectFilter.ALL, cleanedState.homeSubjectFilter)
        assertEquals(SubjectFilter.ALL, cleanedState.reviewSubjectFilter)
        assertEquals(SubjectFilter.ALL, cleanedState.feynmanSubjectFilter)
        collectJob.cancel()
    }

    @Test
    fun backupSerializer_rejectsOutOfRangeAndInvalidLeitnerBoxes() {
        fun cardJson(boxToken: String) = """
            { "app": "Lumen", "version": 4,
              "academicPeriods": [], "subjects": [],
              "decks": [{ "id": 1, "name": "M" }],
              "flashcards": [{ "id": 1, "deckId": 1, "front": "Q", "back": "A", "box": $boxToken, "nextReviewAt": 1000 }],
              "feynmanTopics": [], "reviewLogs": [], "feynmanExplanationLogs": [] }
        """.trimIndent()

        assertTrue(BackupSerializer.parseAndValidate(cardJson("0")).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(cardJson("-1")).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(cardJson("4")).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(cardJson("1.5")).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(cardJson("\"2\"")).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(cardJson("1")).isSuccess)
        assertTrue(BackupSerializer.parseAndValidate(cardJson("2")).isSuccess)
        assertTrue(BackupSerializer.parseAndValidate(cardJson("3")).isSuccess)

        fun logJson(prev: String, next: String) = """
            { "app": "Lumen", "version": 4,
              "academicPeriods": [], "subjects": [],
              "decks": [{ "id": 1, "name": "M" }],
              "flashcards": [{ "id": 1, "deckId": 1, "front": "Q", "back": "A", "box": 2, "nextReviewAt": 1000 }],
              "feynmanTopics": [],
              "reviewLogs": [{ "id": 1, "flashcardId": 1, "reviewedAt": 1000, "knewIt": true, "previousBox": $prev, "newBox": $next }],
              "feynmanExplanationLogs": [] }
        """.trimIndent()

        assertTrue(BackupSerializer.parseAndValidate(logJson("0", "2")).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(logJson("1", "4")).isFailure)
        assertTrue(BackupSerializer.parseAndValidate(logJson("1", "2")).isSuccess)
    }

    @Test
    fun searchState_computesAccurateDeckCardCountsOnColdStartWithoutCollectingUiState() = runTest(testDispatcher) {
        val deckId = repository.createDeck("Ética", "Moral", 0, null)
        repository.createFlashcard(deckId, "Kant", "Deber")
        repository.createFlashcard(deckId, "Aristóteles", "Virtud")

        val viewModel = StudyViewModel(repository, BackupPrefs(context), clock = { 1_760_000_000_000L })
        // Intentionally DO NOT collect viewModel.uiState to simulate cold start
        val searchJob = backgroundScope.launch { viewModel.searchState.collect {} }
        viewModel.setGlobalSearchQuery("Ética")
        advanceUntilIdle()

        val result = viewModel.searchState.first { it is SearchUiState.Results } as SearchUiState.Results
        assertEquals(1, result.decks.size)
        assertEquals(2, result.decks.single().cardCount)
        searchJob.cancel()
    }

    @Test
    fun goToFeynmanCompare_handlesSuccessAndFailureWithoutLosingDraft() = runTest(testDispatcher) {
        val topicId = repository.createFeynmanTopic("Silogismo", null, null, listOf("Premisas", "Conclusión"))
        val topic = database.studyDao().getAllFeynmanTopicsOnce().single { it.id == topicId }

        val viewModel = StudyViewModel(repository, BackupPrefs(context), clock = { 1_760_000_000_000L })
        val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        viewModel.uiState.first { it.topics.isNotEmpty() }

        // Success path
        viewModel.chooseFeynmanTopic(topic)
        viewModel.updateFeynmanExplanation("Dos premisas llevan a una conclusión.")
        advanceUntilIdle()
        viewModel.goToFeynmanCompare()
        advanceUntilIdle()

        val afterSuccess = viewModel.uiState.first { it.feynmanStep == FeynmanStep.COMPARE }
        assertEquals(FeynmanStep.COMPARE, afterSuccess.feynmanStep)

        // Failure path: close underlying database so persistence fails cleanly
        viewModel.backToFeynmanStep(FeynmanStep.EXPLAIN)
        viewModel.updateFeynmanExplanation("Borrador que no debe perderse.")
        advanceUntilIdle()
        database.close()
        viewModel.goToFeynmanCompare()
        advanceUntilIdle()

        val afterFailure = viewModel.uiState.first { it.isFeedbackError }
        assertEquals(FeynmanStep.EXPLAIN, afterFailure.feynmanStep)
        assertEquals("Borrador que no debe perderse.", afterFailure.feynmanDraftExplanation)
        assertTrue(afterFailure.isFeedbackError)
        assertNotNull(afterFailure.feedbackMessage)
        collectJob.cancel()
    }
}
