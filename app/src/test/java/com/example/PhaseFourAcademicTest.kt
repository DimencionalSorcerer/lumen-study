package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AcademicPeriodEntity
import com.example.data.AcademicPeriodStatus
import com.example.data.BackupPrefs
import com.example.data.BackupSerializer
import com.example.data.CurriculumGraphValidator
import com.example.data.CurriculumRelationEntity
import com.example.data.CurriculumRelationType
import com.example.data.DeckEntity
import com.example.data.FeynmanExplanationLogEntity
import com.example.data.FeynmanTopicEntity
import com.example.data.FlashcardEntity
import com.example.data.ReviewLogEntity
import com.example.data.StatsScopeFilter
import com.example.data.StudyDatabase
import com.example.data.StudyLinkEntity
import com.example.data.StudyRepository
import com.example.data.StudyStatsCalculator
import com.example.data.SubjectEntity
import com.example.data.SubjectStatus
import com.example.data.encodeKeyPoints
import com.example.ui.StudyViewModel
import com.example.ui.SubjectDetailUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import org.junit.Assert.assertNotEquals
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
class PhaseFourAcademicTest {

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

    // --- A. Period lifecycle & single-active rule ---

    @Test
    fun academicPeriods_singleActiveRuleAndStatusTransitions(): Unit = runBlocking {
        val p1 = repository.createAcademicPeriod(
            name = "2026 - Semestre 1",
            year = 2026,
            startDate = utcMillis(2026, Calendar.MARCH, 1),
            endDate = utcMillis(2026, Calendar.JULY, 15),
            status = AcademicPeriodStatus.ACTIVE
        ).getOrThrow()

        val p2 = repository.createAcademicPeriod(
            name = "2026 - Semestre 2",
            year = 2026,
            startDate = utcMillis(2026, Calendar.AUGUST, 10),
            endDate = utcMillis(2026, Calendar.DECEMBER, 20),
            status = AcademicPeriodStatus.PLANNED
        ).getOrThrow()

        // Invalid date range rejected
        val invalidRange = repository.createAcademicPeriod(
            name = "Rango inválido",
            year = 2026,
            startDate = utcMillis(2026, Calendar.DECEMBER, 1),
            endDate = utcMillis(2026, Calendar.JANUARY, 1),
            status = AcademicPeriodStatus.PLANNED
        )
        assertTrue(invalidRange.isFailure)

        // Activating p2 moves p1 to FINISHED so only 1 period is ACTIVE
        repository.activatePeriod(p2, AcademicPeriodStatus.FINISHED).getOrThrow()
        val all = repository.getAllAcademicPeriodsOnce()
        assertEquals(1, all.count { it.periodStatus() == AcademicPeriodStatus.ACTIVE })
        assertEquals(AcademicPeriodStatus.FINISHED, all.first { it.id == p1 }.periodStatus())
        assertEquals(AcademicPeriodStatus.ACTIVE, all.first { it.id == p2 }.periodStatus())

        // Archiving p1 preserves it (never deletes)
        repository.setPeriodStatus(p1, AcademicPeriodStatus.ARCHIVED).getOrThrow()
        val afterArchive = repository.getAllAcademicPeriodsOnce()
        assertEquals(2, afterArchive.size)
        assertEquals(AcademicPeriodStatus.ARCHIVED, afterArchive.first { it.id == p1 }.periodStatus())
    }

    // --- B. Period-scoped subjects (same name in different periods stay independent) ---

