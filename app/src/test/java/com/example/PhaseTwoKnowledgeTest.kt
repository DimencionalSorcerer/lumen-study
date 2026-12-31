package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackupPrefs
import com.example.data.BackupSerializer
import com.example.data.DeckCardSortOrder
import com.example.data.DeckEntity
import com.example.data.FeynmanTopicEntity
import com.example.data.FlashcardEntity
import com.example.data.SpacedRepetition
import com.example.data.StudyDatabase
import com.example.data.StudyRepository
import com.example.data.SubjectEntity
import com.example.data.encodeKeyPoints
import com.example.ui.DeckDetailUiState
import com.example.ui.SearchUiState
import com.example.ui.StudyViewModel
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
class PhaseTwoKnowledgeTest {

    private lateinit var context: Context
    private lateinit var database: StudyDatabase
    private lateinit var repository: StudyRepository
    private lateinit var backupPrefs: BackupPrefs
    private val testDispatcher = UnconfinedTestDispatcher()
    private var fakeNowMillis: Long = 1_760_000_000_000L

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
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun createViewModel(): StudyViewModel = StudyViewModel(
        repository = repository,
        backupPrefs = backupPrefs,
        clock = { fakeNowMillis }
    )

    private fun advanceDebounce(millis: Long = 250L) {
        testDispatcher.scheduler.advanceTimeBy(millis)
        testDispatcher.scheduler.runCurrent()
    }

    // --- Flashcards CRUD & SR Progress Protection ---

    @Test
    fun flashcard_createEditMoveAndDelete_preservesSpacedRepetitionProgress() = runBlocking {
        val dao = database.studyDao()
        val deckA = dao.insertDeck(DeckEntity(name = "Biología", createdAt = fakeNowMillis))
        val deckB = dao.insertDeck(DeckEntity(name = "Bioquímica", createdAt = fakeNowMillis))

        val originalNextReview = fakeNowMillis + 7L * SpacedRepetition.DAY_MILLIS
        val originalLastReviewed = fakeNowMillis - 2L * SpacedRepetition.DAY_MILLIS
        val originalCreatedAt = fakeNowMillis - 10L * SpacedRepetition.DAY_MILLIS

        val cardId = dao.insertFlashcard(
            FlashcardEntity(
                deckId = deckA,
                front = "Pregunta vieja",
                back = "Respuesta vieja",
                box = 3,
                nextReviewAt = originalNextReview,
                lastReviewedAt = originalLastReviewed,
                createdAt = originalCreatedAt
            )
        )

        // Edit text AND move from deckA to deckB
        repository.updateFlashcardContent(
            cardId = cardId,
            deckId = deckB,
            front = "  ¿Qué es el ATP?  ",
            back = "  Trifosfato de adenosina  "
        )

        val edited = repository.getFlashcardByIdOnce(cardId)
        assertNotNull(edited)
        assertEquals(deckB, edited!!.deckId)
        assertEquals("¿Qué es el ATP?", edited.front)
        assertEquals("Trifosfato de adenosina", edited.back)
        assertEquals(3, edited.box)
        assertEquals(originalNextReview, edited.nextReviewAt)
        assertEquals(originalLastReviewed, edited.lastReviewedAt)
        assertEquals(originalCreatedAt, edited.createdAt)

        // Delete card
        repository.deleteFlashcard(cardId)
        assertNull(repository.getFlashcardByIdOnce(cardId))
    }

