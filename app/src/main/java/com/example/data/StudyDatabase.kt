package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        AcademicPeriodEntity::class,
        SubjectEntity::class,
        CurriculumRelationEntity::class,
        StudyLinkEntity::class,
        DeckEntity::class,
        FlashcardEntity::class,
        FeynmanTopicEntity::class,
        ReviewLogEntity::class,
        FeynmanExplanationLogEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class StudyDatabase : RoomDatabase() {
    abstract fun studyDao(): StudyDao

    companion object {
        const val LEGACY_MIGRATION_PERIOD_NAME = "Período anterior a Lumen Fase 04"
        const val DEFAULT_STARTER_PERIOD_NAME = "Período actual"

        val DEFAULT_SUBJECTS = listOf(
            "Biología Básica",
            "Filosofía General",
            "Psicología General"
        )

        /**
         * Non-destructive migration from schema v1 to v2:
         * - Preserves all existing decks, flashcards, and Feynman topics.
         * - Adds nullable subjectId column (existing items remain null = "Sin materia").
         * - Creates subjects table and seeds the 3 default subjects.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subjects` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE `decks` ADD COLUMN `subjectId` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE `feynman_topics` ADD COLUMN `subjectId` INTEGER DEFAULT NULL")

                val now = System.currentTimeMillis()
                DEFAULT_SUBJECTS.forEachIndexed { idx, name ->
                    db.execSQL(
                        "INSERT INTO `subjects` (`name`, `createdAt`) VALUES (?, ?)",
                        arrayOf<Any>(name, now + idx)
                    )
                }
            }
        }

        /**
         * Non-destructive migration from schema v2 to v3:
         * - Preserves all existing subjects, decks, flashcards, and Feynman topics.
         * - Creates review_logs table (with FK SET_NULL to flashcards) and indices.
         * - Creates feynman_explanation_logs table (with FK CASCADE to feynman_topics) and indices.
         * - Does NOT fabricate historical records for pre-existing data.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `review_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `flashcardId` INTEGER,
                        `reviewedAt` INTEGER NOT NULL,
                        `knewIt` INTEGER NOT NULL,
                        `previousBox` INTEGER NOT NULL,
                        `newBox` INTEGER NOT NULL,
                        `subjectIdAtReview` INTEGER,
                        `deckIdAtReview` INTEGER,
                        `subjectNameAtReview` TEXT NOT NULL,
                        FOREIGN KEY(`flashcardId`) REFERENCES `flashcards`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_review_logs_flashcardId` ON `review_logs` (`flashcardId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_review_logs_reviewedAt` ON `review_logs` (`reviewedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_review_logs_subjectIdAtReview` ON `review_logs` (`subjectIdAtReview`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_review_logs_deckIdAtReview` ON `review_logs` (`deckIdAtReview`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `feynman_explanation_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `topicId` INTEGER NOT NULL,
                        `explanation` TEXT NOT NULL,
                        `keyPointsSnapshotJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`topicId`) REFERENCES `feynman_topics`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_feynman_explanation_logs_topicId` ON `feynman_explanation_logs` (`topicId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_feynman_explanation_logs_createdAt` ON `feynman_explanation_logs` (`createdAt`)")
            }
        }

        /**
         * Non-destructive migration from schema v3 to v4:
         * - Creates academic_periods table.
         * - If existing subjects exist, inserts ONE identifiable legacy migration period
         *   ("Período anterior a Lumen Fase 04") with NULL year/startDate/endDate (no fabricated dates)
         *   and status ACTIVE so upgraded users immediately see their existing subjects.
         * - Rebuilds subjects table with code, description, periodId (FK SET_NULL), and status,
         *   preserving every existing subject ID and all deck/topic/history references.
         * - Creates curriculum_relations and study_links tables with FK CASCADE and unique indices.
         * - Does NOT invent prerequisites, corequisites, study links, or academic dates.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `academic_periods` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `year` INTEGER,
                        `startDate` INTEGER,
                        `endDate` INTEGER,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                val subjectsCount = db.query("SELECT COUNT(*) FROM `subjects`").use { cursor ->
                    if (cursor.moveToFirst()) cursor.getLong(0) else 0L
                }

                val migrationPeriodId: Long? = if (subjectsCount > 0L) {
                    val now = System.currentTimeMillis()
                    db.execSQL(
                        """
                        INSERT INTO `academic_periods` (`name`, `year`, `startDate`, `endDate`, `status`, `createdAt`)
                        VALUES (?, NULL, NULL, NULL, ?, ?)
                        """.trimIndent(),
                        arrayOf<Any>(LEGACY_MIGRATION_PERIOD_NAME, AcademicPeriodStatus.ACTIVE.name, now)
                    )
                    db.query("SELECT last_insert_rowid()").use { cursor ->
                        if (cursor.moveToFirst()) cursor.getLong(0) else null
                    }
                } else {
                    null
                }

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subjects_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `code` TEXT,
                        `description` TEXT,
                        `periodId` INTEGER,
                        `status` TEXT NOT NULL,
                        FOREIGN KEY(`periodId`) REFERENCES `academic_periods`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )

                if (migrationPeriodId != null) {
                    db.execSQL(
                        """
                        INSERT INTO `subjects_new` (`id`, `name`, `createdAt`, `code`, `description`, `periodId`, `status`)
                        SELECT `id`, `name`, `createdAt`, NULL, NULL, ?, ? FROM `subjects`
                        """.trimIndent(),
                        arrayOf<Any>(migrationPeriodId, SubjectStatus.IN_PROGRESS.name)
                    )
                } else {
                    db.execSQL(
                        """
                        INSERT INTO `subjects_new` (`id`, `name`, `createdAt`, `code`, `description`, `periodId`, `status`)
                        SELECT `id`, `name`, `createdAt`, NULL, NULL, NULL, ? FROM `subjects`
                        """.trimIndent(),
                        arrayOf<Any>(SubjectStatus.IN_PROGRESS.name)
                    )
                }

                db.execSQL("DROP TABLE `subjects`")
                db.execSQL("ALTER TABLE `subjects_new` RENAME TO `subjects`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_subjects_periodId` ON `subjects` (`periodId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `curriculum_relations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sourceSubjectId` INTEGER NOT NULL,
                        `targetSubjectId` INTEGER NOT NULL,
                        `relationType` TEXT NOT NULL,
                        `note` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`sourceSubjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`targetSubjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_curriculum_relations_sourceSubjectId` ON `curriculum_relations` (`sourceSubjectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_curriculum_relations_targetSubjectId` ON `curriculum_relations` (`targetSubjectId`)")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_curriculum_relations_sourceSubjectId_targetSubjectId_relationType` " +
                        "ON `curriculum_relations` (`sourceSubjectId`, `targetSubjectId`, `relationType`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `study_links` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sourceSubjectId` INTEGER NOT NULL,
                        `targetSubjectId` INTEGER NOT NULL,
                        `label` TEXT,
                        `isActive` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`sourceSubjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`targetSubjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_links_sourceSubjectId` ON `study_links` (`sourceSubjectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_links_targetSubjectId` ON `study_links` (`targetSubjectId`)")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_study_links_sourceSubjectId_targetSubjectId` " +
                        "ON `study_links` (`sourceSubjectId`, `targetSubjectId`)"
                )
            }
        }

        @Volatile
        private var INSTANCE: StudyDatabase? = null

        fun getInstance(context: Context): StudyDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                lateinit var db: StudyDatabase
                db = Room.databaseBuilder(
                    appContext,
                    StudyDatabase::class.java,
                    "lumen_study.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(object : Callback() {
                        override fun onCreate(sqliteDb: SupportSQLiteDatabase) {
                            super.onCreate(sqliteDb)
                            CoroutineScope(Dispatchers.IO).launch {
                                seedStarterData(db.studyDao())
                            }
                        }
                    })
                    .build()
                INSTANCE = db
                db
            }
        }

        private suspend fun seedStarterData(dao: StudyDao) {
            val now = System.currentTimeMillis()
            val starterPeriodId = dao.insertAcademicPeriod(
                AcademicPeriodEntity(
                    name = DEFAULT_STARTER_PERIOD_NAME,
                    year = null,
                    startDate = null,
                    endDate = null,
                    status = AcademicPeriodStatus.ACTIVE.name,
                    createdAt = now - 6000L
                )
            )
            dao.insertSubjects(
                DEFAULT_SUBJECTS.mapIndexed { idx, name ->
                    SubjectEntity(
                        name = name,
                        createdAt = now - 5000L + idx,
                        periodId = starterPeriodId,
                        status = SubjectStatus.IN_PROGRESS.name
                    )
                }
            )

            val methodsDeckId = dao.insertDeck(
                DeckEntity(
                    name = "Métodos de estudio",
                    description = "Técnicas prácticas para memorizar mejor y entender a fondo",
                    colorIndex = 0,
                    createdAt = now - 3000L,
                    subjectId = null
                )
            )
            val englishDeckId = dao.insertDeck(
                DeckEntity(
                    name = "Inglés cotidiano",
                    description = "Expresiones útiles para conversaciones naturales",
                    colorIndex = 2,
                    createdAt = now - 2000L,
                    subjectId = null
                )
            )

            dao.insertFlashcards(
                listOf(
                    FlashcardEntity(
                        deckId = methodsDeckId,
                        front = "¿En qué consiste la técnica Feynman?",
                        back = "Explicar un concepto con palabras muy sencillas, detectar qué partes no dominas y reforzar justo esos vacíos.",
                        box = 1,
                        nextReviewAt = now - 60_000L,
                        createdAt = now - 5000L
                    ),
                    FlashcardEntity(
                        deckId = methodsDeckId,
                        front = "¿Por qué funciona la repetición espaciada?",
                        back = "Repasar justo antes de olvidar frena la curva del olvido y fortalece el recuerdo a largo plazo.",
                        box = 1,
                        nextReviewAt = now - 50_000L,
                        createdAt = now - 4000L
                    ),
                    FlashcardEntity(
                        deckId = methodsDeckId,
                        front = "¿Qué es el recuerdo activo (Active Recall)?",
                        back = "Intentar recuperar la respuesta de memoria antes de mirarla, en lugar de solo releer apuntes.",
                        box = 2,
                        nextReviewAt = now - 40_000L,
                        createdAt = now - 3000L
                    ),
                    FlashcardEntity(
                        deckId = englishDeckId,
                        front = "¿Qué significa «Wrap up» en una reunión?",
                        back = "Dar por terminado algo o hacer un cierre breve. Ej.: «Let's wrap up for today».",
                        box = 1,
                        nextReviewAt = now - 30_000L,
                        createdAt = now - 2000L
                    ),
                    FlashcardEntity(
                        deckId = englishDeckId,
                        front = "¿Cómo dices «Tiene sentido» de forma natural?",
                        back = "«That makes sense».",
                        box = 3,
                        nextReviewAt = now + SpacedRepetition.DAY_MILLIS * 4,
                        createdAt = now - 1000L
                    )
                )
            )

            dao.insertFeynmanTopics(
                listOf(
                    FeynmanTopicEntity(
                        title = "Repetición espaciada",
                        deckId = methodsDeckId,
                        keyPointsJson = encodeKeyPoints(
                            listOf(
                                "La memoria decae con el tiempo si no se repasa",
                                "Repasar justo antes de olvidar refuerza el recuerdo",
                                "Los aciertos alargan el intervalo entre repasos",
                                "Los fallos devuelven la tarjeta a revisión diaria"
                            )
                        ),
                        createdAt = now - 1000L,
                        subjectId = null
                    ),
                    FeynmanTopicEntity(
                        title = "Recuerdo activo",
                        deckId = methodsDeckId,
                        keyPointsJson = encodeKeyPoints(
                            listOf(
                                "Obliga al cerebro a buscar la información sin pistas",
                                "Es mucho más efectivo que releer o subrayar",
                                "Evidencia rápido qué partes aún no dominas"
                            )
                        ),
                        createdAt = now - 500L,
                        subjectId = null
                    )
                )
            )
        }
    }
}