    @Test
    fun subjects_sameNameInDifferentPeriodsStayIndependent(): Unit = runBlocking {
        val p1 = repository.createAcademicPeriod("2025 - II", 2025, null, null, AcademicPeriodStatus.ARCHIVED).getOrThrow()
        val p2 = repository.createAcademicPeriod("2026 - I", 2026, null, null, AcademicPeriodStatus.ACTIVE).getOrThrow()

        val s1 = repository.createSubjectInSpecificPeriod("Bioquímica", "BIO-1", "Primera cursada", p1, SubjectStatus.WITHDRAWN)
        val s2 = repository.createSubjectInSpecificPeriod("Bioquímica", "BIO-1", "Segunda cursada", p2, SubjectStatus.IN_PROGRESS)
        assertNotEquals(s1, s2)

        val d1 = repository.createDeck("Enzimas 2025", "", 0, s1)
        val d2 = repository.createDeck("Enzimas 2026", "", 1, s2)
        repository.createFlashcard(d1, "P1", "R1")
        repository.createFlashcard(d2, "P2", "R2")

        val vm = createViewModel()
        val collectJob = launch { vm.uiState.collect {} }
        val state = withTimeout(3000) {
            vm.uiState.first { it.subjects.size == 2 && it.activePeriod?.id == p2 }
        }
        // Only active period's subject appears in activePeriodSubjectSummaries
        assertEquals(1, state.activePeriodSubjectSummaries.size)
        assertEquals(s2, state.activePeriodSubjectSummaries.first().subject.id)
        assertEquals(1, state.archivedPeriodCards.size)
        assertEquals(p1, state.archivedPeriodCards.first().period.id)
        collectJob.cancel()
    }

    // --- C. Prerequisites (directional, bidirectional lookup, cycle/self/dup rejection) ---

    @Test
    fun prerequisites_validateSelfDuplicatesCyclesAndDeleteSafely(): Unit = runBlocking {
        val dao = database.studyDao()
        val p = repository.createAcademicPeriod("2026", 2026, null, null, AcademicPeriodStatus.ACTIVE).getOrThrow()
        val bio1 = repository.createSubjectInSpecificPeriod("Biología I", null, null, p)
        val bio2 = repository.createSubjectInSpecificPeriod("Biología II", null, null, p)
        val genetica = repository.createSubjectInSpecificPeriod("Genética", null, null, p)

        // Self-prerequisite rejected
        assertTrue(repository.addPrerequisite(bio1, bio1).isFailure)

        // Valid chain: bio1 -> bio2 -> genetica
        val r1 = repository.addPrerequisite(bio1, bio2, "Base celular").getOrThrow()
        repository.addPrerequisite(bio2, genetica).getOrThrow()

        // Duplicate rejected
        assertTrue(repository.addPrerequisite(bio1, bio2).isFailure)

        // Indirect 3-node cycle rejected: genetica -> bio1
        assertTrue(repository.addPrerequisite(genetica, bio1).isFailure)
        // Direct 2-node cycle rejected: bio2 -> bio1
        assertTrue(repository.addPrerequisite(bio2, bio1).isFailure)

        // Verify pure helper detects cycle cleanly
        assertTrue(CurriculumGraphValidator.hasPrerequisiteCycle(listOf(bio1 to bio2, bio2 to genetica, genetica to bio1)))
        assertFalse(CurriculumGraphValidator.hasPrerequisiteCycle(listOf(bio1 to bio2, bio2 to genetica)))

        // Deleting relation keeps all subjects intact
        repository.deleteCurriculumRelation(r1)
        assertEquals(3, dao.getAllSubjectsOnce().size)
        assertEquals(1, dao.getAllCurriculumRelationsOnce().size)
    }

    // --- D. Corequisites (symmetric, canonical duplicate rejection) ---

    @Test
    fun corequisites_areSymmetricAndRejectReversedDuplicates(): Unit = runBlocking {
        val dao = database.studyDao()
        val p = repository.createAcademicPeriod("2026", 2026, null, null, AcademicPeriodStatus.ACTIVE).getOrThrow()
        val teoria = repository.createSubjectInSpecificPeriod("Física Teórica", null, null, p)
        val lab = repository.createSubjectInSpecificPeriod("Lab de Física", null, null, p)

        assertTrue(repository.addCorequisite(teoria, teoria).isFailure)
        val id = repository.addCorequisite(lab, teoria, "Simultáneas").getOrThrow()
        // Reversed order must be rejected as duplicate!
        assertTrue(repository.addCorequisite(teoria, lab).isFailure)

        val rel = dao.getAllCurriculumRelationsOnce().single()
        assertEquals(minOf(teoria, lab), rel.sourceSubjectId)
        assertEquals(maxOf(teoria, lab), rel.targetSubjectId)
        assertEquals(CurriculumRelationType.COREQUISITE, rel.type())

        repository.deleteCurriculumRelation(id)
        assertEquals(0, dao.getAllCurriculumRelationsOnce().size)
        assertEquals(2, dao.getAllSubjectsOnce().size)
    }