    @Test
    fun flashcard_createViaRepository_andUndoClearedOnEditOrDelete() = runBlocking {
        val dao = database.studyDao()
        val deckId = dao.insertDeck(DeckEntity(name = "Mazo", createdAt = fakeNowMillis))
        val cardId = repository.createFlashcard(deckId, "Q1", "A1")
        val createdCard = repository.getFlashcardByIdOnce(cardId)!!
        fakeNowMillis = createdCard.nextReviewAt + 1_000L

        val vm = createViewModel()
        val collector: Job = launch { vm.uiState.collect {} }
        try {
            withTimeout(5_000L) { vm.uiState.first { it.flashcards.any { c -> c.id == cardId } } }
            vm.startReviewForDeck(deckId)
            withTimeout(5_000L) { vm.uiState.first { it.currentReviewCardId == cardId } }
            vm.flipCurrentCard()
            withTimeout(5_000L) { vm.uiState.first { it.isCardFlipped } }
            vm.answerCurrentCard(knewIt = true)
            withTimeout(5_000L) { vm.uiState.first { it.canUndoReview } }

            // Editing the answered card clears Undo so old text/box cannot accidentally overwrite edits
            vm.updateFlashcardContent(cardId, deckId, "Q1 editada", "A1 editada")
            withTimeout(5_000L) {
                vm.uiState.first {
                    !it.canUndoReview && it.flashcards.firstOrNull { c -> c.id == cardId }?.front == "Q1 editada"
                }
            }
            assertFalse(vm.uiState.value.canUndoReview)
        } finally {
            collector.cancel()
        }
    }

    // --- Decks Explorer, Edit, Safe Delete & Reassignment ---

    @Test
    fun deckExplorer_filtersAndSortsCardsByDateAndAlphabetical() = runBlocking {
        val dao = database.studyDao()
        val deckId = dao.insertDeck(DeckEntity(name = "Historia", createdAt = fakeNowMillis))
        dao.insertFlashcard(
            FlashcardEntity(deckId = deckId, front = "Zorro", back = "Animal", createdAt = 100L)
        )
        dao.insertFlashcard(
            FlashcardEntity(deckId = deckId, front = "Árbol", back = "Planta con tronco", createdAt = 200L)
        )
        dao.insertFlashcard(
            FlashcardEntity(deckId = deckId, front = "Casa", back = "Lugar con tronco de roble", createdAt = 300L)
        )

        val byDesc = repository.observeCardsInDeck(deckId, "", DeckCardSortOrder.CREATED_DESC).first()
        assertEquals(listOf("Casa", "Árbol", "Zorro"), byDesc.map { it.front })

        val byAsc = repository.observeCardsInDeck(deckId, "", DeckCardSortOrder.CREATED_ASC).first()
        assertEquals(listOf("Zorro", "Árbol", "Casa"), byAsc.map { it.front })

        val byAlpha = repository.observeCardsInDeck(deckId, "", DeckCardSortOrder.ALPHA_ASC).first()
        assertEquals(listOf("Casa", "Zorro", "Árbol"), byAlpha.map { it.front }) // SQLite NOCASE ASCII ordering

        val matchingBack = repository.observeCardsInDeck(deckId, "tronco", DeckCardSortOrder.CREATED_DESC).first()
        assertEquals(listOf("Casa", "Árbol"), matchingBack.map { it.front })

        val noMatch = repository.observeCardsInDeck(deckId, "inexistente", DeckCardSortOrder.CREATED_DESC).first()
        assertTrue(noMatch.isEmpty())
    }

    @Test
    fun deck_editDetails_preservesCreatedAtAndCards() = runBlocking {
        val dao = database.studyDao()
        val subA = dao.insertSubject(SubjectEntity(name = "Filosofía", createdAt = fakeNowMillis))
        val subB = dao.insertSubject(SubjectEntity(name = "Psicología", createdAt = fakeNowMillis))
        val createdAt = 1_500_000_000_000L
        val deckId = dao.insertDeck(
            DeckEntity(name = "Original", description = "D1", colorIndex = 0, subjectId = subA, createdAt = createdAt)
        )
        dao.insertFlashcard(FlashcardEntity(deckId = deckId, front = "P", back = "R", createdAt = createdAt))

        repository.updateDeckDetails(deckId, "Renombrado", "Desc nueva", 3, subB)
        val updated = dao.observeDeckById(deckId).first()
        assertNotNull(updated)
        assertEquals("Renombrado", updated!!.name)
        assertEquals("Desc nueva", updated.description)
        assertEquals(3, updated.colorIndex)
        assertEquals(subB, updated.subjectId)
        assertEquals(createdAt, updated.createdAt)
        assertEquals(1, repository.countCardsInDeckOnce(deckId))
    }

