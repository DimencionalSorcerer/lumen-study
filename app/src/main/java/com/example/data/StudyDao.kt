package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDao {
    // Academic Periods
    @Query("SELECT * FROM academic_periods ORDER BY CASE status WHEN 'ACTIVE' THEN 0 WHEN 'PLANNED' THEN 1 WHEN 'FINISHED' THEN 2 ELSE 3 END, createdAt DESC, id DESC")
    fun observeAcademicPeriods(): Flow<List<AcademicPeriodEntity>>

    @Query("SELECT * FROM academic_periods ORDER BY createdAt ASC, id ASC")
    suspend fun getAllAcademicPeriodsOnce(): List<AcademicPeriodEntity>

    @Query("SELECT * FROM academic_periods WHERE id = :periodId LIMIT 1")
    suspend fun getAcademicPeriodByIdOnce(periodId: Long): AcademicPeriodEntity?

    @Query("SELECT * FROM academic_periods WHERE status = 'ACTIVE'")
    suspend fun getActiveAcademicPeriodsOnce(): List<AcademicPeriodEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAcademicPeriod(period: AcademicPeriodEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAcademicPeriods(periods: List<AcademicPeriodEntity>)

    @Update
    suspend fun updateAcademicPeriod(period: AcademicPeriodEntity)

    @Query("UPDATE academic_periods SET status = :status WHERE id = :periodId")
    suspend fun updateAcademicPeriodStatus(periodId: Long, status: String)

    @Query("DELETE FROM academic_periods WHERE id = :periodId")
    suspend fun deleteAcademicPeriodById(periodId: Long)

    @Query("DELETE FROM academic_periods")
    suspend fun clearAcademicPeriods()

    // Subjects
    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun observeSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE ASC, id ASC")
    suspend fun getAllSubjectsOnce(): List<SubjectEntity>

    @Query("SELECT * FROM subjects WHERE periodId = :periodId")
    suspend fun getSubjectsInPeriodOnce(periodId: Long): List<SubjectEntity>

    @Query("SELECT COUNT(*) FROM subjects WHERE periodId = :periodId")
    suspend fun countSubjectsInPeriodOnce(periodId: Long): Int

    @Query("UPDATE subjects SET periodId = NULL WHERE periodId = :periodId")
    suspend fun clearPeriodFromSubjects(periodId: Long)

    @Query("DELETE FROM subjects WHERE periodId = :periodId")
    suspend fun deleteSubjectsInPeriod(periodId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>)

    @Update
    suspend fun updateSubject(subject: SubjectEntity)

    @Query("DELETE FROM subjects WHERE id = :subjectId")
    suspend fun deleteSubjectById(subjectId: Long)

    @Query("DELETE FROM subjects")
    suspend fun clearSubjects()

    @Query("UPDATE decks SET subjectId = NULL WHERE subjectId = :subjectId")
    suspend fun clearSubjectFromDecks(subjectId: Long)

    @Query("UPDATE feynman_topics SET subjectId = NULL WHERE subjectId = :subjectId")
    suspend fun clearSubjectFromTopics(subjectId: Long)

    @Query("UPDATE decks SET subjectId = :subjectId WHERE id = :deckId")
    suspend fun updateDeckSubject(deckId: Long, subjectId: Long?)

    @Query("UPDATE feynman_topics SET subjectId = :subjectId WHERE id = :topicId")
    suspend fun updateTopicSubject(topicId: Long, subjectId: Long?)

    // Curriculum Relations (Prerequisites & Corequisites)
    @Query("SELECT * FROM curriculum_relations ORDER BY createdAt ASC, id ASC")
    fun observeCurriculumRelations(): Flow<List<CurriculumRelationEntity>>

    @Query("SELECT * FROM curriculum_relations ORDER BY createdAt ASC, id ASC")
    suspend fun getAllCurriculumRelationsOnce(): List<CurriculumRelationEntity>

    @Query("SELECT * FROM curriculum_relations WHERE relationType = :relationType")
    suspend fun getCurriculumRelationsByTypeOnce(relationType: String): List<CurriculumRelationEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCurriculumRelation(relation: CurriculumRelationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCurriculumRelations(relations: List<CurriculumRelationEntity>)

    @Query("DELETE FROM curriculum_relations WHERE id = :relationId")
    suspend fun deleteCurriculumRelationById(relationId: Long)

    @Query("DELETE FROM curriculum_relations")
    suspend fun clearCurriculumRelations()

    // Personal Study Links
    @Query("SELECT * FROM study_links ORDER BY createdAt ASC, id ASC")
    fun observeStudyLinks(): Flow<List<StudyLinkEntity>>

    @Query("SELECT * FROM study_links ORDER BY createdAt ASC, id ASC")
    suspend fun getAllStudyLinksOnce(): List<StudyLinkEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStudyLink(link: StudyLinkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyLinks(links: List<StudyLinkEntity>)

    @Query("UPDATE study_links SET isActive = :isActive WHERE id = :linkId")
    suspend fun updateStudyLinkActive(linkId: Long, isActive: Boolean)

    @Query("UPDATE study_links SET label = :label WHERE id = :linkId")
    suspend fun updateStudyLinkLabel(linkId: Long, label: String?)

    @Query("DELETE FROM study_links WHERE id = :linkId")
    suspend fun deleteStudyLinkById(linkId: Long)

    @Query("DELETE FROM study_links")
    suspend fun clearStudyLinks()

    // Decks
    @Query("SELECT * FROM decks ORDER BY createdAt ASC")
    fun observeDecks(): Flow<List<DeckEntity>>

    @Query("SELECT * FROM decks WHERE id = :deckId LIMIT 1")
    fun observeDeckById(deckId: Long): Flow<DeckEntity?>

    @Query("SELECT * FROM decks ORDER BY createdAt ASC")
    suspend fun getAllDecksOnce(): List<DeckEntity>

    @Query("SELECT * FROM decks WHERE name LIKE :pattern ESCAPE '\\' OR description LIKE :pattern ESCAPE '\\' ORDER BY name COLLATE NOCASE ASC LIMIT :limit")
    fun searchDecks(pattern: String, limit: Int = 40): Flow<List<DeckEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeck(deck: DeckEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDecks(decks: List<DeckEntity>)

    @Query("UPDATE decks SET name = :name, description = :description, colorIndex = :colorIndex, subjectId = :subjectId WHERE id = :deckId")
    suspend fun updateDeckDetails(
        deckId: Long,
        name: String,
        description: String,
        colorIndex: Int,
        subjectId: Long?
    )

    @Query("DELETE FROM decks WHERE id = :deckId")
    suspend fun deleteDeckById(deckId: Long)

    @Query("DELETE FROM decks")
    suspend fun clearDecks()

    // Flashcards
    @Query("SELECT * FROM flashcards ORDER BY nextReviewAt ASC, createdAt ASC")
    fun observeFlashcards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY createdAt DESC, id DESC")
    fun observeCardsInDeckCreatedDesc(deckId: Long): Flow<List<FlashcardEntity>>

    @Query(
        """
        SELECT * FROM flashcards
        WHERE deckId = :deckId
          AND (front LIKE :pattern ESCAPE '\' OR back LIKE :pattern ESCAPE '\')
        ORDER BY createdAt DESC, id DESC
        """
    )
    fun searchCardsInDeckCreatedDesc(deckId: Long, pattern: String): Flow<List<FlashcardEntity>>

    @Query(
        """
        SELECT * FROM flashcards
        WHERE deckId = :deckId
          AND (front LIKE :pattern ESCAPE '\' OR back LIKE :pattern ESCAPE '\')
        ORDER BY createdAt ASC, id ASC
        """
    )
    fun searchCardsInDeckCreatedAsc(deckId: Long, pattern: String): Flow<List<FlashcardEntity>>

    @Query(
        """
        SELECT * FROM flashcards
        WHERE deckId = :deckId
          AND (front LIKE :pattern ESCAPE '\' OR back LIKE :pattern ESCAPE '\')
        ORDER BY front COLLATE NOCASE ASC, id ASC
        """
    )
    fun searchCardsInDeckFrontAsc(deckId: Long, pattern: String): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY createdAt ASC, id ASC")
    fun observeCardsInDeckCreatedAsc(deckId: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY front COLLATE NOCASE ASC, id ASC")
    fun observeCardsInDeckFrontAsc(deckId: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT COUNT(*) FROM flashcards WHERE deckId = :deckId")
    suspend fun countCardsInDeckOnce(deckId: Long): Int

    @Query("SELECT COUNT(*) FROM feynman_topics WHERE deckId = :deckId")
    suspend fun countTopicsInDeckOnce(deckId: Long): Int

    @Query("SELECT * FROM flashcards WHERE id = :cardId LIMIT 1")
    suspend fun getFlashcardByIdOnce(cardId: Long): FlashcardEntity?

    @Query(
        """
        SELECT * FROM flashcards
        WHERE front LIKE :pattern ESCAPE '\' OR back LIKE :pattern ESCAPE '\'
        ORDER BY front COLLATE NOCASE ASC, createdAt DESC
        LIMIT :limit
        """
    )
    fun searchFlashcards(pattern: String, limit: Int = 60): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards ORDER BY createdAt ASC")
    suspend fun getAllFlashcardsOnce(): List<FlashcardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcard(card: FlashcardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcards(cards: List<FlashcardEntity>)

    @Update
    suspend fun updateFlashcard(card: FlashcardEntity)

    /** Targeted update guaranteeing box, nextReviewAt, lastReviewedAt, and createdAt are never altered. */
    @Query("UPDATE flashcards SET deckId = :deckId, front = :front, back = :back WHERE id = :cardId")
    suspend fun updateFlashcardContent(cardId: Long, deckId: Long, front: String, back: String)

    /** Moves all flashcards from sourceDeckId to targetDeckId while preserving all SR progress fields. */
    @Query("UPDATE flashcards SET deckId = :targetDeckId WHERE deckId = :sourceDeckId")
    suspend fun moveFlashcardsToDeck(sourceDeckId: Long, targetDeckId: Long)

    @Query("DELETE FROM flashcards WHERE id = :cardId")
    suspend fun deleteFlashcardById(cardId: Long)

    @Query("DELETE FROM flashcards")
    suspend fun clearFlashcards()

    // Feynman topics
    @Query("SELECT * FROM feynman_topics ORDER BY createdAt DESC")
    fun observeFeynmanTopics(): Flow<List<FeynmanTopicEntity>>

    @Query("SELECT * FROM feynman_topics ORDER BY createdAt ASC")
    suspend fun getAllFeynmanTopicsOnce(): List<FeynmanTopicEntity>

    @Query("SELECT * FROM feynman_topics WHERE title LIKE :pattern ESCAPE '\\' ORDER BY title COLLATE NOCASE ASC LIMIT :limit")
    fun searchFeynmanTopics(pattern: String, limit: Int = 40): Flow<List<FeynmanTopicEntity>>

    @Query("SELECT * FROM feynman_topics WHERE id = :topicId LIMIT 1")
    suspend fun getFeynmanTopicByIdOnce(topicId: Long): FeynmanTopicEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeynmanTopic(topic: FeynmanTopicEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeynmanTopics(topics: List<FeynmanTopicEntity>)

    @Update
    suspend fun updateFeynmanTopic(topic: FeynmanTopicEntity)

    /** Targeted update preserving lastExplanation, lastReviewedAt, and createdAt. */
    @Query("UPDATE feynman_topics SET title = :title, deckId = :deckId, subjectId = :subjectId, keyPointsJson = :keyPointsJson WHERE id = :topicId")
    suspend fun updateFeynmanTopicDetails(
        topicId: Long,
        title: String,
        deckId: Long?,
        subjectId: Long?,
        keyPointsJson: String
    )

    @Query("UPDATE feynman_topics SET deckId = :targetDeckId WHERE deckId = :sourceDeckId")
    suspend fun moveTopicsToDeck(sourceDeckId: Long, targetDeckId: Long?)

    @Query("UPDATE feynman_topics SET deckId = NULL WHERE deckId = :deckId")
    suspend fun clearDeckFromTopics(deckId: Long)

    @Query("DELETE FROM feynman_topics WHERE id = :topicId")
    suspend fun deleteFeynmanTopicById(topicId: Long)

    @Query("DELETE FROM feynman_topics")
    suspend fun clearFeynmanTopics()

    // Helper lookups for snapshots
    @Query("SELECT * FROM decks WHERE id = :deckId LIMIT 1")
    suspend fun getDeckByIdOnce(deckId: Long): DeckEntity?

    @Query("SELECT * FROM subjects WHERE id = :subjectId LIMIT 1")
    suspend fun getSubjectByIdOnce(subjectId: Long): SubjectEntity?

    // Review history logs
    @Query("SELECT * FROM review_logs ORDER BY reviewedAt DESC, id DESC")
    fun observeReviewLogs(): Flow<List<ReviewLogEntity>>

    @Query("SELECT * FROM review_logs ORDER BY reviewedAt ASC, id ASC")
    suspend fun getAllReviewLogsOnce(): List<ReviewLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewLog(log: ReviewLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewLogs(logs: List<ReviewLogEntity>)

    @Query("DELETE FROM review_logs WHERE id = :logId")
    suspend fun deleteReviewLogById(logId: Long)

    @Query("DELETE FROM review_logs")
    suspend fun clearReviewLogs()

    // Feynman explanation history logs
    @Query("SELECT * FROM feynman_explanation_logs ORDER BY createdAt DESC, id DESC")
    fun observeAllFeynmanExplanationLogs(): Flow<List<FeynmanExplanationLogEntity>>

    @Query("SELECT * FROM feynman_explanation_logs WHERE topicId = :topicId ORDER BY createdAt DESC, id DESC")
    fun observeFeynmanExplanationLogsForTopic(topicId: Long): Flow<List<FeynmanExplanationLogEntity>>

    @Query("SELECT * FROM feynman_explanation_logs WHERE topicId = :topicId ORDER BY createdAt DESC, id DESC LIMIT 1")
    suspend fun getLatestFeynmanExplanationLogOnce(topicId: Long): FeynmanExplanationLogEntity?

    @Query("SELECT * FROM feynman_explanation_logs ORDER BY createdAt ASC, id ASC")
    suspend fun getAllFeynmanExplanationLogsOnce(): List<FeynmanExplanationLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeynmanExplanationLog(log: FeynmanExplanationLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeynmanExplanationLogs(logs: List<FeynmanExplanationLogEntity>)

    @Query("DELETE FROM feynman_explanation_logs")
    suspend fun clearFeynmanExplanationLogs()
}
