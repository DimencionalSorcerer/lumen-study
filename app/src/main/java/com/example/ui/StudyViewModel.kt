package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AcademicPeriodEntity
import com.example.data.AcademicPeriodStatus
import com.example.data.BackupPrefs
import com.example.data.BackupSerializer
import com.example.data.BackupSummary
import com.example.data.CurriculumRelationEntity
import com.example.data.CurriculumRelationType
import com.example.data.DeckCardSortOrder
import com.example.data.DeckEntity
import com.example.data.FeynmanExplanationLogEntity
import com.example.data.FeynmanTopicEntity
import com.example.data.FlashcardEntity
import com.example.data.PendingBackupImport
import com.example.data.PeriodDeleteStats
import com.example.data.SpacedRepetition
import com.example.data.StatsScopeFilter
import com.example.data.StudyLinkEntity
import com.example.data.StudyRepository
import com.example.data.StudyStatsCalculator
import com.example.data.StudyStatsSnapshot
import com.example.data.SubjectEntity
import com.example.data.SubjectFilter
import com.example.data.SubjectStatus
import com.example.ui.components.AppTab
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class FeynmanStep {
    CHOOSE,
    EXPLAIN,
    COMPARE
}

data class ReviewDeckStats(
    val deck: DeckEntity,
    val subjectName: String,
    val totalCards: Int,
    val dueCards: Int,
    val box1: Int,
    val box2: Int,
    val box3: Int
)

/**
 * Snapshot of the previous answered card and the exact session scope it belonged to.
 * Prevents Undo from mutating a different deck/subject session.
 */
data class UndoReviewSnapshot(
    val previousCard: FlashcardEntity,
    val reviewLogId: Long?,
    val sessionSubjectFilter: Long,
    val sessionDeckId: Long?,
    val previousPracticeAllMode: Boolean,
    val previousPracticeAllRemainingIds: List<Long>,
    val previousSessionCompleted: Int,
    val previousSessionTotal: Int
)

data class StudyUiState(
    val currentTab: AppTab = AppTab.HOME,
    val academicPeriods: List<AcademicPeriodEntity> = emptyList(),
    val activePeriod: AcademicPeriodEntity? = null,
    val periodCards: List<PeriodCardUi> = emptyList(),
    val activePeriodSubjectSummaries: List<SubjectSummaryUi> = emptyList(),
    val unassignedSubjectSummaries: List<SubjectSummaryUi> = emptyList(),
    val archivedPeriodCards: List<PeriodCardUi> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val curriculumRelations: List<CurriculumRelationEntity> = emptyList(),
    val studyLinks: List<StudyLinkEntity> = emptyList(),
    val decks: List<DeckEntity> = emptyList(),
    val flashcards: List<FlashcardEntity> = emptyList(),
    val topics: List<FeynmanTopicEntity> = emptyList(),

    // Active subject filters per screen
    val homeSubjectFilter: Long = SubjectFilter.ALL,
    val reviewSubjectFilter: Long = SubjectFilter.ALL,
    val feynmanSubjectFilter: Long = SubjectFilter.ALL,
    val statsScopeFilter: StatsScopeFilter = StatsScopeFilter.All,

    val deckStats: List<ReviewDeckStats> = emptyList(),
    val filteredHomeDeckStats: List<ReviewDeckStats> = emptyList(),
    val filteredReviewDecks: List<DeckEntity> = emptyList(),
    val filteredFeynmanTopics: List<FeynmanTopicEntity> = emptyList(),

    val totalDueToday: Int = 0,
    val box1Count: Int = 0,
    val box2Count: Int = 0,
    val box3Count: Int = 0,

    // Review state
    val selectedReviewDeckId: Long? = null,
    val practiceAllMode: Boolean = false,
    val reviewSessionTotal: Int = 0,
    val reviewSessionCompleted: Int = 0,
    val isCardFlipped: Boolean = false,
    val currentReviewCardId: Long? = null,
    val canUndoReview: Boolean = false,

    // Feynman state
    val feynmanStep: FeynmanStep = FeynmanStep.CHOOSE,
    val selectedTopicId: Long? = null,
    val feynmanDraftExplanation: String = "",
    val feynmanCoveredPoints: Set<Int> = emptySet(),

    // Backup reminder state
    val lastExportedAt: Long = 0L,
    val showBackupReminder: Boolean = true,

    // Secondary navigation (Deck Explorer, Global Search, Stats, Academic Periods, Archive, Subject Detail)
    val activeDeckDetailId: Long? = null,
    val isGlobalSearchOpen: Boolean = false,
    val isStatsOpen: Boolean = false,
    val isPeriodsManagerOpen: Boolean = false,
    val isArchiveOpen: Boolean = false,
    val activeSubjectDetailId: Long? = null,
    val activeSubjectReadOnlyOrigin: String? = null,
    val activeFeynmanHistoryTopicId: Long? = null,
    val pendingOpenCardId: Long? = null,
    val deckDetailSearchQuery: String = "",
    val deckDetailSortOrder: DeckCardSortOrder = DeckCardSortOrder.CREATED_DESC,
    val globalSearchQuery: String = "",
    val totalReviewLogsCount: Int = 0,
    val totalExplanationLogsCount: Int = 0,
    val pendingPeriodActivation: PeriodActivationRequest? = null,

    // Global feedback / modals
    val showBackupDialog: Boolean = false,
    val pendingImportSummary: BackupSummary? = null,
    val showSubjectsDialog: Boolean = false,
    val feedbackMessage: String? = null,
    val isFeedbackError: Boolean = false
)

private data class LocalSessionState(
    val currentTab: AppTab = AppTab.HOME,
    val homeSubjectFilter: Long = SubjectFilter.ALL,
    val reviewSubjectFilter: Long = SubjectFilter.ALL,
    val feynmanSubjectFilter: Long = SubjectFilter.ALL,
    val statsScopeFilter: StatsScopeFilter = StatsScopeFilter.All,
    val selectedReviewDeckId: Long? = null,
    val practiceAllMode: Boolean = false,
    val practiceAllRemainingIds: List<Long> = emptyList(),
    val reviewSessionTotal: Int = 0,
    val reviewSessionCompleted: Int = 0,
    val isCardFlipped: Boolean = false,
    val undoSnapshot: UndoReviewSnapshot? = null,
    val feynmanStep: FeynmanStep = FeynmanStep.CHOOSE,
    val selectedTopicId: Long? = null,
    val feynmanDraftExplanation: String = "",
    val feynmanCoveredPoints: Set<Int> = emptySet(),
    val lastExportedAt: Long = 0L,
    val nowMillis: Long = System.currentTimeMillis(),
    val activeDeckDetailId: Long? = null,
    val isGlobalSearchOpen: Boolean = false,
    val isStatsOpen: Boolean = false,
    val isPeriodsManagerOpen: Boolean = false,
    val isArchiveOpen: Boolean = false,
    val subjectBackStack: List<SubjectDetailOrigin> = emptyList(),
    val activeFeynmanHistoryTopicId: Long? = null,
    val pendingOpenCardId: Long? = null,
    val deckDetailSearchQuery: String = "",
    val deckDetailSortOrder: DeckCardSortOrder = DeckCardSortOrder.CREATED_DESC,
    val globalSearchQuery: String = "",
    val pendingPeriodActivation: PeriodActivationRequest? = null,
    val showBackupDialog: Boolean = false,
    val pendingBackupImport: PendingBackupImport? = null,
    val showSubjectsDialog: Boolean = false,
    val feedbackMessage: String? = null,
    val isFeedbackError: Boolean = false
)