    // --- E. Personal Study Links (symmetric, no duplication, read-only consultation) ---

    @Test
    fun studyLinks_enableReadOnlyCrossSubjectConsultationWithoutDuplicatingCards(): Unit = runBlocking {
        val dao = database.studyDao()
        val pOld = repository.createAcademicPeriod("2025 - I", 2025, null, null, AcademicPeriodStatus.ARCHIVED).getOrThrow()
        val pNow = repository.createAcademicPeriod("2026 - I", 2026, null, null, AcademicPeriodStatus.ACTIVE).getOrThrow()

        val histo = repository.createSubjectInSpecificPeriod("Histología", null, null, pOld, SubjectStatus.COMPLETED)
        val pato = repository.createSubjectInSpecificPeriod("Patología", null, null, pNow, SubjectStatus.IN_PROGRESS)
        val deckHisto = repository.createDeck("Tejidos", "", 0, histo)
        repository.createFlashcard(deckHisto, "Epitelio", "Tejido de revestimiento")

        // Create link from pato -> histo
        assertTrue(repository.addStudyLink(pato, pato).isFailure)
        val linkId = repository.addStudyLink(pato, histo, "Repasar tejidos base").getOrThrow()
        // Reversed duplicate rejected
        assertTrue(repository.addStudyLink(histo, pato).isFailure)

        // Zero card duplication!
        assertEquals(1, dao.getAllFlashcardsOnce().size)

        // Toggle active/historical
        repository.setStudyLinkActive(linkId, false)
        assertFalse(dao.getAllStudyLinksOnce().single().isActive)

        // ViewModel opens linked subject in read-only mode, no review logs created
        val vm = createViewModel()
        val collectJob = launch { vm.subjectDetailState.collect {} }
        vm.openSubjectDetail(histo, readOnlyFromSubjectName = "Patología")
        val ready = withTimeout(3000) {
            vm.subjectDetailState.first { it is SubjectDetailUiState.Ready }
        } as SubjectDetailUiState.Ready
        assertEquals("Patología", ready.readOnlyFromSubjectName)
        assertEquals(1, ready.cards.size)
        assertEquals(1, ready.studyLinks.size)
        assertEquals(pato, ready.studyLinks.first().relatedSubject.id)
        assertEquals(0, dao.getAllReviewLogsOnce().size)

        // Explicit unlock switches out of read-only mode
        vm.unlockActiveSubjectForEditing()
        val unlocked = withTimeout(3000) {
            vm.subjectDetailState.first { it is SubjectDetailUiState.Ready && it.readOnlyFromSubjectName == null }
        } as SubjectDetailUiState.Ready
        assertNull(unlocked.readOnlyFromSubjectName)

        // Deleting link never deletes cards or subjects
        repository.deleteStudyLink(linkId)
        assertEquals(1, dao.getAllFlashcardsOnce().size)
        assertEquals(2, dao.getAllSubjectsOnce().size)
        collectJob.cancel()
    }

    // --- F. Integrity on period delete & stats scoping ---