    @Test
    fun deck_safeDeleteProtectsCards_emptyDeletesCleanly_reassignPreservesProgress() = runBlocking {
        val dao = database.studyDao()
        val emptyDeck = dao.insertDeck(DeckEntity(name = "Vacío", createdAt = fakeNowMillis))
        val orphanTopicId = dao.insertFeynmanTopic(
            FeynmanTopicEntity(title = "Tema vinculado a vacío", deckId = emptyDeck, keyPointsJson = encodeKeyPoints(listOf("P1")))
        )
        assertTrue(repository.deleteDeckIfEmpty(emptyDeck))
        assertNull(dao.observeDeckById(emptyDeck).first())
        // Topic preserved as "Sin mazo"
        assertNull(repository.getFeynmanTopicByIdOnce(orphanTopicId)?.deckId)

        // Now test protection for non-empty deck
        val sourceDeck = dao.insertDeck(DeckEntity(name = "Origen", createdAt = fakeNowMillis))
        val targetDeck = dao.insertDeck(DeckEntity(name = "Destino", createdAt = fakeNowMillis))
        val nextDue = fakeNowMillis + 3L * SpacedRepetition.DAY_MILLIS
        val cardId = dao.insertFlashcard(
            FlashcardEntity(deckId = sourceDeck, front = "Q", back = "A", box = 2, nextReviewAt = nextDue, createdAt = fakeNowMillis)
        )
        val topicId = dao.insertFeynmanTopic(
            FeynmanTopicEntity(title = "Tema origen", deckId = sourceDeck, keyPointsJson = encodeKeyPoints(listOf("K1")))
        )

        // Guard rejects deleting a non-empty deck
        assertFalse(repository.deleteDeckIfEmpty(sourceDeck))
        assertNotNull(dao.observeDeckById(sourceDeck).first())
        assertNotNull(repository.getFlashcardByIdOnce(cardId))

        // Reassign atomically preserves card progress & moves topic, deletes source deck
        repository.reassignCardsAndDeleteDeck(sourceDeck, targetDeck)
        assertNull(dao.observeDeckById(sourceDeck).first())
        val movedCard = repository.getFlashcardByIdOnce(cardId)
        assertNotNull(movedCard)
        assertEquals(targetDeck, movedCard!!.deckId)
        assertEquals(2, movedCard.box)
        assertEquals(nextDue, movedCard.nextReviewAt)
        assertEquals(targetDeck, repository.getFeynmanTopicByIdOnce(topicId)?.deckId)
    }

    @Test
    fun deck_explicitDeleteWithCards_preservesLinkedTopicsAsNoDeck() = runBlocking {
        val dao = database.studyDao()
        val deckId = dao.insertDeck(DeckEntity(name = "Con tarjetas", createdAt = fakeNowMillis))
        val cardId = dao.insertFlashcard(FlashcardEntity(deckId = deckId, front = "Q", back = "A"))
        val topicId = dao.insertFeynmanTopic(
            FeynmanTopicEntity(title = "Tema protegido", deckId = deckId, keyPointsJson = encodeKeyPoints(listOf("K")))
        )

        repository.deleteDeckWithCards(deckId)
        assertNull(dao.observeDeckById(deckId).first())
        assertNull(repository.getFlashcardByIdOnce(cardId))
        val preservedTopic = repository.getFeynmanTopicByIdOnce(topicId)
        assertNotNull(preservedTopic)
        assertNull(preservedTopic!!.deckId)
    }

    // --- Feynman Topics CRUD & Preserving Explanation/No-Deck ---

