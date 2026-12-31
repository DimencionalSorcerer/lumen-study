package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

enum class DeckCardSortOrder(val label: String) {
    CREATED_DESC("Recientes"),
    CREATED_ASC("Antiguas"),
    ALPHA_ASC("A–Z")
}

data class AnswerReviewResult(
    val updatedCard: FlashcardEntity,
    val reviewLogId: Long
)

data class PeriodDeleteStats(
    val subjectsCount: Int,
    val decksCount: Int,
    val cardsCount: Int,
    val topicsCount: Int
)

class StudyRepository(
    private val database: StudyDatabase,
    private val dao: StudyDao = database.studyDao()
) {
    val academicPeriods: Flow<List<AcademicPeriodEntity>> = dao.observeAcademicPeriods()
    val subjects: Flow<List<SubjectEntity>> = dao.observeSubjects()
    val curriculumRelations: Flow<List<CurriculumRelationEntity>> = dao.observeCurriculumRelations()
    val studyLinks: Flow<List<StudyLinkEntity>> = dao.observeStudyLinks()
    val decks: Flow<List<DeckEntity>> = dao.observeDecks()
    val flashcards: Flow<List<FlashcardEntity>> = dao.observeFlashcards()
    val feynmanTopics: Flow<List<FeynmanTopicEntity>> = dao.observeFeynmanTopics()
    val reviewLogs: Flow<List<ReviewLogEntity>> = dao.observeReviewLogs()
    val feynmanExplanationLogs: Flow<List<FeynmanExplanationLogEntity>> = dao.observeAllFeynmanExplanationLogs()

    fun observeExplanationLogsForTopic(topicId: Long): Flow<List<FeynmanExplanationLogEntity>> =
        dao.observeFeynmanExplanationLogsForTopic(topicId)

    // --- Academic Periods ---
    suspend fun getAllAcademicPeriodsOnce(): List<AcademicPeriodEntity> = dao.getAllAcademicPeriodsOnce()

    suspend fun getActivePeriodOnce(): AcademicPeriodEntity? =
        dao.getActiveAcademicPeriodsOnce().firstOrNull()

    suspend fun createAcademicPeriod(
        name: String,
        year: Int?,
        startDate: Long?,
        endDate: Long?,
        status: AcademicPeriodStatus,
        replaceActiveStatus: AcademicPeriodStatus = AcademicPeriodStatus.FINISHED
    ): Result<Long> = runCatching {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Escribe un nombre para el período académico." }
        if (startDate != null && endDate != null) {
            require(startDate <= endDate) { "La fecha de inicio no puede ser posterior a la fecha de fin." }
        }
        database.withTransaction {
            if (status == AcademicPeriodStatus.ACTIVE) {
                val activeList = dao.getActiveAcademicPeriodsOnce()
                activeList.forEach { current ->
                    dao.updateAcademicPeriodStatus(current.id, replaceActiveStatus.name)
                }
            }
            dao.insertAcademicPeriod(
                AcademicPeriodEntity(
                    name = cleanName,
                    year = year,
                    startDate = startDate,
                    endDate = endDate,
                    status = status.name
                )
            )
        }
    }

    suspend fun updateAcademicPeriod(
        period: AcademicPeriodEntity,
        name: String,
        year: Int?,
        startDate: Long?,
        endDate: Long?
    ): Result<Unit> = runCatching {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "El nombre del período no puede estar vacío." }
        if (startDate != null && endDate != null) {
            require(startDate <= endDate) { "La fecha de inicio no puede ser posterior a la fecha de fin." }
        }
        dao.updateAcademicPeriod(
            period.copy(
                name = cleanName,
                year = year,
                startDate = startDate,
                endDate = endDate
            )
        )
    }

    /**
     * Atomically promotes periodId to ACTIVE. Any previously ACTIVE period is transitioned
     * to previousActiveTargetStatus (FINISHED by default) so at most one period is ACTIVE.
     */
    suspend fun activatePeriod(
        periodId: Long,
        previousActiveTargetStatus: AcademicPeriodStatus = AcademicPeriodStatus.FINISHED
    ): Result<Unit> = runCatching {
        require(previousActiveTargetStatus != AcademicPeriodStatus.ACTIVE) {
            "El período anterior debe pasar a un estado no activo."
        }
        database.withTransaction {
            val target = dao.getAcademicPeriodByIdOnce(periodId)
                ?: throw IllegalArgumentException("No se encontró el período académico.")
            val activeList = dao.getActiveAcademicPeriodsOnce()
            activeList.filter { it.id != target.id }.forEach { current ->
                dao.updateAcademicPeriodStatus(current.id, previousActiveTargetStatus.name)
            }
            dao.updateAcademicPeriodStatus(target.id, AcademicPeriodStatus.ACTIVE.name)
        }
    }

    suspend fun setPeriodStatus(periodId: Long, status: AcademicPeriodStatus): Result<Unit> = runCatching {
        if (status == AcademicPeriodStatus.ACTIVE) {
            activatePeriod(periodId).getOrThrow()
        } else {
            database.withTransaction {
                dao.getAcademicPeriodByIdOnce(periodId)
                    ?: throw IllegalArgumentException("No se encontró el período académico.")
                dao.updateAcademicPeriodStatus(periodId, status.name)
            }
        }
    }

    suspend fun getPeriodDeleteStatsOnce(periodId: Long): PeriodDeleteStats {
        val periodSubjects = dao.getSubjectsInPeriodOnce(periodId)
        val subjectIds = periodSubjects.map { it.id }.toSet()
        if (subjectIds.isEmpty()) return PeriodDeleteStats(0, 0, 0, 0)
        val decksInPeriod = dao.getAllDecksOnce().filter { it.subjectId in subjectIds }
        val deckIds = decksInPeriod.map { it.id }.toSet()
        val cardsCount = dao.getAllFlashcardsOnce().count { it.deckId in deckIds }
        val topicsCount = dao.getAllFeynmanTopicsOnce().count { it.subjectId in subjectIds }
        return PeriodDeleteStats(
            subjectsCount = periodSubjects.size,
            decksCount = decksInPeriod.size,
            cardsCount = cardsCount,
            topicsCount = topicsCount
        )
    }

    /**
     * Deletes a period while preserving all its subjects (periodId -> NULL), decks,
     * cards, topics, relations, and historical review logs.
     */
    suspend fun deletePeriodKeepingSubjects(periodId: Long) {
        database.withTransaction {
            dao.clearPeriodFromSubjects(periodId)
            dao.deleteAcademicPeriodById(periodId)
        }
    }

    /**
     * Deletes a period AND its subjects (clearing decks/topics to "Sin materia" and
     * cascading curricular relations/study links). Review log snapshots remain intact.
     */
    suspend fun deletePeriodWithSubjects(periodId: Long): List<Long> {
        return database.withTransaction {
            val periodSubjects = dao.getSubjectsInPeriodOnce(periodId)
            val deletedSubjectIds = periodSubjects.map { it.id }
            periodSubjects.forEach { s ->
                dao.clearSubjectFromDecks(s.id)
                dao.clearSubjectFromTopics(s.id)
            }
            dao.deleteSubjectsInPeriod(periodId)
            dao.deleteAcademicPeriodById(periodId)
            deletedSubjectIds
        }
    }

    // --- Subjects ---
    suspend fun createSubject(
        name: String,
        code: String? = null,
        description: String? = null,
        periodId: Long? = null,
        status: SubjectStatus = SubjectStatus.IN_PROGRESS
    ): Long {
        val resolvedPeriodId = periodId ?: getActivePeriodOnce()?.id
        return dao.insertSubject(
            SubjectEntity(
                name = name.trim(),
                code = code?.trim()?.takeIf { it.isNotEmpty() },
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                periodId = resolvedPeriodId,
                status = status.name
            )
        )
    }

    suspend fun createSubjectInSpecificPeriod(
        name: String,
        code: String? = null,
        description: String? = null,
        periodId: Long?,
        status: SubjectStatus = SubjectStatus.IN_PROGRESS
    ): Long {
        return dao.insertSubject(
            SubjectEntity(
                name = name.trim(),
                code = code?.trim()?.takeIf { it.isNotEmpty() },
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                periodId = periodId,
                status = status.name
            )
        )
    }

    suspend fun renameSubject(subject: SubjectEntity, newName: String) {
        dao.updateSubject(subject.copy(name = newName.trim()))
    }

    suspend fun updateSubject(
        subject: SubjectEntity,
        name: String,
        code: String?,
        description: String?,
        periodId: Long?,
        status: SubjectStatus
    ) {
        dao.updateSubject(
            subject.copy(
                name = name.trim(),
                code = code?.trim()?.takeIf { it.isNotEmpty() },
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                periodId = periodId,
                status = status.name
            )
        )
    }

    suspend fun deleteSubject(subjectId: Long) {
        database.withTransaction {
            dao.clearSubjectFromDecks(subjectId)
            dao.clearSubjectFromTopics(subjectId)
            dao.deleteSubjectById(subjectId)
        }
    }

    suspend fun assignDeckSubject(deckId: Long, subjectId: Long?) {
        dao.updateDeckSubject(deckId, subjectId)
    }

    suspend fun assignTopicSubject(topicId: Long, subjectId: Long?) {
        dao.updateTopicSubject(topicId, subjectId)
    }

    // --- Curricular Relations (Prerequisites & Corequisites) ---
    suspend fun addPrerequisite(
        sourceSubjectId: Long,
        targetSubjectId: Long,
        note: String? = null
    ): Result<Long> = runCatching {
        require(sourceSubjectId != targetSubjectId) {
            "Una materia no puede ser prerrequisito de sí misma."
        }
        database.withTransaction {
            dao.getSubjectByIdOnce(sourceSubjectId)
                ?: throw IllegalArgumentException("La materia origen no existe.")
            dao.getSubjectByIdOnce(targetSubjectId)
                ?: throw IllegalArgumentException("La materia destino no existe.")

            val existing = dao.getCurriculumRelationsByTypeOnce(CurriculumRelationType.PREREQUISITE.name)
            val duplicate = existing.any {
                it.sourceSubjectId == sourceSubjectId && it.targetSubjectId == targetSubjectId
            }
            require(!duplicate) { "Ese prerrequisito ya está registrado." }

            val edges = existing.map { it.sourceSubjectId to it.targetSubjectId }
            require(
                !CurriculumGraphValidator.wouldCreatePrerequisiteCycle(edges, sourceSubjectId, targetSubjectId)
            ) {
                "No se puede añadir: crearía un ciclo entre prerrequisitos."
            }

            dao.insertCurriculumRelation(
                CurriculumRelationEntity(
                    sourceSubjectId = sourceSubjectId,
                    targetSubjectId = targetSubjectId,
                    relationType = CurriculumRelationType.PREREQUISITE.name,
                    note = note?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    suspend fun addCorequisite(
        subjectAId: Long,
        subjectBId: Long,
        note: String? = null
    ): Result<Long> = runCatching {
        require(subjectAId != subjectBId) {
            "Una materia no puede ser correquisito de sí misma."
        }
        val (first, second) = CurriculumGraphValidator.canonicalPair(subjectAId, subjectBId)
        database.withTransaction {
            dao.getSubjectByIdOnce(first)
                ?: throw IllegalArgumentException("Una de las materias seleccionadas no existe.")
            dao.getSubjectByIdOnce(second)
                ?: throw IllegalArgumentException("Una de las materias seleccionadas no existe.")

            val existing = dao.getCurriculumRelationsByTypeOnce(CurriculumRelationType.COREQUISITE.name)
            val duplicate = existing.any {
                val (ef, es) = CurriculumGraphValidator.canonicalPair(it.sourceSubjectId, it.targetSubjectId)
                ef == first && es == second
            }
            require(!duplicate) { "Ese correquisito ya está registrado." }

            dao.insertCurriculumRelation(
                CurriculumRelationEntity(
                    sourceSubjectId = first,
                    targetSubjectId = second,
                    relationType = CurriculumRelationType.COREQUISITE.name,
                    note = note?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    suspend fun deleteCurriculumRelation(relationId: Long) {
        dao.deleteCurriculumRelationById(relationId)
    }

    // --- Personal Study Links ---
    suspend fun addStudyLink(
        subjectAId: Long,
        subjectBId: Long,
        label: String? = null
    ): Result<Long> = runCatching {
        require(subjectAId != subjectBId) {
            "No puedes enlazar una materia consigo misma."
        }
        val (first, second) = CurriculumGraphValidator.canonicalPair(subjectAId, subjectBId)
        database.withTransaction {
            dao.getSubjectByIdOnce(first)
                ?: throw IllegalArgumentException("Una de las materias seleccionadas no existe.")
            dao.getSubjectByIdOnce(second)
                ?: throw IllegalArgumentException("Una de las materias seleccionadas no existe.")

            val existing = dao.getAllStudyLinksOnce()
            val duplicate = existing.any {
                val (ef, es) = CurriculumGraphValidator.canonicalPair(it.sourceSubjectId, it.targetSubjectId)
                ef == first && es == second
            }
            require(!duplicate) { "Ya existe un enlace personal entre esas materias." }

            dao.insertStudyLink(
                StudyLinkEntity(
                    sourceSubjectId = first,
                    targetSubjectId = second,
                    label = label?.trim()?.takeIf { it.isNotEmpty() },
                    isActive = true
                )
            )
        }
    }

    suspend fun setStudyLinkActive(linkId: Long, isActive: Boolean) {
        dao.updateStudyLinkActive(linkId, isActive)
    }

    suspend fun updateStudyLinkLabel(linkId: Long, label: String?) {
        dao.updateStudyLinkLabel(linkId, label?.trim()?.takeIf { it.isNotEmpty() })
    }

    suspend fun deleteStudyLink(linkId: Long) {
        dao.deleteStudyLinkById(linkId)
    }

    // --- Decks ---
    fun observeDeckById(deckId: Long): Flow<DeckEntity?> = dao.observeDeckById(deckId)

    fun observeCardsInDeck(
        deckId: Long,
        query: String,
        sortOrder: DeckCardSortOrder
    ): Flow<List<FlashcardEntity>> {
        val clean = query.trim()
        return if (clean.isEmpty()) {
            when (sortOrder) {
                DeckCardSortOrder.CREATED_DESC -> dao.observeCardsInDeckCreatedDesc(deckId)
                DeckCardSortOrder.CREATED_ASC -> dao.observeCardsInDeckCreatedAsc(deckId)
                DeckCardSortOrder.ALPHA_ASC -> dao.observeCardsInDeckFrontAsc(deckId)
            }
        } else {
            val pattern = toLikePattern(clean)
            when (sortOrder) {
                DeckCardSortOrder.CREATED_DESC -> dao.searchCardsInDeckCreatedDesc(deckId, pattern)
                DeckCardSortOrder.CREATED_ASC -> dao.searchCardsInDeckCreatedAsc(deckId, pattern)
                DeckCardSortOrder.ALPHA_ASC -> dao.searchCardsInDeckFrontAsc(deckId, pattern)
            }
        }
    }

    suspend fun countCardsInDeckOnce(deckId: Long): Int = dao.countCardsInDeckOnce(deckId)

    suspend fun countTopicsInDeckOnce(deckId: Long): Int = dao.countTopicsInDeckOnce(deckId)

    suspend fun createDeck(name: String, description: String, colorIndex: Int, subjectId: Long?): Long {
        return dao.insertDeck(
            DeckEntity(
                name = name.trim(),
                description = description.trim(),
                colorIndex = colorIndex.coerceIn(0, 4),
                subjectId = subjectId
            )
        )
    }

    suspend fun updateDeckDetails(
        deckId: Long,
        name: String,
        description: String,
        colorIndex: Int,
        subjectId: Long?
    ) {
        dao.updateDeckDetails(
            deckId = deckId,
            name = name.trim(),
            description = description.trim(),
            colorIndex = colorIndex.coerceIn(0, 4),
            subjectId = subjectId
        )
    }

    /**
     * Deletes a deck only if it has no flashcards.
     * Clears any Feynman topic reference to avoid dangling deck IDs.
     * Returns false without modifying anything if the deck still contains cards.
     */
    suspend fun deleteDeckIfEmpty(deckId: Long): Boolean {
        return database.withTransaction {
            if (dao.countCardsInDeckOnce(deckId) > 0) {
                false
            } else {
                dao.clearDeckFromTopics(deckId)
                dao.deleteDeckById(deckId)
                true
            }
        }
    }

    /**
     * Atomically moves all flashcards (preserving spaced-repetition progress) and linked
     * Feynman topics from sourceDeckId to targetDeckId, then deletes sourceDeckId.
     */
    suspend fun reassignCardsAndDeleteDeck(sourceDeckId: Long, targetDeckId: Long) {
        require(sourceDeckId != targetDeckId) { "El mazo destino debe ser distinto al mazo a eliminar." }
        database.withTransaction {
            dao.moveFlashcardsToDeck(sourceDeckId, targetDeckId)
            dao.moveTopicsToDeck(sourceDeckId, targetDeckId)
            dao.deleteDeckById(sourceDeckId)
        }
    }

    /**
     * Explicitly deletes a deck AND its flashcards (via FK CASCADE), clearing deckId on linked
     * Feynman topics so topics themselves are preserved as "Sin mazo".
     */
    suspend fun deleteDeckWithCards(deckId: Long) {
        database.withTransaction {
            dao.clearDeckFromTopics(deckId)
            dao.deleteDeckById(deckId)
        }
    }

    // Legacy alias kept to avoid breaking existing callers; clears topic deck refs safely.
    suspend fun deleteDeck(deckId: Long) = deleteDeckWithCards(deckId)

    // --- Flashcards ---
    suspend fun createFlashcard(deckId: Long, front: String, back: String): Long {
        return dao.insertFlashcard(
            FlashcardEntity(
                deckId = deckId,
                front = front.trim(),
                back = back.trim(),
                box = 1,
                nextReviewAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Edits question, answer, and/or deck without ever modifying spaced-repetition fields
     * (box, nextReviewAt, lastReviewedAt, createdAt).
     */
    suspend fun updateFlashcardContent(cardId: Long, deckId: Long, front: String, back: String) {
        dao.updateFlashcardContent(
            cardId = cardId,
            deckId = deckId,
            front = front.trim(),
            back = back.trim()
        )
    }

    suspend fun getFlashcardByIdOnce(cardId: Long): FlashcardEntity? = dao.getFlashcardByIdOnce(cardId)

    suspend fun insertBatchFlashcards(deckId: Long, pairs: List<Pair<String, String>>): Int {
        if (pairs.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val entities = pairs.mapIndexed { idx, (front, back) ->
            FlashcardEntity(
                deckId = deckId,
                front = front.trim(),
                back = back.trim(),
                box = 1,
                nextReviewAt = now,
                createdAt = now + idx
            )
        }
        dao.insertFlashcards(entities)
        return entities.size
    }

    suspend fun deleteFlashcard(cardId: Long) = dao.deleteFlashcardById(cardId)

    /**
     * Atomically updates spaced-repetition state AND records an immutable ReviewLogEntity
     * capturing the subject and deck association at the moment of review.
     */
    suspend fun answerFlashcardWithLog(
        card: FlashcardEntity,
        knewIt: Boolean,
        now: Long = System.currentTimeMillis()
    ): AnswerReviewResult {
        return database.withTransaction {
            val previousBox = card.box.coerceIn(1, 3)
            val (newBox, nextAt) = SpacedRepetition.nextReviewAfterAnswer(previousBox, knewIt, now)
            val deck = dao.getDeckByIdOnce(card.deckId)
            val subjectIdAtReview = deck?.subjectId
            val subjectNameAtReview = subjectIdAtReview?.let { dao.getSubjectByIdOnce(it)?.name }
                ?: SubjectFilter.NO_SUBJECT_LABEL

            val updated = card.copy(
                box = newBox,
                nextReviewAt = nextAt,
                lastReviewedAt = now
            )
            dao.updateFlashcard(updated)
            val logId = dao.insertReviewLog(
                ReviewLogEntity(
                    flashcardId = card.id,
                    reviewedAt = now,
                    knewIt = knewIt,
                    previousBox = previousBox,
                    newBox = newBox,
                    subjectIdAtReview = subjectIdAtReview,
                    deckIdAtReview = card.deckId,
                    subjectNameAtReview = subjectNameAtReview
                )
            )
            AnswerReviewResult(updatedCard = updated, reviewLogId = logId)
        }
    }

    suspend fun answerFlashcard(
        card: FlashcardEntity,
        knewIt: Boolean,
        now: Long = System.currentTimeMillis()
    ): FlashcardEntity = answerFlashcardWithLog(card, knewIt, now).updatedCard

    /**
     * Atomically restores the flashcard to its prior state AND deletes the corresponding
     * review log row so undone answers are never counted in history, accuracy, or streaks.
     */
    suspend fun restoreFlashcard(card: FlashcardEntity, reviewLogIdToDelete: Long? = null) {
        database.withTransaction {
            dao.updateFlashcard(card)
            if (reviewLogIdToDelete != null) {
                dao.deleteReviewLogById(reviewLogIdToDelete)
            }
        }
    }

    // --- Feynman ---
    suspend fun createFeynmanTopic(
        title: String,
        deckId: Long?,
        subjectId: Long?,
        keyPoints: List<String>
    ): Long {
        return dao.insertFeynmanTopic(
            FeynmanTopicEntity(
                title = title.trim(),
                deckId = deckId,
                subjectId = subjectId,
                keyPointsJson = encodeKeyPoints(keyPoints)
            )
        )
    }

    /**
     * Updates topic metadata and key points while preserving lastExplanation,
     * lastReviewedAt, and createdAt.
     */
    suspend fun updateFeynmanTopicDetails(
        topicId: Long,
        title: String,
        deckId: Long?,
        subjectId: Long?,
        keyPoints: List<String>
    ) {
        dao.updateFeynmanTopicDetails(
            topicId = topicId,
            title = title.trim(),
            deckId = deckId,
            subjectId = subjectId,
            keyPointsJson = encodeKeyPoints(keyPoints)
        )
    }

    suspend fun getFeynmanTopicByIdOnce(topicId: Long): FeynmanTopicEntity? = dao.getFeynmanTopicByIdOnce(topicId)

    /**
     * Saves a Feynman explanation and appends it to feynman_explanation_logs while preserving
     * all previous historical versions. Skips inserting a duplicate log when the user re-opens
     * Compare without modifying their latest explanation text or key points.
     */
    suspend fun updateFeynmanExplanation(
        topic: FeynmanTopicEntity,
        explanation: String,
        now: Long = System.currentTimeMillis()
    ) {
        val clean = explanation.trim()
        database.withTransaction {
            val freshTopic = dao.getFeynmanTopicByIdOnce(topic.id) ?: topic
            dao.updateFeynmanTopic(
                freshTopic.copy(
                    lastExplanation = clean,
                    lastReviewedAt = now
                )
            )
            if (clean.isNotEmpty()) {
                val latest = dao.getLatestFeynmanExplanationLogOnce(freshTopic.id)
                val isDuplicate = latest != null &&
                    latest.explanation == clean &&
                    latest.keyPointsSnapshotJson == freshTopic.keyPointsJson
                if (!isDuplicate) {
                    dao.insertFeynmanExplanationLog(
                        FeynmanExplanationLogEntity(
                            topicId = freshTopic.id,
                            explanation = clean,
                            keyPointsSnapshotJson = freshTopic.keyPointsJson,
                            createdAt = now
                        )
                    )
                }
            }
        }
    }

    suspend fun deleteFeynmanTopic(topicId: Long) = dao.deleteFeynmanTopicById(topicId)

    suspend fun convertMissingPointsToFlashcards(
        topic: FeynmanTopicEntity,
        missingPoints: List<String>,
        targetDeckId: Long?
    ): Int {
        val cleanPoints = missingPoints.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanPoints.isEmpty()) return 0

        val deckId = targetDeckId ?: topic.deckId ?: run {
            val existing = dao.getAllDecksOnce().firstOrNull()
            existing?.id ?: dao.insertDeck(
                DeckEntity(
                    name = "Desde Feynman",
                    description = "Flashcards creadas a partir de tus puntos clave",
                    colorIndex = 0,
                    subjectId = topic.subjectId
                )
            )
        }

        val now = System.currentTimeMillis()
        val cards = cleanPoints.mapIndexed { idx, point ->
            FlashcardEntity(
                deckId = deckId,
                front = "${topic.title}: ¿Qué punto clave debes recordar (#${idx + 1})?",
                back = point,
                box = 1,
                nextReviewAt = now,
                createdAt = now + idx
            )
        }
        dao.insertFlashcards(cards)
        return cards.size
    }

    // --- Global Offline Search (Room SQL) ---
    fun searchFlashcards(query: String, limit: Int = 60): Flow<List<FlashcardEntity>> {
        val clean = query.trim()
        return if (clean.isEmpty()) flowOf(emptyList()) else dao.searchFlashcards(toLikePattern(clean), limit)
    }

    fun searchDecks(query: String, limit: Int = 40): Flow<List<DeckEntity>> {
        val clean = query.trim()
        return if (clean.isEmpty()) flowOf(emptyList()) else dao.searchDecks(toLikePattern(clean), limit)
    }

    fun searchFeynmanTopics(query: String, limit: Int = 40): Flow<List<FeynmanTopicEntity>> {
        val clean = query.trim()
        return if (clean.isEmpty()) flowOf(emptyList()) else dao.searchFeynmanTopics(toLikePattern(clean), limit)
    }

    // --- Backup ---
    suspend fun exportBackupJson(): String {
        val periods = dao.getAllAcademicPeriodsOnce()
        val subjects = dao.getAllSubjectsOnce()
        val relations = dao.getAllCurriculumRelationsOnce()
        val links = dao.getAllStudyLinksOnce()
        val decks = dao.getAllDecksOnce()
        val cards = dao.getAllFlashcardsOnce()
        val topics = dao.getAllFeynmanTopicsOnce()
        val reviewLogs = dao.getAllReviewLogsOnce()
        val explanationLogs = dao.getAllFeynmanExplanationLogsOnce()
        return BackupSerializer.exportToJson(
            subjects = subjects,
            decks = decks,
            flashcards = cards,
            topics = topics,
            reviewLogs = reviewLogs,
            explanationLogs = explanationLogs,
            academicPeriods = periods,
            curriculumRelations = relations,
            studyLinks = links
        )
    }

    suspend fun applyBackupPayload(payload: BackupPayload): BackupSummary {
        var resultingPeriodsCount = 0
        database.withTransaction {
            dao.clearReviewLogs()
            dao.clearFeynmanExplanationLogs()
            dao.clearFlashcards()
            dao.clearFeynmanTopics()
            dao.clearDecks()

            if (payload.hasAcademicSection) {
                dao.clearStudyLinks()
                dao.clearCurriculumRelations()
                dao.clearSubjects()
                dao.clearAcademicPeriods()
                if (payload.academicPeriods.isNotEmpty()) {
                    dao.insertAcademicPeriods(payload.academicPeriods)
                }
                if (payload.subjects.isNotEmpty()) {
                    dao.insertSubjects(payload.subjects)
                }
                if (payload.curriculumRelations.isNotEmpty()) {
                    dao.insertCurriculumRelations(payload.curriculumRelations)
                }
                if (payload.studyLinks.isNotEmpty()) {
                    dao.insertStudyLinks(payload.studyLinks)
                }
                resultingPeriodsCount = payload.academicPeriods.size
            } else if (payload.hasSubjectsSection) {
                // Legacy v2/v3 import: group subjects into an identifiable migration period without fake dates
                dao.clearStudyLinks()
                dao.clearCurriculumRelations()
                dao.clearSubjects()
                dao.clearAcademicPeriods()
                val migrationPeriodId: Long? = if (payload.subjects.isNotEmpty()) {
                    resultingPeriodsCount = 1
                    dao.insertAcademicPeriod(
                        AcademicPeriodEntity(
                            name = StudyDatabase.LEGACY_MIGRATION_PERIOD_NAME,
                            year = null,
                            startDate = null,
                            endDate = null,
                            status = AcademicPeriodStatus.ACTIVE.name
                        )
                    )
                } else {
                    null
                }
                if (payload.subjects.isNotEmpty()) {
                    dao.insertSubjects(
                        payload.subjects.map { s -> s.copy(periodId = migrationPeriodId) }
                    )
                }
            } else {
                // Legacy v1 import: keep existing periods, subjects, relations, and study links untouched
                resultingPeriodsCount = dao.getAllAcademicPeriodsOnce().size
            }

            if (payload.decks.isNotEmpty()) dao.insertDecks(payload.decks)
            if (payload.flashcards.isNotEmpty()) dao.insertFlashcards(payload.flashcards)
            if (payload.feynmanTopics.isNotEmpty()) dao.insertFeynmanTopics(payload.feynmanTopics)
            if (payload.reviewLogs.isNotEmpty()) dao.insertReviewLogs(payload.reviewLogs)
            if (payload.feynmanExplanationLogs.isNotEmpty()) {
                dao.insertFeynmanExplanationLogs(payload.feynmanExplanationLogs)
            }
        }
        return BackupSummary(
            version = payload.version,
            subjectsCount = if (payload.hasSubjectsSection) payload.subjects.size else dao.getAllSubjectsOnce().size,
            decksCount = payload.decks.size,
            flashcardsCount = payload.flashcards.size,
            topicsCount = payload.feynmanTopics.size,
            hasSubjectsSection = payload.hasSubjectsSection,
            reviewLogsCount = payload.reviewLogs.size,
            explanationLogsCount = payload.feynmanExplanationLogs.size,
            hasHistorySection = payload.hasHistorySection,
            academicPeriodsCount = resultingPeriodsCount,
            curriculumRelationsCount = payload.curriculumRelations.size,
            studyLinksCount = payload.studyLinks.size,
            hasAcademicSection = payload.hasAcademicSection
        )
    }

    suspend fun importBackupJson(jsonString: String): Result<BackupSummary> {
        val parsed = BackupSerializer.parseAndValidate(jsonString)
        return parsed.mapCatching { payload ->
            applyBackupPayload(payload)
        }
    }

    companion object {
        /** Escapes SQL LIKE wildcards so literal characters (%, _, \) match accurately. */
        internal fun toLikePattern(raw: String): String {
            val escaped = raw
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
            return "%$escaped%"
        }
    }
}