    @Test
    fun deletePeriodKeepingSubjectsAndStatsScoping_preserveHistoricalSnapshots(): Unit = runBlocking {
        val dao = database.studyDao()
        val p1 = repository.createAcademicPeriod("2025", 2025, null, null, AcademicPeriodStatus.FINISHED).getOrThrow()
        val p2 = repository.createAcademicPeriod("2026", 2026, null, null, AcademicPeriodStatus.ACTIVE).getOrThrow()

        val s1 = repository.createSubjectInSpecificPeriod("Química", null, null, p1)
        val s2 = repository.createSubjectInSpecificPeriod("Fisiología", null, null, p2)
        val d1 = repository.createDeck("Ácidos", "", 0, s1)
        val d2 = repository.createDeck("Renal", "", 1, s2)
        val c1 = repository.createFlashcard(d1, "pH", "Log negativo H+")
        val c2 = repository.createFlashcard(d2, "Nefrona", "Unidad funcional")

        repository.answerFlashcardWithLog(repository.getFlashcardByIdOnce(c1)!!, knewIt = true, now = fakeNowMillis)
        repository.answerFlashcardWithLog(repository.getFlashcardByIdOnce(c2)!!, knewIt = false, now = fakeNowMillis)

        val periods = dao.getAllAcademicPeriodsOnce()
        val subjects = dao.getAllSubjectsOnce()
        val decks = dao.getAllDecksOnce()
        val cards = dao.getAllFlashcardsOnce()
        val topics = dao.getAllFeynmanTopicsOnce()
        val logs = dao.getAllReviewLogsOnce()
        val expLogs = dao.getAllFeynmanExplanationLogsOnce()

        val allStats = StudyStatsCalculator.calculate(periods, subjects, decks, cards, topics, logs, expLogs, fakeNowMillis, utc, StatsScopeFilter.All)
        assertEquals(2, allStats.totalReviews)
        assertEquals(50, allStats.accuracyPercent)

        val p2Stats = StudyStatsCalculator.calculate(periods, subjects, decks, cards, topics, logs, expLogs, fakeNowMillis, utc, StatsScopeFilter.Period(p2))
        assertEquals(1, p2Stats.totalReviews)
        assertEquals(0, p2Stats.accuracyPercent)
        assertEquals(1, p2Stats.totalCards)

        val s1Stats = StudyStatsCalculator.calculate(periods, subjects, decks, cards, topics, logs, expLogs, fakeNowMillis, utc, StatsScopeFilter.Subject(s1))
        assertEquals(1, s1Stats.totalReviews)
        assertEquals(100, s1Stats.accuracyPercent)

        // Delete period keeping subjects: subjects remain intact with periodId = null
        val statsBeforeDelete = repository.getPeriodDeleteStatsOnce(p1)
        assertEquals(1, statsBeforeDelete.subjectsCount)
        assertEquals(1, statsBeforeDelete.cardsCount)

        repository.deletePeriodKeepingSubjects(p1)
        val survivingSubject = dao.getSubjectByIdOnce(s1)
        assertNotNull(survivingSubject)
        assertNull(survivingSubject!!.periodId)
        assertEquals(2, dao.getAllReviewLogsOnce().size)

        // Delete period with subjects: decks/topics move to Sin materia, history snapshots preserved
        repository.deletePeriodWithSubjects(p2)
        assertNull(dao.getSubjectByIdOnce(s2))
        assertNull(dao.getDeckByIdOnce(d2)!!.subjectId)
        assertEquals(2, dao.getAllReviewLogsOnce().size)
    }

    // --- G. Real Room v3 -> v4 Migration (with data & empty) ---

