package com.example.ui

import com.example.data.AcademicPeriodEntity
import com.example.data.CurriculumRelationEntity
import com.example.data.DeckEntity
import com.example.data.FeynmanTopicEntity
import com.example.data.FlashcardEntity
import com.example.data.StudyLinkEntity
import com.example.data.StudyStatsSnapshot
import com.example.data.SubjectEntity

data class SubjectSummaryUi(
    val subject: SubjectEntity,
    val periodName: String?,
    val deckCount: Int,
    val cardCount: Int,
    val dueCardsCount: Int,
    val topicCount: Int,
    val relationsCount: Int,
    val studyLinksCount: Int
)

data class CurriculumRelationUi(
    val relation: CurriculumRelationEntity,
    val relatedSubject: SubjectEntity,
    val relatedPeriodName: String?,
    val isOutgoing: Boolean
)

data class StudyLinkUi(
    val link: StudyLinkEntity,
    val relatedSubject: SubjectEntity,
    val relatedPeriodName: String?,
    val deckCount: Int,
    val cardCount: Int,
    val topicCount: Int
)

data class PeriodActivationRequest(
    val targetPeriod: AcademicPeriodEntity,
    val currentActivePeriod: AcademicPeriodEntity
)

data class PeriodCardUi(
    val period: AcademicPeriodEntity,
    val subjectCount: Int,
    val deckCount: Int,
    val cardCount: Int,
    val topicCount: Int,
    val reviewCount: Int
)

data class SubjectDetailOrigin(
    val subjectId: Long,
    val readOnlyFromSubjectName: String? = null
)

sealed interface SubjectDetailUiState {
    data object Idle : SubjectDetailUiState
    data object Loading : SubjectDetailUiState
    data class Error(val message: String) : SubjectDetailUiState
    data class Ready(
        val subject: SubjectEntity,
        val period: AcademicPeriodEntity?,
        val readOnlyFromSubjectName: String?,
        val decks: List<DeckEntity>,
        val cards: List<FlashcardEntity>,
        val topics: List<FeynmanTopicEntity>,
        val stats: StudyStatsSnapshot,
        /** Subjects that are prerequisites OF this subject (incoming edges: X -> this). */
        val prerequisitesNeeded: List<CurriculumRelationUi>,
        /** Subjects for which this subject IS a prerequisite (outgoing edges: this -> Y). */
        val unlocksSubjects: List<CurriculumRelationUi>,
        /** Symmetric corequisites. */
        val corequisites: List<CurriculumRelationUi>,
        /** Symmetric personal study links (no content duplication). */
        val studyLinks: List<StudyLinkUi>
    ) : SubjectDetailUiState
}
