package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackupPrefs
import com.example.data.BackupSerializer
import com.example.data.DeckEntity
import com.example.data.FeynmanExplanationLogEntity
import com.example.data.FeynmanTopicEntity
import com.example.data.FlashcardEntity
import com.example.data.ReviewLogEntity
import com.example.data.SpacedRepetition
import com.example.data.StudyDatabase
import com.example.data.StudyRepository
import com.example.data.StudyStatsCalculator
import com.example.data.SubjectEntity
import com.example.data.SubjectFilter
import com.example.data.encodeKeyPoints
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
import java.io.File
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PhaseThreeHistoryStatsTest {

    private lateinit var context: Context
    private lateinit var database: StudyDatabase
    private lateinit var repository: StudyRepository
    private lateinit var backupPrefs: BackupPrefs
    private val testDispatcher = UnconfinedTestDispatcher()
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private var fakeNowMillis: Long = 0L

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
        fakeNowMillis = utcMillis(2026, Calendar.DECEMBER, 30, 12, 0)
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun utcMillis(year: Int, month: Int, day: Int, hour: Int = 10, minute: Int = 0): Long {
        return Calendar.getInstance(utc).apply {
            clear()
            set(year, month, day, hour, minute, 0)
        }.timeInMillis
    }

    private fun createViewModel(): StudyViewModel = StudyViewModel(
        repository = repository,
        backupPrefs = backupPrefs,
        clock = { fakeNowMillis },
        timeZone = utc
    )

    // --- A. Review history, double-tap protection, Undo reversal & persistence ---

    @Test
    fun reviewHistory_recordsCorrectAndIncorrectWithBoxTransitionsAndSnapshots(): Unit = runBlocking {
        val dao = database.studyDao()
        val bioId = dao.insertSubject(SubjectEntity(name = "Biología", createdAt = fakeNowMillis))
        val deckId = dao.insertDeck(DeckEntity(name = "Célula", subjectId = bioId, createdAt = fakeNowMillis))
        val cardId = dao.insertFlashcard(
            FlashcardEntity(deckId = deckId, front = "ATP", back = "Energía", box = 1, nextReviewAt = fakeNowMillis, createdAt = fakeNowMillis)
        )
        val initialCard = repository.getFlashcardByIdOnce(cardId)!!

        // 1st review: Correct (Box 1 -> 2)
        val t1 = fakeNowMillis
        val r1 = repository.answerFlashcardWithLog(initialCard, knewIt = true, now = t1)
        assertEquals(2, r1.updatedCard.box)

        // 2nd review: Incorrect (Box 2 -> 1)
        val t2 = t1 + SpacedRepetition.DAY_MILLIS
        val r2 = repository.answerFlashcardWithLog(r1.updatedCard, knewIt = false, now = t2)
        assertEquals(1, r2.updatedCard.box)

        val logs = dao.getAllReviewLogsOnce()
        assertEquals(2, logs.size)

        assertEquals(cardId, logs[0].flashcardId)
        assertTrue(logs[0].knewIt)
        assertEquals(1, logs[0].previousBox)
        assertEquals(2, logs[0].newBox)
        assertEquals(t1, logs[0].reviewedAt)
        assertEquals(bioId, logs[0].subjectIdAtReview)
        assertEquals(deckId, logs[0].deckIdAtReview)
        assertEquals("Biología", logs[0].subjectNameAtReview)

        assertFalse(logs[1].knewIt)
        assertEquals(2, logs[1].previousBox)
        assertEquals(1, logs[1].newBox)
        assertEquals(t2, logs[1].reviewedAt)
    }

    @Test
    fun reviewHistory_doubleTapIsIgnored_andUndoDeletesLogCompletely(): Unit = runBlocking {
        val dao = database.studyDao()
        val deckId = dao.insertDeck(DeckEntity(name = "Mazo", createdAt = fakeNowMillis))
        val cardId = dao.insertFlashcard(
            FlashcardEntity(deckId = deckId, front = "Q1", back = "A1", box = 1, nextReviewAt = fakeNowMillis, createdAt = fakeNowMillis)
        )

        val vm = createViewModel()
        val uiJob: Job = launch { vm.uiState.collect {} }
        val statsJob: Job = launch { vm.statsState.collect {} }
        try {
            withTimeout(5_000L) { vm.uiState.first { it.flashcards.any { c -> c.id == cardId } } }
            vm.startReviewForDeck(deckId)
            withTimeout(5_000L) { vm.uiState.first { it.currentReviewCardId == cardId } }
            vm.flipCurrentCard()
            withTimeout(5_000L) { vm.uiState.first { it.isCardFlipped } }

            // Rapid double-tap on "La sabía" must record only ONCE
            vm.answerCurrentCard(knewIt = true)
            vm.answerCurrentCard(knewIt = true)

            withTimeout(5_000L) { vm.uiState.first { it.canUndoReview && it.totalReviewLogsCount == 1 } }
            assertEquals(1, dao.getAllReviewLogsOnce().size)

            // Undo must restore card AND delete the review log row
            vm.undoLastReviewAnswer()
            withTimeout(5_000L) { vm.uiState.first { !it.canUndoReview && it.totalReviewLogsCount == 0 } }
            assertEquals(0, dao.getAllReviewLogsOnce().size)
            assertEquals(1, repository.getFlashcardByIdOnce(cardId)!!.box)
            val statsAfterUndo = withTimeout(5_000L) {
                vm.statsState.first { it.totalReviews == 0 && it.accuracyPercent == null }
            }
            assertEquals(0, statsAfterUndo.totalReviews)
            assertNull(statsAfterUndo.accuracyPercent)
        } finally {
            uiJob.cancel()
            statsJob.cancel()
        }
    }

    @Test
    fun reviewHistory_persistsAcrossDatabaseCloseAndReopen(): Unit = runBlocking {
        val dbFile = File(context.cacheDir, "phase3_persist_test.db")
        if (dbFile.exists()) dbFile.delete()
        try {
            val db1 = Room.databaseBuilder(context, StudyDatabase::class.java, dbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val repo1 = StudyRepository(db1)
            val deckId = db1.studyDao().insertDeck(DeckEntity(name = "Persist", createdAt = fakeNowMillis))
            val cardId = db1.studyDao().insertFlashcard(
                FlashcardEntity(deckId = deckId, front = "F", back = "B", box = 1, nextReviewAt = fakeNowMillis, createdAt = fakeNowMillis)
            )
            val card = repo1.getFlashcardByIdOnce(cardId)!!
            repo1.answerFlashcardWithLog(card, knewIt = true, now = fakeNowMillis)
            db1.close()

            val db2 = Room.databaseBuilder(context, StudyDatabase::class.java, dbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val logs = db2.studyDao().getAllReviewLogsOnce()
            assertEquals(1, logs.size)
            assertTrue(logs.first().knewIt)
            assertEquals(cardId, logs.first().flashcardId)
            db2.close()
        } finally {
            dbFile.delete()
        }
    }

    // --- B. General Statistics, Streaks, 7d/30d Activity & Subject Progress ---

    @Test
    fun statsCalculator_distinguishesUniqueCardsFromReviews_andComputesTrueAccuracy(): Unit = runBlocking {
        val card1 = FlashcardEntity(id = 1, deckId = 10, front = "C1", back = "B1", box = 3, nextReviewAt = fakeNowMillis + 1000L)
        val card2 = FlashcardEntity(id = 2, deckId = 10, front = "C2", back = "B2", box = 1, nextReviewAt = fakeNowMillis - 1000L)
        val deck = DeckEntity(id = 10, name = "D", subjectId = 100)
        val subject = SubjectEntity(id = 100, name = "Filosofía")

        // card1 reviewed 5 times (3 right, 2 wrong); even though card1 is now Box 3, accuracy must be 60%
        val logs = listOf(
            ReviewLogEntity(id = 1, flashcardId = 1, reviewedAt = fakeNowMillis - 4_000L, knewIt = false, previousBox = 1, newBox = 1, subjectIdAtReview = 100, deckIdAtReview = 10, subjectNameAtReview = "Filosofía"),
            ReviewLogEntity(id = 2, flashcardId = 1, reviewedAt = fakeNowMillis - 3_000L, knewIt = false, previousBox = 1, newBox = 1, subjectIdAtReview = 100, deckIdAtReview = 10, subjectNameAtReview = "Filosofía"),
            ReviewLogEntity(id = 3, flashcardId = 1, reviewedAt = fakeNowMillis - 2_000L, knewIt = true, previousBox = 1, newBox = 2, subjectIdAtReview = 100, deckIdAtReview = 10, subjectNameAtReview = "Filosofía"),
            ReviewLogEntity(id = 4, flashcardId = 1, reviewedAt = fakeNowMillis - 1_000L, knewIt = true, previousBox = 2, newBox = 3, subjectIdAtReview = 100, deckIdAtReview = 10, subjectNameAtReview = "Filosofía"),
            ReviewLogEntity(id = 5, flashcardId = 1, reviewedAt = fakeNowMillis, knewIt = true, previousBox = 3, newBox = 3, subjectIdAtReview = 100, deckIdAtReview = 10, subjectNameAtReview = "Filosofía")
        )

        val stats = StudyStatsCalculator.calculate(
            subjects = listOf(subject),
            decks = listOf(deck),
            cards = listOf(card1, card2),
            topics = emptyList(),
            reviewLogs = logs,
            explanationLogs = emptyList(),
            nowMillis = fakeNowMillis,
            timeZone = utc
        )

        assertEquals(5, stats.totalReviews)
        assertEquals(1, stats.uniqueCardsReviewed)
        assertEquals(3, stats.correctReviews)
        assertEquals(2, stats.incorrectReviews)
        assertEquals(60, stats.accuracyPercent)
        assertEquals(2, stats.totalCards)
        assertEquals(1, stats.box1Count)
        assertEquals(0, stats.box2Count)
        assertEquals(1, stats.box3Count)
        assertEquals(1, stats.dueCardsCount)
    }

    @Test
    fun statsCalculator_computesCurrentStreakBestStreakWeekAndMonthCorrectly() {
        val today = utcMillis(2026, Calendar.DECEMBER, 30, 12, 0)
        fun dayAgo(days: Int) = today - days * SpacedRepetition.DAY_MILLIS

        // Best streak = 4 days (days 15, 14, 13, 12 ago); Current streak = 3 days (days 3, 2, 1 ago — still alive today!)
        val logs = listOf(
            ReviewLogEntity(id = 1, flashcardId = 1, reviewedAt = dayAgo(15), knewIt = true, previousBox = 1, newBox = 2),
            ReviewLogEntity(id = 2, flashcardId = 1, reviewedAt = dayAgo(14), knewIt = true, previousBox = 2, newBox = 3),
            ReviewLogEntity(id = 3, flashcardId = 1, reviewedAt = dayAgo(13), knewIt = true, previousBox = 3, newBox = 3),
            ReviewLogEntity(id = 4, flashcardId = 1, reviewedAt = dayAgo(12), knewIt = false, previousBox = 3, newBox = 1),
            ReviewLogEntity(id = 5, flashcardId = 1, reviewedAt = dayAgo(3), knewIt = true, previousBox = 1, newBox = 2),
            ReviewLogEntity(id = 6, flashcardId = 1, reviewedAt = dayAgo(2), knewIt = true, previousBox = 2, newBox = 3),
            ReviewLogEntity(id = 7, flashcardId = 1, reviewedAt = dayAgo(1), knewIt = true, previousBox = 3, newBox = 3),
            // Outside 30-day window
            ReviewLogEntity(id = 8, flashcardId = 1, reviewedAt = dayAgo(40), knewIt = true, previousBox = 1, newBox = 2)
        )

        val stats = StudyStatsCalculator.calculate(
            subjects = emptyList(),
            decks = emptyList(),
            cards = emptyList(),
            topics = emptyList(),
            reviewLogs = logs,
            explanationLogs = emptyList(),
            nowMillis = today,
            timeZone = utc
        )

        assertEquals(8, stats.activeDaysCount)
        assertEquals(3, stats.currentStreakDays)
        assertEquals(4, stats.bestStreakDays)
        assertEquals(7, stats.last7Days.size)
        assertEquals(3, stats.last7Days.sumOf { it.reviewsCount })
        assertEquals(30, stats.last30Days.size)
        assertEquals(7, stats.last30Days.sumOf { it.reviewsCount })

        // Advance 2 more days without activity -> current streak drops to 0, best streak remains 4
        val laterStats = StudyStatsCalculator.calculate(
            subjects = emptyList(),
            decks = emptyList(),
            cards = emptyList(),
            topics = emptyList(),
            reviewLogs = logs,
            explanationLogs = emptyList(),
            nowMillis = today + 2 * SpacedRepetition.DAY_MILLIS,
            timeZone = utc
        )
        assertEquals(0, laterStats.currentStreakDays)
        assertEquals(4, laterStats.bestStreakDays)
    }

    @Test
    fun statsCalculator_preservesHistoricalSubjectAttributionWhenDeckMoves(): Unit = runBlocking {
        val dao = database.studyDao()
        val bioId = dao.insertSubject(SubjectEntity(name = "Biología", createdAt = fakeNowMillis))
        val psyId = dao.insertSubject(SubjectEntity(name = "Psicología", createdAt = fakeNowMillis))
        val deckId = dao.insertDeck(DeckEntity(name = "Neuro", subjectId = bioId, createdAt = fakeNowMillis))
        val cardId = dao.insertFlashcard(
            FlashcardEntity(deckId = deckId, front = "Sinapsis", back = "Conexión", box = 1, nextReviewAt = fakeNowMillis, createdAt = fakeNowMillis)
        )
        val card = repository.getFlashcardByIdOnce(cardId)!!

        // Review while deck belongs to Biología
        repository.answerFlashcardWithLog(card, knewIt = true, now = fakeNowMillis)
        // Reassign deck from Biología to Psicología
        repository.assignDeckSubject(deckId, psyId)

        val stats = StudyStatsCalculator.calculate(
            subjects = dao.getAllSubjectsOnce(),
            decks = dao.getAllDecksOnce(),
            cards = dao.getAllFlashcardsOnce(),
            topics = dao.getAllFeynmanTopicsOnce(),
            reviewLogs = dao.getAllReviewLogsOnce(),
            explanationLogs = dao.getAllFeynmanExplanationLogsOnce(),
            nowMillis = fakeNowMillis,
            timeZone = utc
        )

        val bioStats = stats.subjectStats.first { it.subjectId == bioId }
        val psyStats = stats.subjectStats.first { it.subjectId == psyId }

        // Historical review remains attributed to Biología; current card count moved to Psicología
        assertEquals(1, bioStats.reviewCount)
        assertEquals(0, bioStats.cardCount)
        assertEquals(0, psyStats.reviewCount)
        assertEquals(1, psyStats.cardCount)
    }

    // --- C. Feynman Explanation History ---

    @Test
    fun feynmanHistory_savesVersionsDeduplicatesIdenticalSurvivesEditAndCascadesOnDelete(): Unit = runBlocking {
        val dao = database.studyDao()
        val topicId = repository.createFeynmanTopic(
            title = "Fotosíntesis",
            deckId = null,
            subjectId = null,
            keyPoints = listOf("Luz", "Clorofila")
        )
        val topic = repository.getFeynmanTopicByIdOnce(topicId)!!

        val t1 = fakeNowMillis - 10_000L
        repository.updateFeynmanExplanation(topic, "Las plantas usan luz solar.", now = t1)
        // Identical explanation with identical key points should NOT duplicate
        repository.updateFeynmanExplanation(topic, "Las plantas usan luz solar.", now = t1 + 1_000L)
        assertEquals(1, dao.getAllFeynmanExplanationLogsOnce().size)

        // Edit metadata & key points -> history stays intact!
        repository.updateFeynmanTopicDetails(
            topicId = topicId,
            title = "Fotosíntesis avanzada",
            deckId = null,
            subjectId = null,
            keyPoints = listOf("Luz", "Clorofila", "ATP")
        )
        assertEquals(1, dao.getAllFeynmanExplanationLogsOnce().size)

        // Second distinct explanation appends new version while preserving first
        val t2 = fakeNowMillis
        val updatedTopic = repository.getFeynmanTopicByIdOnce(topicId)!!
        repository.updateFeynmanExplanation(updatedTopic, "Fase luminosa genera ATP y oxígeno.", now = t2)

        val logs = dao.getAllFeynmanExplanationLogsOnce()
        assertEquals(2, logs.size)
        assertEquals("Las plantas usan luz solar.", logs[0].explanation)
        assertEquals(listOf("Luz", "Clorofila"), logs[0].keyPointsSnapshotList())
        assertEquals("Fase luminosa genera ATP y oxígeno.", logs[1].explanation)
        assertEquals(listOf("Luz", "Clorofila", "ATP"), logs[1].keyPointsSnapshotList())

        // Deleting topic cascades cleanly to explanation logs (no orphans)
        repository.deleteFeynmanTopic(topicId)
        assertTrue(dao.getAllFeynmanExplanationLogsOnce().isEmpty())
    }

    // --- D. Integrity: deleting cards preserves review history safely ---

    @Test
    fun deletingCard_setsFlashcardIdNullAndPreservesHistoricalCounts(): Unit = runBlocking {
        val dao = database.studyDao()
        val deckId = dao.insertDeck(DeckEntity(name = "Temporal", createdAt = fakeNowMillis))
        val cardId = dao.insertFlashcard(
            FlashcardEntity(deckId = deckId, front = "Borrarme", back = "Adiós", box = 1, nextReviewAt = fakeNowMillis, createdAt = fakeNowMillis)
        )
        val card = repository.getFlashcardByIdOnce(cardId)!!
        repository.answerFlashcardWithLog(card, knewIt = true, now = fakeNowMillis)

        repository.deleteFlashcard(cardId)

        val logs = dao.getAllReviewLogsOnce()
        assertEquals(1, logs.size)
        assertNull(logs.first().flashcardId)

        val stats = StudyStatsCalculator.calculate(
            subjects = dao.getAllSubjectsOnce(),
            decks = dao.getAllDecksOnce(),
            cards = dao.getAllFlashcardsOnce(),
            topics = dao.getAllFeynmanTopicsOnce(),
            reviewLogs = logs,
            explanationLogs = emptyList(),
            nowMillis = fakeNowMillis,
            timeZone = utc
        )
        assertEquals(1, stats.totalReviews)
        assertEquals(1, stats.correctReviews)
        assertEquals(0, stats.uniqueCardsReviewed)
        assertEquals(1, stats.reviewsFromDeletedCards)
        assertEquals(100, stats.accuracyPercent)
    }

    // --- E. Room v2 -> v3 Non-Destructive Migration ---

    @Test
    fun migration2To3_preservesAllExistingDataAndCreatesEmptyHistoryTables(): Unit = runBlocking {
        val dbFile = File(context.cacheDir, "migration_v2_v3_test.db")
        if (dbFile.exists()) dbFile.delete()
        try {
            // Create a genuine v2 SQLite database directly
            val rawDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
            rawDb.version = 2
            rawDb.execSQL("CREATE TABLE `subjects` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
            rawDb.execSQL("CREATE TABLE `decks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `subjectId` INTEGER)")
            rawDb.execSQL("CREATE TABLE `flashcards` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `deckId` INTEGER NOT NULL, `front` TEXT NOT NULL, `back` TEXT NOT NULL, `box` INTEGER NOT NULL, `nextReviewAt` INTEGER NOT NULL, `lastReviewedAt` INTEGER, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`deckId`) REFERENCES `decks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            rawDb.execSQL("CREATE INDEX `index_flashcards_deckId` ON `flashcards` (`deckId`)")
            rawDb.execSQL("CREATE TABLE `feynman_topics` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `deckId` INTEGER, `keyPointsJson` TEXT NOT NULL, `lastExplanation` TEXT NOT NULL, `lastReviewedAt` INTEGER, `createdAt` INTEGER NOT NULL, `subjectId` INTEGER)")
            rawDb.execSQL("INSERT INTO `subjects` (`id`, `name`, `createdAt`) VALUES (1, 'Historia', 100)")
            rawDb.execSQL("INSERT INTO `decks` (`id`, `name`, `description`, `colorIndex`, `createdAt`, `subjectId`) VALUES (10, 'Roma', 'Imperio', 0, 100, 1)")
            rawDb.execSQL("INSERT INTO `flashcards` (`id`, `deckId`, `front`, `back`, `box`, `nextReviewAt`, `lastReviewedAt`, `createdAt`) VALUES (20, 10, 'Augusto', 'Primer emperador', 2, 500, 200, 100)")
            rawDb.execSQL("INSERT INTO `feynman_topics` (`id`, `title`, `deckId`, `keyPointsJson`, `lastExplanation`, `lastReviewedAt`, `createdAt`, `subjectId`) VALUES (30, 'Pax Romana', 10, '[\"Paz\"]', 'Nota previa', 300, 100, 1)")
            rawDb.close()

            // Room automatically executes MIGRATION_2_3 -> MIGRATION_3_4 and validates every table, column, index & FK against v4!
            val migratedDb = Room.databaseBuilder(context, StudyDatabase::class.java, dbFile.absolutePath)
                .addMigrations(StudyDatabase.MIGRATION_1_2, StudyDatabase.MIGRATION_2_3, StudyDatabase.MIGRATION_3_4)
                .allowMainThreadQueries()
                .build()
            val dao = migratedDb.studyDao()
            assertEquals("Historia", dao.getAllSubjectsOnce().single().name)
            assertEquals("Roma", dao.getAllDecksOnce().single().name)
            assertEquals("Augusto", dao.getAllFlashcardsOnce().single().front)
            assertEquals("Nota previa", dao.getAllFeynmanTopicsOnce().single().lastExplanation)
            // No fabricated historical records!
            assertTrue(dao.getAllReviewLogsOnce().isEmpty())
            assertTrue(dao.getAllFeynmanExplanationLogsOnce().isEmpty())
            migratedDb.close()
        } finally {
            dbFile.delete()
        }
    }

    // --- F. Backup v1, v2 & v3 Compatibility ---

    @Test
    fun backup_restoresV1V2WithoutFabricatingHistory_andRoundTripsV3WithHistory(): Unit = runBlocking {
        // v2 JSON without history sections
        val v2Json = """
            {
              "app": "Lumen",
              "version": 2,
              "exportedAt": 1700000000000,
              "subjects": [{ "id": 1, "name": "Lógica", "createdAt": 100 }],
              "decks": [{ "id": 10, "name": "Mazo v2", "description": "", "colorIndex": 0, "subjectId": 1, "createdAt": 100 }],
              "flashcards": [{ "id": 20, "deckId": 10, "front": "P", "back": "R", "box": 2, "nextReviewAt": 500, "lastReviewedAt": 400, "createdAt": 100 }],
              "feynmanTopics": [{ "id": 30, "title": "Tema v2", "deckId": 10, "subjectId": 1, "keyPoints": ["K"], "lastExplanation": "Antigua", "lastReviewedAt": 400, "createdAt": 100 }]
            }
        """.trimIndent()

        val v2Payload = BackupSerializer.parseAndValidate(v2Json).getOrThrow()
        assertEquals(2, v2Payload.version)
        assertFalse(v2Payload.hasHistorySection)
        assertTrue(v2Payload.reviewLogs.isEmpty())
        assertTrue(v2Payload.feynmanExplanationLogs.isEmpty())

        repository.applyBackupPayload(v2Payload)
        val dao = database.studyDao()
        assertTrue(dao.getAllReviewLogsOnce().isEmpty())
        assertTrue(dao.getAllFeynmanExplanationLogsOnce().isEmpty())

        // Now add review history & Feynman explanation history, export v3, and restore cleanly
        val card = repository.getFlashcardByIdOnce(20)!!
        repository.answerFlashcardWithLog(card, knewIt = true, now = fakeNowMillis)
        val topic = repository.getFeynmanTopicByIdOnce(30)!!
        repository.updateFeynmanExplanation(topic, "Nueva explicación v3", now = fakeNowMillis)

        val v3Json = repository.exportBackupJson()
        val v3Parsed = BackupSerializer.parseAndValidate(v3Json).getOrThrow()
        assertEquals(4, v3Parsed.version)
        assertTrue(v3Parsed.hasHistorySection)
        assertEquals(1, v3Parsed.reviewLogs.size)
        assertEquals(1, v3Parsed.feynmanExplanationLogs.size)

        // Corrupt v3 backup referencing non-existent topic must be rejected
        val invalidV3 = """
            {
              "app": "Lumen",
              "version": 3,
              "subjects": [],
              "decks": [],
              "flashcards": [],
              "feynmanTopics": [],
              "feynmanExplanationLogs": [
                { "id": 1, "topicId": 999, "explanation": "Orphan", "keyPointsSnapshot": [], "createdAt": 100 }
              ]
            }
        """.trimIndent()
        assertTrue(BackupSerializer.parseAndValidate(invalidV3).isFailure)

        // Restore valid v3 payload into database
        val summary = repository.applyBackupPayload(v3Parsed)
        assertEquals(4, summary.version)
        assertEquals(1, summary.reviewLogsCount)
        assertEquals(1, summary.explanationLogsCount)
        assertEquals(1, dao.getAllReviewLogsOnce().size)
        assertEquals(1, dao.getAllFeynmanExplanationLogsOnce().size)
        assertEquals("Nueva explicación v3", dao.getAllFeynmanExplanationLogsOnce().single().explanation)
    }
}