    @Test
    fun migration3To4_preservesAllExistingDataWithoutFabricatingDatesOrRelations(): Unit = runBlocking {
        val dbFile = File(context.cacheDir, "migration_v3_to_v4_${System.nanoTime()}.db")
        if (dbFile.exists()) dbFile.delete()

        val rawDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        try {
            rawDb.execSQL("CREATE TABLE IF NOT EXISTS `subjects` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
            rawDb.execSQL("CREATE TABLE IF NOT EXISTS `decks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `subjectId` INTEGER)")
            rawDb.execSQL("CREATE TABLE IF NOT EXISTS `flashcards` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `deckId` INTEGER NOT NULL, `front` TEXT NOT NULL, `back` TEXT NOT NULL, `box` INTEGER NOT NULL, `nextReviewAt` INTEGER NOT NULL, `lastReviewedAt` INTEGER, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`deckId`) REFERENCES `decks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_flashcards_deckId` ON `flashcards` (`deckId`)")
            rawDb.execSQL("CREATE TABLE IF NOT EXISTS `feynman_topics` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `deckId` INTEGER, `keyPointsJson` TEXT NOT NULL, `lastExplanation` TEXT NOT NULL, `lastReviewedAt` INTEGER, `createdAt` INTEGER NOT NULL, `subjectId` INTEGER)")
            rawDb.execSQL("CREATE TABLE IF NOT EXISTS `review_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `flashcardId` INTEGER, `reviewedAt` INTEGER NOT NULL, `knewIt` INTEGER NOT NULL, `previousBox` INTEGER NOT NULL, `newBox` INTEGER NOT NULL, `subjectIdAtReview` INTEGER, `deckIdAtReview` INTEGER, `subjectNameAtReview` TEXT NOT NULL, FOREIGN KEY(`flashcardId`) REFERENCES `flashcards`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_review_logs_flashcardId` ON `review_logs` (`flashcardId`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_review_logs_reviewedAt` ON `review_logs` (`reviewedAt`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_review_logs_subjectIdAtReview` ON `review_logs` (`subjectIdAtReview`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_review_logs_deckIdAtReview` ON `review_logs` (`deckIdAtReview`)")
            rawDb.execSQL("CREATE TABLE IF NOT EXISTS `feynman_explanation_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `topicId` INTEGER NOT NULL, `explanation` TEXT NOT NULL, `keyPointsSnapshotJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`topicId`) REFERENCES `feynman_topics`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_feynman_explanation_logs_topicId` ON `feynman_explanation_logs` (`topicId`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_feynman_explanation_logs_createdAt` ON `feynman_explanation_logs` (`createdAt`)")

            rawDb.execSQL("INSERT INTO `subjects` (`id`, `name`, `createdAt`) VALUES (7, 'Filosofía Antigua', 1000)")
            rawDb.execSQL("INSERT INTO `decks` (`id`, `name`, `description`, `colorIndex`, `createdAt`, `subjectId`) VALUES (11, 'Platón', 'Ideas', 0, 1100, 7)")
            rawDb.execSQL("INSERT INTO `flashcards` (`id`, `deckId`, `front`, `back`, `box`, `nextReviewAt`, `lastReviewedAt`, `createdAt`) VALUES (21, 11, 'Alegoría', 'Caverna', 2, 2000, 1500, 1200)")
            rawDb.execSQL("INSERT INTO `feynman_topics` (`id`, `title`, `deckId`, `keyPointsJson`, `lastExplanation`, `lastReviewedAt`, `createdAt`, `subjectId`) VALUES (31, 'Mundo inteligible', 11, '[\"Formas\"]', 'Mi exp', 1600, 1300, 7)")
            rawDb.execSQL("INSERT INTO `review_logs` (`id`, `flashcardId`, `reviewedAt`, `knewIt`, `previousBox`, `newBox`, `subjectIdAtReview`, `deckIdAtReview`, `subjectNameAtReview`) VALUES (41, 21, 1500, 1, 1, 2, 7, 11, 'Filosofía Antigua')")
            rawDb.execSQL("INSERT INTO `feynman_explanation_logs` (`id`, `topicId`, `explanation`, `keyPointsSnapshotJson`, `createdAt`) VALUES (51, 31, 'Mi exp', '[\"Formas\"]', 1600)")
            rawDb.version = 3
        } finally {
            rawDb.close()
        }

        val migratedDb = Room.databaseBuilder(context, StudyDatabase::class.java, dbFile.absolutePath)
            .addMigrations(StudyDatabase.MIGRATION_1_2, StudyDatabase.MIGRATION_2_3, StudyDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = migratedDb.studyDao()
            val periods = dao.getAllAcademicPeriodsOnce()
            assertEquals(1, periods.size)
            val legacy = periods.single()
            assertEquals(StudyDatabase.LEGACY_MIGRATION_PERIOD_NAME, legacy.name)
            // Zero fabricated academic dates or years!
            assertNull(legacy.year)
            assertNull(legacy.startDate)
            assertNull(legacy.endDate)
            assertEquals(AcademicPeriodStatus.ACTIVE, legacy.periodStatus())

            val subjects = dao.getAllSubjectsOnce()
            assertEquals(1, subjects.size)
            assertEquals(7L, subjects.single().id)
            assertEquals("Filosofía Antigua", subjects.single().name)
            assertEquals(legacy.id, subjects.single().periodId)
            assertEquals(SubjectStatus.IN_PROGRESS, subjects.single().subjectStatus())

            assertEquals(1, dao.getAllDecksOnce().size)
            assertEquals(1, dao.getAllFlashcardsOnce().size)
            assertEquals(1, dao.getAllFeynmanTopicsOnce().size)
            assertEquals(1, dao.getAllReviewLogsOnce().size)
            assertEquals(1, dao.getAllFeynmanExplanationLogsOnce().size)
            // Zero fabricated relations or study links
            assertEquals(0, dao.getAllCurriculumRelationsOnce().size)
            assertEquals(0, dao.getAllStudyLinksOnce().size)
        } finally {
            migratedDb.close()
            dbFile.delete()
        }
    }

    // --- H. Backup JSON v4 round-trip, legacy v3 import & invalid payload rejection ---

    @Test
    fun backupV4_roundTripAndValidationRejectsCyclesDanglingRefsAndTwoActivePeriods(): Unit = runBlocking {
        val dao = database.studyDao()
        val p1 = repository.createAcademicPeriod("2025", 2025, utcMillis(2025, Calendar.MARCH, 1), utcMillis(2025, Calendar.JULY, 1), AcademicPeriodStatus.ARCHIVED).getOrThrow()
        val p2 = repository.createAcademicPeriod("2026", 2026, null, null, AcademicPeriodStatus.ACTIVE).getOrThrow()
        val s1 = repository.createSubjectInSpecificPeriod("Álgebra", "MAT-1", "Lineal", p1, SubjectStatus.COMPLETED)
        val s2 = repository.createSubjectInSpecificPeriod("Cálculo", "MAT-2", "Diferencial", p2, SubjectStatus.IN_PROGRESS)
        val d1 = repository.createDeck("Vectores", "", 0, s1)
        val c1 = repository.createFlashcard(d1, "Base", "Conjunto LI generador")
        val t1 = repository.createFeynmanTopic("Determinantes", d1, s1, listOf("Volumen"))
        repository.addPrerequisite(s1, s2, "Base matemática").getOrThrow()
        repository.addStudyLink(s1, s2, "Repaso de matrices").getOrThrow()
        repository.answerFlashcardWithLog(repository.getFlashcardByIdOnce(c1)!!, true, fakeNowMillis)
        repository.updateFeynmanExplanation(repository.getFeynmanTopicByIdOnce(t1)!!, "Exp det", fakeNowMillis)

        val json = repository.exportBackupJson()
        val parsed = BackupSerializer.parseAndValidate(json).getOrThrow()
        assertEquals(4, parsed.version)
        assertTrue(parsed.hasAcademicSection)
        assertEquals(2, parsed.academicPeriods.size)
        assertEquals(2, parsed.subjects.size)
        assertEquals(1, parsed.curriculumRelations.size)
        assertEquals(1, parsed.studyLinks.size)

        // Wipe and re-import into fresh state
        database.clearAllTables()
        val summary = repository.applyBackupPayload(parsed)
        assertEquals(4, summary.version)
        assertEquals(2, dao.getAllAcademicPeriodsOnce().size)
        assertEquals(2, dao.getAllSubjectsOnce().size)
        assertEquals(1, dao.getAllCurriculumRelationsOnce().size)
        assertEquals(1, dao.getAllStudyLinksOnce().size)
        assertEquals("MAT-1", dao.getSubjectByIdOnce(s1)!!.code)

        // Reject invalid v4: 2 active periods
        val twoActive = """
            { "app": "Lumen", "version": 4,
              "academicPeriods": [
                { "id": 1, "name": "A", "status": "ACTIVE" },
                { "id": 2, "name": "B", "status": "ACTIVE" }
              ],
              "subjects": [], "decks": [], "flashcards": [] }
        """.trimIndent()
        assertTrue(BackupSerializer.parseAndValidate(twoActive).isFailure)

        // Reject invalid v4: prerequisite cycle
        val cycleJson = """
            { "app": "Lumen", "version": 4,
              "academicPeriods": [{ "id": 1, "name": "P", "status": "ACTIVE" }],
              "subjects": [
                { "id": 1, "name": "A", "periodId": 1, "status": "IN_PROGRESS" },
                { "id": 2, "name": "B", "periodId": 1, "status": "IN_PROGRESS" }
              ],
              "curriculumRelations": [
                { "id": 1, "sourceSubjectId": 1, "targetSubjectId": 2, "relationType": "PREREQUISITE" },
                { "id": 2, "sourceSubjectId": 2, "targetSubjectId": 1, "relationType": "PREREQUISITE" }
              ],
              "decks": [], "flashcards": [] }
        """.trimIndent()
        assertTrue(BackupSerializer.parseAndValidate(cycleJson).isFailure)

        // Reject invalid v4: dangling periodId
        val danglingPeriod = """
            { "app": "Lumen", "version": 4,
              "academicPeriods": [{ "id": 1, "name": "P", "status": "ACTIVE" }],
              "subjects": [{ "id": 1, "name": "A", "periodId": 999, "status": "IN_PROGRESS" }],
              "decks": [], "flashcards": [] }
        """.trimIndent()
        assertTrue(BackupSerializer.parseAndValidate(danglingPeriod).isFailure)

        // Reject invalid v4: reversed duplicate corequisite
        val dupCoreq = """
            { "app": "Lumen", "version": 4,
              "academicPeriods": [],
              "subjects": [
                { "id": 1, "name": "A", "status": "IN_PROGRESS" },
                { "id": 2, "name": "B", "status": "IN_PROGRESS" }
              ],
              "curriculumRelations": [
                { "id": 1, "sourceSubjectId": 1, "targetSubjectId": 2, "relationType": "COREQUISITE" },
                { "id": 2, "sourceSubjectId": 2, "targetSubjectId": 1, "relationType": "COREQUISITE" }
              ],
              "decks": [], "flashcards": [] }
        """.trimIndent()
        assertTrue(BackupSerializer.parseAndValidate(dupCoreq).isFailure)

        // Legacy v3 backup imports cleanly and groups subjects into identifiable migration period with null dates
        val v3Json = """
            { "app": "Lumen", "version": 3,
              "subjects": [{ "id": 1, "name": "Filosofía", "createdAt": 100 }],
              "decks": [{ "id": 1, "name": "Grecia", "subjectId": 1, "createdAt": 100 }],
              "flashcards": [],
              "feynmanTopics": [],
              "reviewLogs": [],
              "feynmanExplanationLogs": [] }
        """.trimIndent()
        val v3Payload = BackupSerializer.parseAndValidate(v3Json).getOrThrow()
        assertFalse(v3Payload.hasAcademicSection)
        repository.applyBackupPayload(v3Payload)
        val migratedPeriods = dao.getAllAcademicPeriodsOnce()
        assertEquals(1, migratedPeriods.size)
        assertEquals(StudyDatabase.LEGACY_MIGRATION_PERIOD_NAME, migratedPeriods.single().name)
        assertNull(migratedPeriods.single().year)
        assertNull(migratedPeriods.single().startDate)
        assertNull(migratedPeriods.single().endDate)
        assertEquals(migratedPeriods.single().id, dao.getAllSubjectsOnce().single().periodId)
    }
}