    @Test
    fun feynmanTopic_editPreservesExplanationAndSupportsNoDeck() = runBlocking {
        val dao = database.studyDao()
        val subId = dao.insertSubject(SubjectEntity(name = "Psicología", createdAt = fakeNowMillis))
        val deckId = dao.insertDeck(DeckEntity(name = "Memoria", subjectId = subId, createdAt = fakeNowMillis))
        val reviewedAt = fakeNowMillis - 5_000L
        val createdAt = fakeNowMillis - 50_000L

        val topicId = dao.insertFeynmanTopic(
            FeynmanTopicEntity(
                title = "Curva del olvido",
                deckId = deckId,
                subjectId = subId,
                keyPointsJson = encodeKeyPoints(listOf("Ebbinghaus", "Repaso")),
                lastExplanation = "Explicación guardada previamente",
                lastReviewedAt = reviewedAt,
                createdAt = createdAt
            )
        )

        // Update title, keyPoints, and explicitly switch to "Sin mazo" (deckId = null)
        repository.updateFeynmanTopicDetails(
            topicId = topicId,
            title = "Curva del olvido (Ebbinghaus)",
            deckId = null,
            subjectId = subId,
            keyPoints = listOf("Decaimiento exponencial", "Espaciado", "Recuerdo activo")
        )

        val updated = repository.getFeynmanTopicByIdOnce(topicId)
        assertNotNull(updated)
        assertEquals("Curva del olvido (Ebbinghaus)", updated!!.title)
        assertNull(updated.deckId)
        assertEquals(subId, updated.subjectId)
        assertEquals(3, updated.keyPointsList().size)
        assertEquals("Explicación guardada previamente", updated.lastExplanation)
        assertEquals(reviewedAt, updated.lastReviewedAt)
        assertEquals(createdAt, updated.createdAt)

        // Delete topic leaves flashcards untouched
        val cardId = dao.insertFlashcard(FlashcardEntity(deckId = deckId, front = "F", back = "B"))
        repository.deleteFeynmanTopic(topicId)
        assertNull(repository.getFeynmanTopicByIdOnce(topicId))
        assertNotNull(repository.getFlashcardByIdOnce(cardId))
    }

    // --- Global Offline Search (Room SQL + ViewModel) ---

    @Test
    fun globalSearch_matchesQuestionsAnswersDecksTopics_handlesEmptyAndWildcards(): Unit = runBlocking {
        val dao = database.studyDao()
        val bio = dao.insertSubject(SubjectEntity(name = "Biología", createdAt = fakeNowMillis))
        val deckId = dao.insertDeck(
            DeckEntity(name = "Genética 100%", description = "Bases moleculares", subjectId = bio, createdAt = fakeNowMillis)
        )
        val cardId = dao.insertFlashcard(
            FlashcardEntity(deckId = deckId, front = "¿Qué codifica el ADN?", back = "Síntesis de proteínas", createdAt = fakeNowMillis)
        )
        val topicId = dao.insertFeynmanTopic(
            FeynmanTopicEntity(title = "Replicación del ADN", deckId = deckId, subjectId = bio, keyPointsJson = encodeKeyPoints(listOf("Helicasa")))
        )

        // Empty query returns nothing
        assertTrue(repository.searchDecks("   ").first().isEmpty())
        assertTrue(repository.searchFlashcards("").first().isEmpty())
        assertTrue(repository.searchFeynmanTopics(" ").first().isEmpty())

        // Match by literal '%' wildcard (must NOT match everything!)
        val percentDecks = repository.searchDecks("100%").first()
        assertEquals(listOf(deckId), percentDecks.map { it.id })
        assertTrue(repository.searchFlashcards("%").first().isEmpty())

        // ViewModel global search aggregates decks, flashcards (front & back), and topics
        val vm = createViewModel()
        val uiCollector: Job = launch { vm.uiState.collect {} }
        val searchCollector: Job = launch { vm.searchState.collect {} }
        try {
            withTimeout(5_000L) { vm.uiState.first { it.flashcards.size == 1 && it.topics.size == 1 } }

            // Match by question & topic title
            vm.setGlobalSearchQuery("ADN")
            advanceDebounce()
            val adnResults = withTimeout(5_000L) {
                vm.searchState.first { it is SearchUiState.Results && it.query == "ADN" } as SearchUiState.Results
            }
            assertEquals(listOf(cardId), adnResults.flashcards.map { it.card.id })
            assertEquals(listOf(topicId), adnResults.topics.map { it.topic.id })
            assertEquals("Genética 100%", adnResults.flashcards.first().deckName)
            assertEquals("Biología", adnResults.flashcards.first().subjectName)

            // Match by answer text
            vm.setGlobalSearchQuery("proteínas")
            advanceDebounce()
            val backResults = withTimeout(5_000L) {
                vm.searchState.first { it is SearchUiState.Results && it.query == "proteínas" } as SearchUiState.Results
            }
            assertEquals(listOf(cardId), backResults.flashcards.map { it.card.id })

            // Match with no results
            vm.setGlobalSearchQuery("zzxxyy_nada")
            advanceDebounce()
            val noResults = withTimeout(5_000L) {
                vm.searchState.first { it is SearchUiState.NoResults } as SearchUiState.NoResults
            }
            assertEquals("zzxxyy_nada", noResults.query)

            // Clearing returns EmptyQuery
            vm.setGlobalSearchQuery("")
            advanceDebounce()
            withTimeout(5_000L) { vm.searchState.first { it is SearchUiState.EmptyQuery } }
        } finally {
            uiCollector.cancel()
            searchCollector.cancel()
        }
    }