private data class AcademicGraphSnapshot(
    val periods: List<AcademicPeriodEntity>,
    val relations: List<CurriculumRelationEntity>,
    val studyLinks: List<StudyLinkEntity>
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class StudyViewModel(
    private val repository: StudyRepository,
    private val backupPrefs: BackupPrefs,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val timeZone: TimeZone = TimeZone.getDefault()
) : ViewModel() {

    @Volatile
    private var isAnsweringCard = false

    @Volatile
    private var isUndoingReview = false

    @Volatile
    private var isApplyingBackup = false

    private val sessionState = MutableStateFlow(
        LocalSessionState(
            lastExportedAt = backupPrefs.getLastExportedAt(),
            nowMillis = clock()
        )
    )
    private val _pendingExportReady = MutableStateFlow<String?>(null)
    val pendingExportReady: StateFlow<String?> = _pendingExportReady.asStateFlow()

    private val academicGraph = combine(
        repository.academicPeriods,
        repository.curriculumRelations,
        repository.studyLinks
    ) { periods, relations, links ->
        AcademicGraphSnapshot(periods, relations, links)
    }

    private val historyCounts = combine(
        repository.reviewLogs.map { it.size }.distinctUntilChanged(),
        repository.feynmanExplanationLogs.map { it.size }.distinctUntilChanged()
    ) { reviews, explanations -> reviews to explanations }

    val uiState: StateFlow<StudyUiState> = combine(
        combine(repository.subjects, repository.decks, repository.flashcards) { s, d, c -> Triple(s, d, c) },
        combine(repository.feynmanTopics, academicGraph, repository.reviewLogs) { t, g, r -> Triple(t, g, r) },
        historyCounts,
        sessionState
    ) { (subjects, decks, cards), (topics, graph, reviewLogs), (reviewLogsCount, explanationLogsCount), session ->
        val now = session.nowMillis
        val periods = graph.periods
        val relations = graph.relations
        val studyLinks = graph.studyLinks

        val periodMap = periods.associateBy { it.id }
        val activePeriod = periods.firstOrNull { it.periodStatus() == AcademicPeriodStatus.ACTIVE }
        val subjectMap = subjects.associateBy { it.id }
        val cardsByDeck = cards.groupBy { it.deckId }

        fun buildSubjectSummary(s: SubjectEntity): SubjectSummaryUi {
            val sDecks = decks.filter { it.subjectId == s.id }
            val sDeckIds = sDecks.map { it.id }.toSet()
            val sCards = cards.filter { it.deckId in sDeckIds }
            val sTopicsCount = topics.count { it.subjectId == s.id }
            val relCount = relations.count { it.sourceSubjectId == s.id || it.targetSubjectId == s.id }
            val linkCount = studyLinks.count { it.sourceSubjectId == s.id || it.targetSubjectId == s.id }
            return SubjectSummaryUi(
                subject = s,
                periodName = s.periodId?.let { periodMap[it]?.name },
                deckCount = sDecks.size,
                cardCount = sCards.size,
                dueCardsCount = sCards.count { SpacedRepetition.isDue(it.nextReviewAt, now) },
                topicCount = sTopicsCount,
                relationsCount = relCount,
                studyLinksCount = linkCount
            )
        }

        val activePeriodSubjectSummaries = if (activePeriod != null) {
            subjects.filter { it.periodId == activePeriod.id }.map(::buildSubjectSummary)
        } else emptyList()

        val unassignedSubjectSummaries = subjects
            .filter { it.periodId == null }
            .map(::buildSubjectSummary)

        val periodCards = periods.map { p ->
            val pSubjects = subjects.filter { it.periodId == p.id }
            val pSubjectIds = pSubjects.map { it.id }.toSet()
            val pDecks = decks.filter { it.subjectId in pSubjectIds }
            val pDeckIds = pDecks.map { it.id }.toSet()
            val pCardsCount = cards.count { it.deckId in pDeckIds }
            val pTopicsCount = topics.count { it.subjectId in pSubjectIds }
            val pReviewCount = reviewLogs.count { it.subjectIdAtReview in pSubjectIds }
            PeriodCardUi(
                period = p,
                subjectCount = pSubjects.size,
                deckCount = pDecks.size,
                cardCount = pCardsCount,
                topicCount = pTopicsCount,
                reviewCount = pReviewCount
            )
        }

        val archivedPeriodCards = periodCards.filter {
            val st = it.period.periodStatus()
            st == AcademicPeriodStatus.FINISHED || st == AcademicPeriodStatus.ARCHIVED
        }

        val stats = decks.map { deck ->
            val deckCards = cardsByDeck[deck.id].orEmpty()
            ReviewDeckStats(
                deck = deck,
                subjectName = deck.subjectId?.let { sid ->
                    val subj = subjectMap[sid]
                    if (subj != null) {
                        val pName = subj.periodId?.let { periodMap[it]?.name }
                        if (pName != null && subjects.count { it.name.equals(subj.name, ignoreCase = true) } > 1) {
                            "${subj.name} ($pName)"
                        } else {
                            subj.name
                        }
                    } else null
                } ?: SubjectFilter.NO_SUBJECT_LABEL,
                totalCards = deckCards.size,
                dueCards = deckCards.count { SpacedRepetition.isDue(it.nextReviewAt, now) },
                box1 = deckCards.count { it.box == 1 },
                box2 = deckCards.count { it.box == 2 },
                box3 = deckCards.count { it.box == 3 }
            )
        }

        val filteredHomeStats = stats.filter {
            SubjectFilter.matches(it.deck.subjectId, session.homeSubjectFilter)
        }

        val filteredReviewDecks = decks.filter {
            SubjectFilter.matches(it.subjectId, session.reviewSubjectFilter)
        }
        val filteredReviewDeckIds = filteredReviewDecks.map { it.id }.toSet()

        val activeDeckId = session.selectedReviewDeckId?.takeIf { it in filteredReviewDeckIds }
        val filteredDeckCards = if (activeDeckId != null) {
            cards.filter { it.deckId == activeDeckId }
        } else {
            cards.filter { it.deckId in filteredReviewDeckIds }
        }

        val queue = if (session.practiceAllMode) {
            val map = filteredDeckCards.associateBy { it.id }
            session.practiceAllRemainingIds.mapNotNull { map[it] }
        } else {
            filteredDeckCards.filter { SpacedRepetition.isDue(it.nextReviewAt, now) }
                .sortedWith(compareBy<FlashcardEntity> { it.box }.thenBy { it.nextReviewAt })
        }

        val filteredTopics = topics.filter {
            SubjectFilter.matches(it.subjectId, session.feynmanSubjectFilter)
        }

        val totalDueAll = cards.count { SpacedRepetition.isDue(it.nextReviewAt, now) }
        val activeTotal = if (session.reviewSessionTotal > 0) {
            maxOf(session.reviewSessionTotal, session.reviewSessionCompleted + queue.size)
        } else {
            queue.size
        }

        val undoValidForCurrentSession = session.undoSnapshot?.let { snap ->
            snap.sessionSubjectFilter == session.reviewSubjectFilter &&
                snap.sessionDeckId == activeDeckId &&
                cards.any { it.id == snap.previousCard.id }
        } == true

        val currentSubjectNav = session.subjectBackStack.lastOrNull()

        StudyUiState(
            currentTab = session.currentTab,
            academicPeriods = periods,
            activePeriod = activePeriod,
            periodCards = periodCards,
            activePeriodSubjectSummaries = activePeriodSubjectSummaries,
            unassignedSubjectSummaries = unassignedSubjectSummaries,
            archivedPeriodCards = archivedPeriodCards,
            subjects = subjects,
            curriculumRelations = relations,
            studyLinks = studyLinks,
            decks = decks,
            flashcards = cards,
            topics = topics,
            homeSubjectFilter = session.homeSubjectFilter,
            reviewSubjectFilter = session.reviewSubjectFilter,
            feynmanSubjectFilter = session.feynmanSubjectFilter,
            statsScopeFilter = session.statsScopeFilter,
            deckStats = stats,
            filteredHomeDeckStats = filteredHomeStats,
            filteredReviewDecks = filteredReviewDecks,
            filteredFeynmanTopics = filteredTopics,
            totalDueToday = totalDueAll,
            box1Count = cards.count { it.box == 1 },
            box2Count = cards.count { it.box == 2 },
            box3Count = cards.count { it.box == 3 },
            selectedReviewDeckId = activeDeckId,
            practiceAllMode = session.practiceAllMode,
            reviewSessionTotal = activeTotal,
            reviewSessionCompleted = session.reviewSessionCompleted,
            isCardFlipped = session.isCardFlipped,
            currentReviewCardId = queue.firstOrNull()?.id,
            canUndoReview = undoValidForCurrentSession,
            feynmanStep = session.feynmanStep,
            selectedTopicId = session.selectedTopicId,
            feynmanDraftExplanation = session.feynmanDraftExplanation,
            feynmanCoveredPoints = session.feynmanCoveredPoints,
            lastExportedAt = session.lastExportedAt,
            showBackupReminder = BackupPrefs.shouldShowReminder(session.lastExportedAt, now),
            activeDeckDetailId = session.activeDeckDetailId,
            isGlobalSearchOpen = session.isGlobalSearchOpen,
            isStatsOpen = session.isStatsOpen,
            isPeriodsManagerOpen = session.isPeriodsManagerOpen,
            isArchiveOpen = session.isArchiveOpen,
            activeSubjectDetailId = currentSubjectNav?.subjectId,
            activeSubjectReadOnlyOrigin = currentSubjectNav?.readOnlyFromSubjectName,
            activeFeynmanHistoryTopicId = session.activeFeynmanHistoryTopicId,
            pendingOpenCardId = session.pendingOpenCardId,
            deckDetailSearchQuery = session.deckDetailSearchQuery,
            deckDetailSortOrder = session.deckDetailSortOrder,
            globalSearchQuery = session.globalSearchQuery,
            totalReviewLogsCount = reviewLogsCount,
            totalExplanationLogsCount = explanationLogsCount,
            pendingPeriodActivation = session.pendingPeriodActivation,
            showBackupDialog = session.showBackupDialog,
            pendingImportSummary = session.pendingBackupImport?.summary,
            showSubjectsDialog = session.showSubjectsDialog,
            feedbackMessage = session.feedbackMessage,
            isFeedbackError = session.isFeedbackError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudyUiState(
            lastExportedAt = backupPrefs.getLastExportedAt(),
            showBackupReminder = BackupPrefs.shouldShowReminder(backupPrefs.getLastExportedAt(), clock())
        )
    )

    /** Reactive state for SubjectDetailScreen (supports read-only linked consultation). */
    val subjectDetailState: StateFlow<SubjectDetailUiState> = sessionState
        .map { it.subjectBackStack.lastOrNull() }
        .distinctUntilChanged()
        .flatMapLatest { origin ->
            if (origin == null) return@flatMapLatest flowOf<SubjectDetailUiState>(SubjectDetailUiState.Idle)
            combine(
                combine(repository.subjects, repository.decks, repository.flashcards) { s, d, c -> Triple(s, d, c) },
                combine(repository.feynmanTopics, repository.reviewLogs, repository.feynmanExplanationLogs) { t, r, e -> Triple(t, r, e) },
                academicGraph
            ) { (subjects, decks, cards), (topics, reviewLogs, explanationLogs), graph ->
                val subject = subjects.firstOrNull { it.id == origin.subjectId }
                    ?: return@combine SubjectDetailUiState.Error("No se encontró esta materia o fue eliminada.")
                val subjectMap = subjects.associateBy { it.id }
                val periodMap = graph.periods.associateBy { it.id }
                val period = subject.periodId?.let { periodMap[it] }

                val sDecks = decks.filter { it.subjectId == subject.id }
                val sDeckIds = sDecks.map { it.id }.toSet()
                val sCards = cards.filter { it.deckId in sDeckIds }
                val sTopics = topics.filter { it.subjectId == subject.id }

                val stats = StudyStatsCalculator.calculate(
                    periods = graph.periods,
                    subjects = subjects,
                    decks = decks,
                    cards = cards,
                    topics = topics,
                    reviewLogs = reviewLogs,
                    explanationLogs = explanationLogs,
                    nowMillis = clock(),
                    timeZone = timeZone,
                    scopeFilter = StatsScopeFilter.Subject(subject.id)
                )

                val prereqsNeeded = graph.relations
                    .filter { it.type() == CurriculumRelationType.PREREQUISITE && it.targetSubjectId == subject.id }
                    .mapNotNull { rel ->
                        val other = subjectMap[rel.sourceSubjectId] ?: return@mapNotNull null
                        CurriculumRelationUi(
                            relation = rel,
                            relatedSubject = other,
                            relatedPeriodName = other.periodId?.let { periodMap[it]?.name },
                            isOutgoing = false
                        )
                    }

                val unlocksSubjects = graph.relations
                    .filter { it.type() == CurriculumRelationType.PREREQUISITE && it.sourceSubjectId == subject.id }
                    .mapNotNull { rel ->
                        val other = subjectMap[rel.targetSubjectId] ?: return@mapNotNull null
                        CurriculumRelationUi(
                            relation = rel,
                            relatedSubject = other,
                            relatedPeriodName = other.periodId?.let { periodMap[it]?.name },
                            isOutgoing = true
                        )
                    }

                val corequisites = graph.relations
                    .filter {
                        it.type() == CurriculumRelationType.COREQUISITE &&
                            (it.sourceSubjectId == subject.id || it.targetSubjectId == subject.id)
                    }
                    .mapNotNull { rel ->
                        val otherId = if (rel.sourceSubjectId == subject.id) rel.targetSubjectId else rel.sourceSubjectId
                        val other = subjectMap[otherId] ?: return@mapNotNull null
                        CurriculumRelationUi(
                            relation = rel,
                            relatedSubject = other,
                            relatedPeriodName = other.periodId?.let { periodMap[it]?.name },
                            isOutgoing = false
                        )
                    }

                val studyLinksUi = graph.studyLinks
                    .filter { it.sourceSubjectId == subject.id || it.targetSubjectId == subject.id }
                    .mapNotNull { link ->
                        val otherId = if (link.sourceSubjectId == subject.id) link.targetSubjectId else link.sourceSubjectId
                        val other = subjectMap[otherId] ?: return@mapNotNull null
                        val otherDecks = decks.filter { it.subjectId == other.id }
                        val otherDeckIds = otherDecks.map { it.id }.toSet()
                        val otherCardsCount = cards.count { it.deckId in otherDeckIds }
                        val otherTopicsCount = topics.count { it.subjectId == other.id }
                        StudyLinkUi(
                            link = link,
                            relatedSubject = other,
                            relatedPeriodName = other.periodId?.let { periodMap[it]?.name },
                            deckCount = otherDecks.size,
                            cardCount = otherCardsCount,
                            topicCount = otherTopicsCount
                        )
                    }

                SubjectDetailUiState.Ready(
                    subject = subject,
                    period = period,
                    readOnlyFromSubjectName = origin.readOnlyFromSubjectName,
                    decks = sDecks,
                    cards = sCards,
                    topics = sTopics,
                    stats = stats,
                    prerequisitesNeeded = prereqsNeeded,
                    unlocksSubjects = unlocksSubjects,
                    corequisites = corequisites,
                    studyLinks = studyLinksUi
                )
            }
                .onStart { emit(SubjectDetailUiState.Loading) }
                .catch { error ->
                    emit(SubjectDetailUiState.Error(error.message ?: "Error al cargar la materia."))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SubjectDetailUiState.Idle
        )

    private data class DeckQueryParams(
        val deckId: Long?,
        val query: String,
        val sortOrder: DeckCardSortOrder
    )

    /** Reactive Room-backed state for the Deck Explorer / Detail screen. */
    val deckDetailState: StateFlow<DeckDetailUiState> = sessionState
        .map { DeckQueryParams(it.activeDeckDetailId, it.deckDetailSearchQuery, it.deckDetailSortOrder) }
        .distinctUntilChanged()
        .debounce { params -> if (params.deckId != null && params.query.isNotEmpty()) 150L else 0L }
        .flatMapLatest { params ->
            val deckId = params.deckId ?: return@flatMapLatest flowOf<DeckDetailUiState>(DeckDetailUiState.Idle)
            combine(
                repository.observeDeckById(deckId),
                repository.observeCardsInDeck(deckId, params.query, params.sortOrder),
                repository.observeCardsInDeck(deckId, "", DeckCardSortOrder.CREATED_DESC),
                repository.subjects,
                repository.feynmanTopics
            ) { deck, filteredCards, allDeckCards, subjects, topics ->
                if (deck == null) {
                    DeckDetailUiState.Error("No se encontró este mazo o fue eliminado.")
                } else {
                    val now = clock()
                    val subjectName = deck.subjectId?.let { sid ->
                        subjects.firstOrNull { it.id == sid }?.name
                    } ?: SubjectFilter.NO_SUBJECT_LABEL
                    DeckDetailUiState.Ready(
                        deck = deck,
                        subjectName = subjectName,
                        totalCardsInDeck = allDeckCards.size,
                        dueCardsInDeck = allDeckCards.count { SpacedRepetition.isDue(it.nextReviewAt, now) },
                        box1 = allDeckCards.count { it.box == 1 },
                        box2 = allDeckCards.count { it.box == 2 },
                        box3 = allDeckCards.count { it.box == 3 },
                        searchQuery = params.query,
                        sortOrder = params.sortOrder,
                        cards = filteredCards,
                        linkedTopicsCount = topics.count { it.deckId == deck.id }
                    )
                }
            }
                .onStart { emit(DeckDetailUiState.Loading) }
                .catch { error ->
                    emit(DeckDetailUiState.Error(error.message ?: "Error al cargar las tarjetas del mazo."))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DeckDetailUiState.Idle
        )

    /** Reactive offline global search state backed directly by Room SQL queries. */
    val searchState: StateFlow<SearchUiState> = sessionState
        .map { it.globalSearchQuery }
        .distinctUntilChanged()
        .debounce { query -> if (query.trim().isEmpty()) 0L else 180L }
        .flatMapLatest { rawQuery ->
            val clean = rawQuery.trim()
            if (clean.isEmpty()) {
                return@flatMapLatest flowOf<SearchUiState>(SearchUiState.EmptyQuery)
            }
            combine(
                repository.searchDecks(clean),
                repository.searchFlashcards(clean),
                repository.searchFeynmanTopics(clean),
                combine(repository.subjects, repository.decks, repository.flashcards) { s, d, c ->
                    Triple(s, d, c)
                }
            ) { matchedDecks, matchedCards, matchedTopics, (allSubjects, allDecks, allCards) ->
                val subjectMap = allSubjects.associateBy { it.id }
                val deckMap = allDecks.associateBy { it.id }
                val cardCountsByDeck = allCards.groupingBy { it.deckId }.eachCount()

                val deckHits = matchedDecks.map { deck ->
                    DeckSearchHit(
                        deck = deck,
                        subjectName = deck.subjectId?.let { subjectMap[it]?.name } ?: SubjectFilter.NO_SUBJECT_LABEL,
                        cardCount = cardCountsByDeck[deck.id] ?: 0
                    )
                }
                val cardHits = matchedCards.map { card ->
                    val deck = deckMap[card.deckId]
                    FlashcardSearchHit(
                        card = card,
                        deckName = deck?.name ?: "Mazo",
                        subjectName = deck?.subjectId?.let { subjectMap[it]?.name } ?: SubjectFilter.NO_SUBJECT_LABEL
                    )
                }
                val topicHits = matchedTopics.map { topic ->
                    TopicSearchHit(
                        topic = topic,
                        deckName = topic.deckId?.let { deckMap[it]?.name },
                        subjectName = topic.subjectId?.let { subjectMap[it]?.name } ?: SubjectFilter.NO_SUBJECT_LABEL,
                        keyPointsCount = topic.keyPointsList().size
                    )
                }

                if (deckHits.isEmpty() && cardHits.isEmpty() && topicHits.isEmpty()) {
                    SearchUiState.NoResults(clean)
                } else {
                    SearchUiState.Results(
                        query = clean,
                        decks = deckHits,
                        flashcards = cardHits,
                        topics = topicHits
                    )
                }
            }
                .onStart { emit(SearchUiState.Loading) }
                .catch { error ->
                    emit(SearchUiState.Error(error.message ?: "No se pudo completar la búsqueda."))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SearchUiState.EmptyQuery
        )

    /** Reactive offline statistics and progress snapshot filterable by All, Period, or Subject. */
    val statsState: StateFlow<StudyStatsSnapshot> = combine(
        combine(repository.subjects, repository.decks, repository.flashcards) { s, d, c -> Triple(s, d, c) },
        combine(repository.feynmanTopics, repository.reviewLogs, repository.feynmanExplanationLogs) { t, r, e -> Triple(t, r, e) },
        repository.academicPeriods,
        sessionState.map { it.nowMillis to it.statsScopeFilter }.distinctUntilChanged()
    ) { (subjects, decks, cards), (topics, reviewLogs, explanationLogs), periods, (nowMillis, scopeFilter) ->
        StudyStatsCalculator.calculate(
            periods = periods,
            subjects = subjects,
            decks = decks,
            cards = cards,
            topics = topics,
            reviewLogs = reviewLogs,
            explanationLogs = explanationLogs,
            nowMillis = nowMillis,
            timeZone = timeZone,
            scopeFilter = scopeFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudyStatsSnapshot()
    )

    /** Reactive list of historical explanations for the currently inspected Feynman topic. */
    val activeTopicExplanationLogs: StateFlow<List<FeynmanExplanationLogEntity>> = sessionState
        .map { it.activeFeynmanHistoryTopicId }
        .distinctUntilChanged()
        .flatMapLatest { topicId ->
            if (topicId == null) flowOf(emptyList())
            else repository.observeExplanationLogsForTopic(topicId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /** Refreshes clock-dependent derived states (due cards today & 7-day backup reminder). */
    fun refreshTimeAndPrefs() {
        val now = clock()
        val lastExport = backupPrefs.getLastExportedAt()
        sessionState.update { state ->
            if (state.nowMillis == now && state.lastExportedAt == lastExport) state
            else state.copy(nowMillis = now, lastExportedAt = lastExport)
        }
    }

    // --- Navigation ---
    fun selectTab(tab: AppTab) {
        sessionState.update {
            it.copy(
                currentTab = tab,
                activeDeckDetailId = null,
                isGlobalSearchOpen = false,
                isStatsOpen = false,
                isPeriodsManagerOpen = false,
                isArchiveOpen = false,
                subjectBackStack = emptyList(),
                pendingOpenCardId = null,
                isCardFlipped = false
            )
        }
    }

    fun openStats(scopeFilter: StatsScopeFilter = StatsScopeFilter.All) {
        sessionState.update {
            it.copy(
                isStatsOpen = true,
                statsScopeFilter = scopeFilter,
                isGlobalSearchOpen = false,
                activeDeckDetailId = null,
                isPeriodsManagerOpen = false,
                isArchiveOpen = false,
                nowMillis = clock()
            )
        }
    }

    fun setStatsScopeFilter(filter: StatsScopeFilter) {
        sessionState.update { it.copy(statsScopeFilter = filter) }
    }

    fun closeStats() {
        sessionState.update {
            it.copy(
                isStatsOpen = false,
                statsScopeFilter = StatsScopeFilter.All
            )
        }
    }

    fun openPeriodsManager() {
        sessionState.update {
            it.copy(
                isPeriodsManagerOpen = true,
                isArchiveOpen = false,
                isGlobalSearchOpen = false,
                isStatsOpen = false,
                activeDeckDetailId = null
            )
        }
    }

    fun closePeriodsManager() {
        sessionState.update { it.copy(isPeriodsManagerOpen = false) }
    }

    fun openArchive() {
        sessionState.update {
            it.copy(
                isArchiveOpen = true,
                isPeriodsManagerOpen = false,
                isGlobalSearchOpen = false,
                isStatsOpen = false,
                activeDeckDetailId = null
            )
        }
    }

    fun closeArchive() {
        sessionState.update { it.copy(isArchiveOpen = false) }
    }

    fun openSubjectDetail(subjectId: Long, readOnlyFromSubjectName: String? = null) {
        sessionState.update { state ->
            state.copy(
                subjectBackStack = state.subjectBackStack + SubjectDetailOrigin(subjectId, readOnlyFromSubjectName),
                activeDeckDetailId = null,
                isGlobalSearchOpen = false,
                isStatsOpen = false
            )
        }
    }

    fun unlockActiveSubjectForEditing() {
        sessionState.update { state ->
            val current = state.subjectBackStack.lastOrNull() ?: return@update state
            val updated = state.subjectBackStack.dropLast(1) + current.copy(readOnlyFromSubjectName = null)
            state.copy(subjectBackStack = updated)
        }
    }

    fun closeSubjectDetail() {
        sessionState.update { state ->
            if (state.subjectBackStack.isEmpty()) state
            else state.copy(subjectBackStack = state.subjectBackStack.dropLast(1))
        }
    }

    fun openFeynmanTopicHistory(topicId: Long) {
        sessionState.update { it.copy(activeFeynmanHistoryTopicId = topicId) }
    }

    fun closeFeynmanTopicHistory() {
        sessionState.update { it.copy(activeFeynmanHistoryTopicId = null) }
    }

    // --- Deck Explorer & Global Search Navigation ---
    fun openDeckDetail(deckId: Long, cardIdToOpen: Long? = null) {
        sessionState.update {
            it.copy(
                activeDeckDetailId = deckId,
                isGlobalSearchOpen = false,
                isStatsOpen = false,
                pendingOpenCardId = cardIdToOpen,
                deckDetailSearchQuery = "",
                deckDetailSortOrder = DeckCardSortOrder.CREATED_DESC
            )
        }
    }

    fun closeDeckDetail() {
        sessionState.update {
            it.copy(
                activeDeckDetailId = null,
                pendingOpenCardId = null,
                deckDetailSearchQuery = ""
            )
        }
    }

    fun consumePendingOpenCard() {
        sessionState.update { it.copy(pendingOpenCardId = null) }
    }

    fun setDeckDetailSearchQuery(query: String) {
        sessionState.update { it.copy(deckDetailSearchQuery = query) }
    }

    fun setDeckDetailSortOrder(order: DeckCardSortOrder) {
        sessionState.update { it.copy(deckDetailSortOrder = order) }
    }

    fun openGlobalSearch() {
        sessionState.update { it.copy(isGlobalSearchOpen = true, isStatsOpen = false) }
    }

    fun closeGlobalSearch() {
        sessionState.update {
            it.copy(
                isGlobalSearchOpen = false,
                globalSearchQuery = ""
            )
        }
    }

    fun setGlobalSearchQuery(query: String) {
        sessionState.update { it.copy(globalSearchQuery = query) }
    }

    fun openFeynmanTopicFromSearch(topic: FeynmanTopicEntity) {
        sessionState.update {
            it.copy(
                currentTab = AppTab.FEYNMAN,
                isGlobalSearchOpen = false,
                isStatsOpen = false,
                activeDeckDetailId = null,
                subjectBackStack = emptyList(),
                isArchiveOpen = false,
                isPeriodsManagerOpen = false,
                selectedTopicId = topic.id,
                feynmanStep = FeynmanStep.EXPLAIN,
                feynmanDraftExplanation = topic.lastExplanation,
                feynmanCoveredPoints = emptySet()
            )
        }
    }

    // --- Academic Periods CRUD ---
    fun createAcademicPeriod(
        name: String,
        year: Int?,
        startDate: Long?,
        endDate: Long?,
        status: AcademicPeriodStatus
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            showFeedback("Escribe un nombre para el período académico.", isError = true)
            return
        }
        if (startDate != null && endDate != null && startDate > endDate) {
            showFeedback("La fecha de inicio no puede ser posterior a la fecha de fin.", isError = true)
            return
        }
        val currentActive = uiState.value.activePeriod
        if (status == AcademicPeriodStatus.ACTIVE && currentActive != null) {
            val draftTarget = AcademicPeriodEntity(
                id = 0L,
                name = cleanName,
                year = year,
                startDate = startDate,
                endDate = endDate,
                status = AcademicPeriodStatus.ACTIVE.name
            )
            sessionState.update {
                it.copy(pendingPeriodActivation = PeriodActivationRequest(draftTarget, currentActive))
            }
            return
        }
        viewModelScope.launch {
            repository.createAcademicPeriod(cleanName, year, startDate, endDate, status)
                .onSuccess {
                    showFeedback("Período «$cleanName» creado", isError = false)
                }
                .onFailure { error ->
                    showFeedback(error.message ?: "No se pudo crear el período.", isError = true)
                }
        }
    }

    fun updateAcademicPeriod(
        period: AcademicPeriodEntity,
        name: String,
        year: Int?,
        startDate: Long?,
        endDate: Long?
    ) {
        viewModelScope.launch {
            repository.updateAcademicPeriod(period, name, year, startDate, endDate)
                .onSuccess {
                    showFeedback("Período «${name.trim()}» actualizado", isError = false)
                }
                .onFailure { error ->
                    showFeedback(error.message ?: "No se pudo actualizar el período.", isError = true)
                }
        }
    }

    fun requestActivatePeriod(period: AcademicPeriodEntity) {
        val currentActive = uiState.value.activePeriod
        if (currentActive != null && currentActive.id != period.id) {
            sessionState.update {
                it.copy(pendingPeriodActivation = PeriodActivationRequest(period, currentActive))
            }
        } else {
            confirmActivatePeriod(period.id)
        }
    }

    fun cancelPeriodActivation() {
        sessionState.update { it.copy(pendingPeriodActivation = null) }
    }

    fun confirmActivatePeriod(
        periodId: Long,
        previousActiveTargetStatus: AcademicPeriodStatus = AcademicPeriodStatus.FINISHED
    ) {
        val pendingTarget = sessionState.value.pendingPeriodActivation?.targetPeriod
        sessionState.update { it.copy(pendingPeriodActivation = null) }
        viewModelScope.launch {
            if (periodId == 0L && pendingTarget != null) {
                repository.createAcademicPeriod(
                    name = pendingTarget.name,
                    year = pendingTarget.year,
                    startDate = pendingTarget.startDate,
                    endDate = pendingTarget.endDate,
                    status = AcademicPeriodStatus.ACTIVE,
                    replaceActiveStatus = previousActiveTargetStatus
                )
                    .onSuccess {
                        showFeedback("Período «${pendingTarget.name}» creado y activado", isError = false)
                    }
                    .onFailure { error ->
                        showFeedback(error.message ?: "No se pudo crear el período.", isError = true)
                    }
            } else {
                repository.activatePeriod(periodId, previousActiveTargetStatus)
                    .onSuccess {
                        showFeedback("Período activo actualizado", isError = false)
                    }
                    .onFailure { error ->
                        showFeedback(error.message ?: "No se pudo activar el período.", isError = true)
                    }
            }
        }
    }

    fun setPeriodStatus(periodId: Long, status: AcademicPeriodStatus) {
        viewModelScope.launch {
            repository.setPeriodStatus(periodId, status)
                .onSuccess {
                    showFeedback("Estado cambiado a ${status.label}", isError = false)
                }
                .onFailure { error ->
                    showFeedback(error.message ?: "No se pudo cambiar el estado.", isError = true)
                }
        }
    }

    suspend fun getPeriodDeleteStats(periodId: Long): PeriodDeleteStats =
        repository.getPeriodDeleteStatsOnce(periodId)

    fun deletePeriodKeepingSubjects(periodId: Long) {
        viewModelScope.launch {
            repository.deletePeriodKeepingSubjects(periodId)
            if (sessionState.value.statsScopeFilter == StatsScopeFilter.Period(periodId)) {
                sessionState.update { it.copy(statsScopeFilter = StatsScopeFilter.All) }
            }
            showFeedback("Período eliminado. Sus materias se conservaron.", isError = false)
        }
    }

    fun deletePeriodWithSubjects(periodId: Long) {
        viewModelScope.launch {
            val deletedSubjectIds = repository.deletePeriodWithSubjects(periodId).toSet()
            sessionState.update { state ->
                val clearUndo = state.undoSnapshot?.sessionSubjectFilter in deletedSubjectIds
                val clearStats = state.statsScopeFilter == StatsScopeFilter.Period(periodId) ||
                    (state.statsScopeFilter is StatsScopeFilter.Subject &&
                        state.statsScopeFilter.subjectId in deletedSubjectIds)
                state.copy(
                    homeSubjectFilter = if (state.homeSubjectFilter in deletedSubjectIds) SubjectFilter.ALL else state.homeSubjectFilter,
                    reviewSubjectFilter = if (state.reviewSubjectFilter in deletedSubjectIds) SubjectFilter.ALL else state.reviewSubjectFilter,
                    feynmanSubjectFilter = if (state.feynmanSubjectFilter in deletedSubjectIds) SubjectFilter.ALL else state.feynmanSubjectFilter,
                    subjectBackStack = state.subjectBackStack.filterNot { it.subjectId in deletedSubjectIds },
                    statsScopeFilter = if (clearStats) StatsScopeFilter.All else state.statsScopeFilter,
                    undoSnapshot = if (clearUndo) null else state.undoSnapshot
                )
            }
            showFeedback("Período y sus materias eliminados. Mazos y temas pasaron a Sin materia.", isError = false)
        }
    }

    // --- Curricular Relations & Personal Study Links ---
    fun addPrerequisite(sourceSubjectId: Long, targetSubjectId: Long, note: String?) {
        viewModelScope.launch {
            repository.addPrerequisite(sourceSubjectId, targetSubjectId, note)
                .onSuccess {
                    showFeedback("Prerrequisito añadido", isError = false)
                }
                .onFailure { error ->
                    showFeedback(error.message ?: "No se pudo añadir el prerrequisito.", isError = true)
                }
        }
    }

    fun addCorequisite(subjectAId: Long, subjectBId: Long, note: String?) {
        viewModelScope.launch {
            repository.addCorequisite(subjectAId, subjectBId, note)
                .onSuccess {
                    showFeedback("Correquisito añadido", isError = false)
                }
                .onFailure { error ->
                    showFeedback(error.message ?: "No se pudo añadir el correquisito.", isError = true)
                }
        }
    }

    fun deleteCurriculumRelation(relationId: Long) {
        viewModelScope.launch {
            repository.deleteCurriculumRelation(relationId)
            showFeedback("Relación eliminada (materias intactas)", isError = false)
        }
    }

    fun addStudyLink(subjectAId: Long, subjectBId: Long, label: String?) {
        viewModelScope.launch {
            repository.addStudyLink(subjectAId, subjectBId, label)
                .onSuccess {
                    showFeedback("Enlace personal creado", isError = false)
                }
                .onFailure { error ->
                    showFeedback(error.message ?: "No se pudo crear el enlace.", isError = true)
                }
        }
    }

    fun setStudyLinkActive(linkId: Long, isActive: Boolean) {
        viewModelScope.launch {
            repository.setStudyLinkActive(linkId, isActive)
            showFeedback(if (isActive) "Enlace reactivado" else "Enlace marcado como histórico", isError = false)
        }
    }

    fun deleteStudyLink(linkId: Long) {
        viewModelScope.launch {
            repository.deleteStudyLink(linkId)
            showFeedback("Enlace eliminado (contenidos intactos)", isError = false)
        }
    }

    // --- Subjects CRUD & Filters ---
    fun setHomeSubjectFilter(filterId: Long) {
        sessionState.update { it.copy(homeSubjectFilter = filterId) }
    }

    fun setReviewSubjectFilter(filterId: Long) {
        sessionState.update {
            it.copy(
                reviewSubjectFilter = filterId,
                selectedReviewDeckId = null,
                practiceAllMode = false,
                practiceAllRemainingIds = emptyList(),
                reviewSessionTotal = 0,
                reviewSessionCompleted = 0,
                isCardFlipped = false,
                undoSnapshot = null
            )
        }
    }

    fun setFeynmanSubjectFilter(filterId: Long) {
        sessionState.update { it.copy(feynmanSubjectFilter = filterId) }
    }

    fun setShowSubjectsDialog(show: Boolean) {
        sessionState.update { it.copy(showSubjectsDialog = show) }
    }

    /** Creates a subject inside the active period (if one exists) — never merges across periods. */
    fun createSubject(name: String) {
        createSubjectWithDetails(
            name = name,
            code = null,
            description = null,
            periodId = uiState.value.activePeriod?.id,
            status = SubjectStatus.IN_PROGRESS
        )
    }

    fun createSubjectWithDetails(
        name: String,
        code: String?,
        description: String?,
        periodId: Long?,
        status: SubjectStatus
    ) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            showFeedback("Escribe un nombre para la materia.", isError = true)
            return
        }
        // Only reject duplicates within the SAME period!
        val duplicateInSamePeriod = uiState.value.subjects.any {
            it.periodId == periodId && it.name.equals(clean, ignoreCase = true)
        }
        if (duplicateInSamePeriod) {
            showFeedback("Ya existe «$clean» en ese mismo período.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.createSubjectInSpecificPeriod(clean, code, description, periodId, status)
            showFeedback("Materia «$clean» creada", isError = false)
        }
    }

    fun updateSubjectDetails(
        subject: SubjectEntity,
        name: String,
        code: String?,
        description: String?,
        periodId: Long?,
        status: SubjectStatus
    ) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            showFeedback("El nombre no puede estar vacío.", isError = true)
            return
        }
        val duplicateInSamePeriod = uiState.value.subjects.any {
            it.id != subject.id && it.periodId == periodId && it.name.equals(clean, ignoreCase = true)
        }
        if (duplicateInSamePeriod) {
            showFeedback("Ya existe otra materia «$clean» en ese mismo período.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.updateSubject(subject, clean, code, description, periodId, status)
            showFeedback("Materia «$clean» actualizada", isError = false)
        }
    }

    fun renameSubject(subject: SubjectEntity, newName: String) {
        updateSubjectDetails(
            subject = subject,
            name = newName,
            code = subject.code,
            description = subject.description,
            periodId = subject.periodId,
            status = subject.subjectStatus()
        )
    }

    fun deleteSubject(subjectId: Long) {
        viewModelScope.launch {
            repository.deleteSubject(subjectId)
            sessionState.update { state ->
                val clearUndo = state.undoSnapshot?.sessionSubjectFilter == subjectId
                state.copy(
                    homeSubjectFilter = if (state.homeSubjectFilter == subjectId) SubjectFilter.ALL else state.homeSubjectFilter,
                    reviewSubjectFilter = if (state.reviewSubjectFilter == subjectId) SubjectFilter.ALL else state.reviewSubjectFilter,
                    feynmanSubjectFilter = if (state.feynmanSubjectFilter == subjectId) SubjectFilter.ALL else state.feynmanSubjectFilter,
                    subjectBackStack = state.subjectBackStack.filterNot { it.subjectId == subjectId },
                    statsScopeFilter = if (state.statsScopeFilter == StatsScopeFilter.Subject(subjectId)) StatsScopeFilter.All else state.statsScopeFilter,
                    undoSnapshot = if (clearUndo) null else state.undoSnapshot
                )
            }
            showFeedback("Materia eliminada. Sus elementos pasaron a Sin materia.", isError = false)
        }
    }

    fun assignDeckSubject(deckId: Long, subjectId: Long?) {
        viewModelScope.launch {
            repository.assignDeckSubject(deckId, subjectId)
            sessionState.update { state ->
                val affectsUndo = state.undoSnapshot?.previousCard?.deckId == deckId
                if (affectsUndo) state.copy(undoSnapshot = null) else state
            }
            showFeedback("Materia del mazo actualizada", isError = false)
        }
    }

    fun assignTopicSubject(topicId: Long, subjectId: Long?) {
        viewModelScope.launch {
            repository.assignTopicSubject(topicId, subjectId)
            showFeedback("Materia del tema actualizada", isError = false)
        }
    }

    // --- Review ---
    fun startReviewForDeck(deckId: Long?) {
        val deckSubjectFilter = if (deckId != null) {
            SubjectFilter.ALL
        } else {
            sessionState.value.reviewSubjectFilter
        }
        sessionState.update {
            it.copy(
                currentTab = AppTab.REVIEW,
                activeDeckDetailId = null,
                isGlobalSearchOpen = false,
                isStatsOpen = false,
                isPeriodsManagerOpen = false,
                isArchiveOpen = false,
                subjectBackStack = emptyList(),
                reviewSubjectFilter = deckSubjectFilter,
                selectedReviewDeckId = deckId,
                practiceAllMode = false,
                practiceAllRemainingIds = emptyList(),
                reviewSessionTotal = 0,
                reviewSessionCompleted = 0,
                isCardFlipped = false,
                undoSnapshot = null,
                nowMillis = clock()
            )
        }
    }

    /**
     * Global "Repasar todas igual" entry point from Home when 0 cards are due today.
     * Always resets review filters so every available card in the database is included.
     */
    fun startPracticeAllGlobal() {
        val allIds = uiState.value.flashcards
            .sortedWith(compareBy<FlashcardEntity> { it.box }.thenBy { it.nextReviewAt })
            .map { it.id }
        sessionState.update {
            it.copy(
                currentTab = AppTab.REVIEW,
                isStatsOpen = false,
                isPeriodsManagerOpen = false,
                isArchiveOpen = false,
                subjectBackStack = emptyList(),
                reviewSubjectFilter = SubjectFilter.ALL,
                selectedReviewDeckId = null,
                practiceAllMode = true,
                practiceAllRemainingIds = allIds,
                reviewSessionTotal = allIds.size,
                reviewSessionCompleted = 0,
                isCardFlipped = false,
                undoSnapshot = null,
                nowMillis = clock()
            )
        }
    }

    fun startPracticeAllInCurrentDeck() {
        val current = uiState.value
        val validDeckIds = current.filteredReviewDecks.map { it.id }.toSet()
        val candidates = if (current.selectedReviewDeckId != null) {
            current.flashcards.filter { it.deckId == current.selectedReviewDeckId }
        } else {
            current.flashcards.filter { it.deckId in validDeckIds }
        }
        val ids = candidates
            .sortedWith(compareBy<FlashcardEntity> { it.box }.thenBy { it.nextReviewAt })
            .map { it.id }
        sessionState.update {
            it.copy(
                practiceAllMode = true,
                practiceAllRemainingIds = ids,
                reviewSessionTotal = ids.size,
                reviewSessionCompleted = 0,
                isCardFlipped = false,
                undoSnapshot = null,
                nowMillis = clock()
            )
        }
    }

    fun flipCurrentCard() {
        sessionState.update { it.copy(isCardFlipped = !it.isCardFlipped) }
    }

    fun answerCurrentCard(knewIt: Boolean) {
        if (isAnsweringCard) return
        val current = uiState.value
        if (!current.isCardFlipped) return
        val cardId = current.currentReviewCardId ?: return
        val card = current.flashcards.firstOrNull { it.id == cardId } ?: return
        val preState = sessionState.value
        val now = clock()

        val baseSnapshot = UndoReviewSnapshot(
            previousCard = card,
            reviewLogId = null,
            sessionSubjectFilter = preState.reviewSubjectFilter,
            sessionDeckId = current.selectedReviewDeckId,
            previousPracticeAllMode = preState.practiceAllMode,
            previousPracticeAllRemainingIds = preState.practiceAllRemainingIds,
            previousSessionCompleted = preState.reviewSessionCompleted,
            previousSessionTotal = preState.reviewSessionTotal
        )

        isAnsweringCard = true
        sessionState.update { it.copy(isCardFlipped = false) }
        viewModelScope.launch {
            try {
                val result = repository.answerFlashcardWithLog(card, knewIt, now)
                val updated = result.updatedCard
                val snapshot = baseSnapshot.copy(reviewLogId = result.reviewLogId)
                val feedback = if (knewIt) {
                    "Guardada en ${SpacedRepetition.fullLabelForBox(updated.box)}"
                } else {
                    "Vuelve a Caja 1 · Diario"
                }
                sessionState.update { state ->
                    val remaining = if (state.practiceAllMode) {
                        state.practiceAllRemainingIds.filterNot { it == cardId }
                    } else {
                        state.practiceAllRemainingIds
                    }
                    state.copy(
                        practiceAllRemainingIds = remaining,
                        reviewSessionCompleted = state.reviewSessionCompleted + 1,
                        isCardFlipped = false,
                        undoSnapshot = snapshot,
                        nowMillis = now,
                        feedbackMessage = feedback,
                        isFeedbackError = false
                    )
                }
            } finally {
                isAnsweringCard = false
            }
        }
    }

    fun undoLastReviewAnswer() {
        if (isUndoingReview || isAnsweringCard) return
        val current = uiState.value
        val snapshot = sessionState.value.undoSnapshot ?: return
        val sameSession = snapshot.sessionSubjectFilter == current.reviewSubjectFilter &&
            snapshot.sessionDeckId == current.selectedReviewDeckId
        val cardStillExists = current.flashcards.any { it.id == snapshot.previousCard.id }

        if (!sameSession || !cardStillExists) {
            sessionState.update { it.copy(undoSnapshot = null) }
            showFeedback("No hay una respuesta reciente en esta sesión para deshacer.", isError = true)
            return
        }

        isUndoingReview = true
        viewModelScope.launch {
            try {
                repository.restoreFlashcard(snapshot.previousCard, snapshot.reviewLogId)
                sessionState.update { state ->
                    state.copy(
                        practiceAllMode = snapshot.previousPracticeAllMode,
                        practiceAllRemainingIds = snapshot.previousPracticeAllRemainingIds,
                        reviewSessionCompleted = snapshot.previousSessionCompleted,
                        reviewSessionTotal = snapshot.previousSessionTotal,
                        isCardFlipped = false,
                        undoSnapshot = null,
                        nowMillis = clock(),
                        feedbackMessage = "Respuesta deshecha",
                        isFeedbackError = false
                    )
                }
            } finally {
                isUndoingReview = false
            }
        }
    }

    // --- Feynman Flow ---
    fun chooseFeynmanTopic(topic: FeynmanTopicEntity) {
        sessionState.update {
            it.copy(
                currentTab = AppTab.FEYNMAN,
                activeDeckDetailId = null,
                isGlobalSearchOpen = false,
                isStatsOpen = false,
                isPeriodsManagerOpen = false,
                isArchiveOpen = false,
                subjectBackStack = emptyList(),
                selectedTopicId = topic.id,
                feynmanStep = FeynmanStep.EXPLAIN,
                feynmanDraftExplanation = topic.lastExplanation,
                feynmanCoveredPoints = emptySet()
            )
        }
    }

    fun updateFeynmanExplanation(text: String) {
        sessionState.update { it.copy(feynmanDraftExplanation = text) }
    }

    fun goToFeynmanCompare() {
        val state = uiState.value
        val topic = state.topics.firstOrNull { it.id == state.selectedTopicId } ?: return
        val explanation = state.feynmanDraftExplanation
        val now = clock()
        viewModelScope.launch {
            runCatching {
                repository.updateFeynmanExplanation(topic, explanation, now)
            }.onSuccess {
                sessionState.update {
                    it.copy(
                        feynmanStep = FeynmanStep.COMPARE,
                        feynmanCoveredPoints = emptySet(),
                        nowMillis = now
                    )
                }
            }.onFailure { error ->
                showFeedback(
                    error.message ?: "No se pudo guardar tu explicación Feynman.",
                    isError = true
                )
            }
        }
    }

    fun backToFeynmanStep(step: FeynmanStep) {
        sessionState.update { it.copy(feynmanStep = step) }
    }

    fun toggleFeynmanPointCovered(index: Int) {
        sessionState.update { state ->
            val next = if (index in state.feynmanCoveredPoints) {
                state.feynmanCoveredPoints - index
            } else {
                state.feynmanCoveredPoints + index
            }
            state.copy(feynmanCoveredPoints = next)
        }
    }

    fun convertMissingPointsToFlashcards(targetDeckId: Long?) {
        val state = uiState.value
        val topic = state.topics.firstOrNull { it.id == state.selectedTopicId } ?: return
        val points = topic.keyPointsList()
        val missing = points.filterIndexed { index, _ -> index !in state.feynmanCoveredPoints }
        if (missing.isEmpty()) {
            showFeedback("¡Ya dominaste todos los puntos clave!", isError = false)
            return
        }

        viewModelScope.launch {
            val count = repository.convertMissingPointsToFlashcards(topic, missing, targetDeckId)
            val plural = if (count == 1) "flashcard creada" else "flashcards creadas"
            sessionState.update {
                it.copy(
                    feynmanStep = FeynmanStep.CHOOSE,
                    selectedTopicId = null,
                    feynmanDraftExplanation = "",
                    feynmanCoveredPoints = emptySet(),
                    nowMillis = clock(),
                    feedbackMessage = "$count $plural para repasar hoy",
                    isFeedbackError = false
                )
            }
        }
    }

    // --- Create & Delete ---
    fun createDeck(name: String, description: String, colorIndex: Int, subjectId: Long?) {
        if (name.isBlank()) {
            showFeedback("Escribe un nombre para el mazo.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.createDeck(name, description, colorIndex, subjectId)
            showFeedback("Mazo «${name.trim()}» creado", isError = false)
        }
    }

    fun updateDeckDetails(
        deckId: Long,
        name: String,
        description: String,
        colorIndex: Int,
        subjectId: Long?
    ) {
        if (name.isBlank()) {
            showFeedback("Escribe un nombre para el mazo.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.updateDeckDetails(deckId, name, description, colorIndex, subjectId)
            sessionState.update { state ->
                val affectsUndo = state.undoSnapshot?.previousCard?.deckId == deckId
                if (affectsUndo) state.copy(undoSnapshot = null) else state
            }
            showFeedback("Mazo «${name.trim()}» actualizado", isError = false)
        }
    }

    /** Safe delete: succeeds only if the deck contains no flashcards. */
    fun deleteDeckIfEmpty(deckId: Long, onNotEmpty: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val cardCount = repository.countCardsInDeckOnce(deckId)
            if (cardCount > 0) {
                onNotEmpty(cardCount)
                return@launch
            }
            val deleted = repository.deleteDeckIfEmpty(deckId)
            if (deleted) {
                onDeckRemovedFromSession(deckId, "Mazo vacío eliminado")
            }
        }
    }

    /** Moves all cards (preserving SR progress) & linked topics to targetDeckId, then deletes sourceDeckId. */
    fun reassignCardsAndDeleteDeck(sourceDeckId: Long, targetDeckId: Long) {
        if (sourceDeckId == targetDeckId) {
            showFeedback("Elige un mazo destino diferente.", isError = true)
            return
        }
        viewModelScope.launch {
            runCatching {
                repository.reassignCardsAndDeleteDeck(sourceDeckId, targetDeckId)
            }.onSuccess {
                onDeckRemovedFromSession(
                    deckId = sourceDeckId,
                    message = "Tarjetas movidas (progreso conservado) y mazo eliminado"
                )
            }.onFailure { error ->
                showFeedback(error.message ?: "No se pudieron reasignar las tarjetas.", isError = true)
            }
        }
    }

    /** Explicitly deletes a deck AND its flashcards (linked Feynman topics become "Sin mazo"). */
    fun deleteDeckWithCards(deckId: Long) {
        viewModelScope.launch {
            repository.deleteDeckWithCards(deckId)
            onDeckRemovedFromSession(deckId, "Mazo y sus tarjetas eliminados")
        }
    }

    fun deleteDeck(deckId: Long) = deleteDeckWithCards(deckId)

    private fun onDeckRemovedFromSession(deckId: Long, message: String) {
        sessionState.update { state ->
            val clearUndo = state.undoSnapshot?.previousCard?.deckId == deckId ||
                state.undoSnapshot?.sessionDeckId == deckId
            state.copy(
                selectedReviewDeckId = if (state.selectedReviewDeckId == deckId) null else state.selectedReviewDeckId,
                activeDeckDetailId = if (state.activeDeckDetailId == deckId) null else state.activeDeckDetailId,
                pendingOpenCardId = if (state.activeDeckDetailId == deckId) null else state.pendingOpenCardId,
                undoSnapshot = if (clearUndo) null else state.undoSnapshot,
                nowMillis = clock(),
                feedbackMessage = message,
                isFeedbackError = false
            )
        }
    }

    fun createFlashcard(deckId: Long?, front: String, back: String) {
        if (deckId == null) {
            showFeedback("Primero crea o elige un mazo.", isError = true)
            return
        }
        if (front.isBlank() || back.isBlank()) {
            showFeedback("Completa la pregunta y la respuesta.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.createFlashcard(deckId, front, back)
            sessionState.update { it.copy(nowMillis = clock()) }
            showFeedback("Tarjeta añadida a Caja 1 · Diario", isError = false)
        }
    }

    /** Edits question/answer/deck without touching spaced-repetition progress fields. */
    fun updateFlashcardContent(cardId: Long, deckId: Long?, front: String, back: String) {
        if (deckId == null) {
            showFeedback("Elige un mazo para la tarjeta.", isError = true)
            return
        }
        if (front.isBlank() || back.isBlank()) {
            showFeedback("Completa la pregunta y la respuesta.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.updateFlashcardContent(cardId, deckId, front, back)
            sessionState.update { state ->
                val clearUndo = state.undoSnapshot?.previousCard?.id == cardId
                if (clearUndo) state.copy(undoSnapshot = null, nowMillis = clock())
                else state.copy(nowMillis = clock())
            }
            showFeedback("Tarjeta actualizada (progreso conservado)", isError = false)
        }
    }

    fun deleteFlashcard(cardId: Long) {
        viewModelScope.launch {
            repository.deleteFlashcard(cardId)
            sessionState.update { state ->
                val clearUndo = state.undoSnapshot?.previousCard?.id == cardId
                val updatedRemaining = state.practiceAllRemainingIds.filterNot { it == cardId }
                state.copy(
                    practiceAllRemainingIds = updatedRemaining,
                    undoSnapshot = if (clearUndo) null else state.undoSnapshot,
                    nowMillis = clock(),
                    feedbackMessage = "Tarjeta eliminada",
                    isFeedbackError = false
                )
            }
        }
    }

    fun importQuickFlashcards(deckId: Long?, pairs: List<Pair<String, String>>) {
        if (deckId == null) {
            showFeedback("Elige un mazo destino.", isError = true)
            return
        }
        if (pairs.isEmpty()) {
            showFeedback("No hay tarjetas válidas para importar.", isError = true)
            return
        }
        viewModelScope.launch {
            val count = repository.insertBatchFlashcards(deckId, pairs)
            val label = if (count == 1) "tarjeta importada" else "tarjetas importadas"
            sessionState.update { it.copy(nowMillis = clock()) }
            showFeedback("$count $label en Caja 1 · Diario", isError = false)
        }
    }

    fun createFeynmanTopic(title: String, deckId: Long?, subjectId: Long?, rawPoints: String) {
        val points = rawPoints.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (title.isBlank()) {
            showFeedback("Escribe el título del tema.", isError = true)
            return
        }
        if (points.isEmpty()) {
            showFeedback("Añade al menos un punto clave (uno por línea).", isError = true)
            return
        }
        viewModelScope.launch {
            repository.createFeynmanTopic(title, deckId, subjectId, points)
            showFeedback("Tema «${title.trim()}» guardado (${points.size} puntos)", isError = false)
        }
    }

    /** Updates topic title, deck (nullable = "Sin mazo"), subject, and key points without erasing lastExplanation. */
    fun updateFeynmanTopicDetails(
        topicId: Long,
        title: String,
        deckId: Long?,
        subjectId: Long?,
        rawPoints: String
    ) {
        val points = rawPoints.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (title.isBlank()) {
            showFeedback("Escribe el título del tema.", isError = true)
            return
        }
        if (points.isEmpty()) {
            showFeedback("Añade al menos un punto clave (uno por línea).", isError = true)
            return
        }
        viewModelScope.launch {
            repository.updateFeynmanTopicDetails(topicId, title, deckId, subjectId, points)
            showFeedback("Tema «${title.trim()}» actualizado", isError = false)
        }
    }

    fun deleteFeynmanTopic(topicId: Long) {
        viewModelScope.launch {
            repository.deleteFeynmanTopic(topicId)
            sessionState.update {
                var next = it
                if (next.selectedTopicId == topicId) {
                    next = next.copy(
                        selectedTopicId = null,
                        feynmanStep = FeynmanStep.CHOOSE,
                        feynmanDraftExplanation = "",
                        feynmanCoveredPoints = emptySet()
                    )
                }
                if (next.activeFeynmanHistoryTopicId == topicId) {
                    next = next.copy(activeFeynmanHistoryTopicId = null)
                }
                next
            }
            showFeedback("Tema eliminado", isError = false)
        }
    }

    // --- Backup JSON (Safe two-step import with preview & confirmation) ---
    fun setShowBackupDialog(show: Boolean) {
        sessionState.update { it.copy(showBackupDialog = show) }
    }

    fun prepareExportJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.Default) { repository.exportBackupJson() } }
                .onSuccess { json ->
                    _pendingExportReady.value = json
                    onReady(json)
                }
                .onFailure {
                    showFeedback("No se pudo generar el archivo JSON.", isError = true)
                }
        }
    }

    fun consumePendingExport(): String? {
        val value = _pendingExportReady.value
        _pendingExportReady.value = null
        return value
    }

    fun notifyExportSuccess() {
        val now = clock()
        backupPrefs.recordExportNow(now)
        sessionState.update {
            it.copy(
                lastExportedAt = now,
                nowMillis = now,
                showBackupDialog = false,
                feedbackMessage = "Copia JSON exportada correctamente",
                isFeedbackError = false
            )
        }
    }

    /**
     * Step 1 of safe import: parses and validates JSON strictly without touching Room.
     * On success, stages payload and opens BackupImportConfirmDialog with summary.
     */
    fun stageImportBackupJson(jsonString: String) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.Default) {
                BackupSerializer.parseAndValidate(jsonString)
            }
            parsed.onSuccess { payload ->
                val summary = BackupSummary(
                    version = payload.version,
                    subjectsCount = payload.subjects.size,
                    decksCount = payload.decks.size,
                    flashcardsCount = payload.flashcards.size,
                    topicsCount = payload.feynmanTopics.size,
                    hasSubjectsSection = payload.hasSubjectsSection,
                    reviewLogsCount = payload.reviewLogs.size,
                    explanationLogsCount = payload.feynmanExplanationLogs.size,
                    hasHistorySection = payload.hasHistorySection,
                    academicPeriodsCount = payload.academicPeriods.size,
                    curriculumRelationsCount = payload.curriculumRelations.size,
                    studyLinksCount = payload.studyLinks.size,
                    hasAcademicSection = payload.hasAcademicSection
                )
                sessionState.update {
                    it.copy(
                        showBackupDialog = false,
                        pendingBackupImport = PendingBackupImport(payload, summary)
                    )
                }
            }.onFailure { error ->
                showFeedback(
                    error.message ?: "El archivo JSON no tiene un formato válido.",
                    isError = true
                )
            }
        }
    }

    /** Step 2 of safe import: user confirmed replacement in the summary dialog. */
    fun confirmPendingImport() {
        if (isApplyingBackup) return
        val pending = sessionState.value.pendingBackupImport ?: return
        isApplyingBackup = true
        sessionState.update { it.copy(pendingBackupImport = null) }
        viewModelScope.launch {
            try {
                runCatching { repository.applyBackupPayload(pending.payload) }
                    .onSuccess { summary ->
                        sessionState.update {
                            it.copy(
                                pendingBackupImport = null,
                                showBackupDialog = false,
                                homeSubjectFilter = SubjectFilter.ALL,
                                reviewSubjectFilter = SubjectFilter.ALL,
                                feynmanSubjectFilter = SubjectFilter.ALL,
                                statsScopeFilter = StatsScopeFilter.All,
                                selectedReviewDeckId = null,
                                practiceAllMode = false,
                                practiceAllRemainingIds = emptyList(),
                                reviewSessionTotal = 0,
                                reviewSessionCompleted = 0,
                                isCardFlipped = false,
                                undoSnapshot = null,
                                feynmanStep = FeynmanStep.CHOOSE,
                                selectedTopicId = null,
                                activeFeynmanHistoryTopicId = null,
                                subjectBackStack = emptyList(),
                                activeDeckDetailId = null,
                                isPeriodsManagerOpen = false,
                                isArchiveOpen = false,
                                feynmanDraftExplanation = "",
                                feynmanCoveredPoints = emptySet(),
                                nowMillis = clock(),
                                feedbackMessage = "Importado (v${summary.version}): ${summary.decksCount} mazos, ${summary.flashcardsCount} tarjetas y ${summary.topicsCount} temas",
                                isFeedbackError = false
                            )
                        }
                    }
                    .onFailure { error ->
                        showFeedback(
                            error.message ?: "No se pudieron guardar los datos importados.",
                            isError = true
                        )
                    }
            } finally {
                isApplyingBackup = false
            }
        }
    }

    fun cancelPendingImport() {
        sessionState.update { it.copy(pendingBackupImport = null) }
    }

    fun showFeedback(message: String, isError: Boolean) {
        sessionState.update {
            it.copy(feedbackMessage = message, isFeedbackError = isError)
        }
    }

    fun clearFeedback() {
        sessionState.update { it.copy(feedbackMessage = null) }
    }
}

class StudyViewModelFactory(
    private val repository: StudyRepository,
    private val backupPrefs: BackupPrefs
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StudyViewModel::class.java)) {
            return StudyViewModel(repository, backupPrefs) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