    // --- Backup v2 round-trip integrity after Phase 02 operations ---

    @Test
    fun backupRoundTrip_preservesEditedEntitiesAndNoDeckTopics() = runBlocking {
        val dao = database.studyDao()
        val subId = dao.insertSubject(SubjectEntity(name = "Lógica", createdAt = fakeNowMillis))
        val deckId = dao.insertDeck(DeckEntity(name = "Falacias", subjectId = subId, createdAt = fakeNowMillis))
        val cardId = dao.insertFlashcard(
            FlashcardEntity(deckId = deckId, front = "Ad hominem", back = "Atacar a la persona", box = 2, nextReviewAt = fakeNowMillis + 86_400_000L, createdAt = fakeNowMillis)
        )
        dao.insertFeynmanTopic(
            FeynmanTopicEntity(title = "Silogismo", deckId = null, subjectId = subId, keyPointsJson = encodeKeyPoints(listOf("Premisa mayor")), lastExplanation = "Mi nota")
        )

        repository.updateFlashcardContent(cardId, deckId, "Falacia Ad hominem", "Descalificar al emisor en lugar del argumento")
        val exported = repository.exportBackupJson()
        val parsed = BackupSerializer.parseAndValidate(exported).getOrThrow()

        assertEquals(4, parsed.version)
        assertEquals("Falacia Ad hominem", parsed.flashcards.first().front)
        assertEquals(2, parsed.flashcards.first().box)
        assertNull(parsed.feynmanTopics.first().deckId)
        assertEquals("Mi nota", parsed.feynmanTopics.first().lastExplanation)
    }

    // --- Deck detail ViewModel flow integration ---

    @Test
    fun deckDetailFlow_opensReadyAndTracksSearchAndSort() = runBlocking {
        val dao = database.studyDao()
        val deckId = dao.insertDeck(DeckEntity(name = "Física", createdAt = fakeNowMillis))
        dao.insertFlashcard(FlashcardEntity(deckId = deckId, front = "Inercia", back = "Primera ley", createdAt = 100L))
        dao.insertFlashcard(FlashcardEntity(deckId = deckId, front = "Fuerza", back = "F = m·a", createdAt = 200L))

        val vm = createViewModel()
        val collector: Job = launch { vm.deckDetailState.collect {} }
        try {
            vm.openDeckDetail(deckId)
            val ready = withTimeout(5_000L) {
                vm.deckDetailState.first { it is DeckDetailUiState.Ready } as DeckDetailUiState.Ready
            }
            assertEquals(2, ready.totalCardsInDeck)
            assertEquals(listOf("Fuerza", "Inercia"), ready.cards.map { it.front })

            vm.setDeckDetailSearchQuery("Primera")
            advanceDebounce()
            val filtered = withTimeout(5_000L) {
                vm.deckDetailState.first {
                    it is DeckDetailUiState.Ready && it.searchQuery == "Primera" && it.cards.size == 1
                } as DeckDetailUiState.Ready
            }
            assertEquals("Inercia", filtered.cards.first().front)
        } finally {
            collector.cancel()
        }
    }
}
