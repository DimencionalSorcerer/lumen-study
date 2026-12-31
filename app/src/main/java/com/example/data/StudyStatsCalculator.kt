package com.example.data

import java.util.Calendar
import java.util.TimeZone

/** Scope filter for academic statistics (overall, by period, or by subject). */
sealed interface StatsScopeFilter {
    data object All : StatsScopeFilter
    data class Period(val periodId: Long) : StatsScopeFilter
    data class Subject(val subjectId: Long) : StatsScopeFilter
}

/** Daily study activity bucket using local calendar days (DST-safe). */
data class DailyActivityBucket(
    val dayKey: Long, // Local start-of-day epoch millis
    val dayLabel: String, // e.g., "L", "M", "X", "J", "V", "S", "D"
    val dayOfMonth: Int,
    val reviewsCount: Int,
    val correctCount: Int,
    val explanationsCount: Int
) {
    val totalActivity: Int get() = reviewsCount + explanationsCount
    val hasActivity: Boolean get() = totalActivity > 0
}

/** Summary of progress for a single academic period. */
data class PeriodProgressStats(
    val period: AcademicPeriodEntity,
    val subjectCount: Int,
    val deckCount: Int,
    val cardCount: Int,
    val topicCount: Int,
    val reviewCount: Int,
    val accuracyPercent: Int?
)

/** Progress breakdown for a single subject (or "Sin materia"). */
data class SubjectProgressStats(
    val subjectId: Long?, // null = "Sin materia"
    val subjectName: String,
    val deckCount: Int,
    val cardCount: Int,
    val box1Count: Int,
    val box2Count: Int,
    val box3Count: Int,
    val topicCount: Int,
    val reviewCount: Int,
    val correctCount: Int,
    val accuracyPercent: Int?, // null when reviewCount == 0
    val lastActivityAt: Long?,
    val periodId: Long? = null,
    val periodName: String? = null
)

/** Card flagged for attention strictly from recorded incorrect answers and Box 1 status. */
data class AttentionCardSummary(
    val card: FlashcardEntity,
    val deckName: String,
    val incorrectReviews: Int,
    val totalReviews: Int
)

/** Summary row for a Feynman topic's explanation evolution. */
data class FeynmanTopicHistorySummary(
    val topic: FeynmanTopicEntity,
    val subjectName: String,
    val deckName: String?,
    val versionsCount: Int,
    val lastExplanationAt: Long?,
    val hasUnsavedLegacyOnly: Boolean
)

/** Recent review event enriched with readable labels for the Stats activity feed. */
data class RecentReviewItem(
    val log: ReviewLogEntity,
    val cardFront: String?, // null when card was later deleted
    val subjectName: String
)

/** Complete snapshot of Lumen's offline study progress — zero invented metrics. */
data class StudyStatsSnapshot(
    // Scope label
    val scopeLabel: String = "Actividad total acumulada",

    // Activity
    val totalReviews: Int = 0,
    val uniqueCardsReviewed: Int = 0,
    val reviewsFromDeletedCards: Int = 0,
    val correctReviews: Int = 0,
    val incorrectReviews: Int = 0,
    val accuracyPercent: Int? = null,

    // Knowledge
    val totalCards: Int = 0,
    val box1Count: Int = 0,
    val box2Count: Int = 0,
    val box3Count: Int = 0,
    val dueCardsCount: Int = 0,
    val totalTopics: Int = 0,
    val totalExplanations: Int = 0,

    // Consistency
    val activeDaysCount: Int = 0,
    val last7Days: List<DailyActivityBucket> = emptyList(),
    val last30Days: List<DailyActivityBucket> = emptyList(),
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,

    // Breakdowns
    val periodStats: List<PeriodProgressStats> = emptyList(),
    val subjectStats: List<SubjectProgressStats> = emptyList(),
    val recentReviews: List<RecentReviewItem> = emptyList(),
    val attentionCards: List<AttentionCardSummary> = emptyList(),
    val feynmanHistory: List<FeynmanTopicHistorySummary> = emptyList()
)

object StudyStatsCalculator {

    fun calculate(
        subjects: List<SubjectEntity>,
        decks: List<DeckEntity>,
        cards: List<FlashcardEntity>,
        topics: List<FeynmanTopicEntity>,
        reviewLogs: List<ReviewLogEntity>,
        explanationLogs: List<FeynmanExplanationLogEntity>,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): StudyStatsSnapshot = calculate(
        periods = emptyList(),
        subjects = subjects,
        decks = decks,
        cards = cards,
        topics = topics,
        reviewLogs = reviewLogs,
        explanationLogs = explanationLogs,
        nowMillis = nowMillis,
        timeZone = timeZone,
        scopeFilter = StatsScopeFilter.All
    )

    fun calculate(
        periods: List<AcademicPeriodEntity>,
        subjects: List<SubjectEntity>,
        decks: List<DeckEntity>,
        cards: List<FlashcardEntity>,
        topics: List<FeynmanTopicEntity>,
        reviewLogs: List<ReviewLogEntity>,
        explanationLogs: List<FeynmanExplanationLogEntity>,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        scopeFilter: StatsScopeFilter = StatsScopeFilter.All
    ): StudyStatsSnapshot {
        val periodMap = periods.associateBy { it.id }

        // Always compute period overview cards across all periods for clear historical separation
        val periodStats = periods.map { period ->
            val pSubjects = subjects.filter { it.periodId == period.id }
            val pSubjectIds = pSubjects.map { it.id }.toSet()
            val pDecks = decks.filter { it.subjectId in pSubjectIds }
            val pDeckIds = pDecks.map { it.id }.toSet()
            val pCardsCount = cards.count { it.deckId in pDeckIds }
            val pTopicsCount = topics.count { it.subjectId in pSubjectIds }
            val pLogs = reviewLogs.filter { it.subjectIdAtReview in pSubjectIds }
            val pCorrect = pLogs.count { it.knewIt }
            PeriodProgressStats(
                period = period,
                subjectCount = pSubjects.size,
                deckCount = pDecks.size,
                cardCount = pCardsCount,
                topicCount = pTopicsCount,
                reviewCount = pLogs.size,
                accuracyPercent = if (pLogs.isNotEmpty()) ((pCorrect * 100.0) / pLogs.size).toInt() else null
            )
        }

        // Apply requested scope filter while keeping historical review log snapshots intact
        val scopedSubjects: List<SubjectEntity>
        val scopedDecks: List<DeckEntity>
        val scopedCards: List<FlashcardEntity>
        val scopedTopics: List<FeynmanTopicEntity>
        val scopedReviewLogs: List<ReviewLogEntity>
        val scopedExplanationLogs: List<FeynmanExplanationLogEntity>
        val scopeLabel: String

        when (scopeFilter) {
            StatsScopeFilter.All -> {
                scopedSubjects = subjects
                scopedDecks = decks
                scopedCards = cards
                scopedTopics = topics
                scopedReviewLogs = reviewLogs
                scopedExplanationLogs = explanationLogs
                scopeLabel = "Actividad total acumulada"
            }

            is StatsScopeFilter.Period -> {
                val period = periodMap[scopeFilter.periodId]
                scopedSubjects = subjects.filter { it.periodId == scopeFilter.periodId }
                val allowedSubjectIds = scopedSubjects.map { it.id }.toSet()
                scopedDecks = decks.filter { it.subjectId in allowedSubjectIds }
                val allowedDeckIds = scopedDecks.map { it.id }.toSet()
                scopedCards = cards.filter { it.deckId in allowedDeckIds }
                scopedTopics = topics.filter { it.subjectId in allowedSubjectIds }
                val allowedTopicIds = scopedTopics.map { it.id }.toSet()
                scopedReviewLogs = reviewLogs.filter { it.subjectIdAtReview in allowedSubjectIds }
                scopedExplanationLogs = explanationLogs.filter { it.topicId in allowedTopicIds }
                scopeLabel = period?.let {
                    if (it.periodStatus() == AcademicPeriodStatus.ACTIVE) "Período actual: ${it.name}"
                    else "Período: ${it.name}"
                } ?: "Período académico"
            }

            is StatsScopeFilter.Subject -> {
                val targetSubject = subjects.firstOrNull { it.id == scopeFilter.subjectId }
                scopedSubjects = listOfNotNull(targetSubject)
                scopedDecks = decks.filter { it.subjectId == scopeFilter.subjectId }
                val allowedDeckIds = scopedDecks.map { it.id }.toSet()
                scopedCards = cards.filter { it.deckId in allowedDeckIds }
                scopedTopics = topics.filter { it.subjectId == scopeFilter.subjectId }
                val allowedTopicIds = scopedTopics.map { it.id }.toSet()
                scopedReviewLogs = reviewLogs.filter { it.subjectIdAtReview == scopeFilter.subjectId }
                scopedExplanationLogs = explanationLogs.filter { it.topicId in allowedTopicIds }
                scopeLabel = targetSubject?.let { s ->
                    val pName = s.periodId?.let { periodMap[it]?.name }
                    if (pName != null) "${s.name} · $pName" else s.name
                } ?: "Materia"
            }
        }

        val subjectMap = subjects.associateBy { it.id }
        val deckMap = decks.associateBy { it.id }
        val cardMap = cards.associateBy { it.id }
        val topicMap = scopedTopics.associateBy { it.id }

        // --- A. Activity (strictly from review_logs, never from current Leitner box) ---
        val totalReviews = scopedReviewLogs.size
        val correctReviews = scopedReviewLogs.count { it.knewIt }
        val incorrectReviews = totalReviews - correctReviews
        val accuracyPercent = if (totalReviews > 0) {
            ((correctReviews * 100.0) / totalReviews).toInt()
        } else null
        val uniqueCardsReviewed = scopedReviewLogs.mapNotNull { it.flashcardId }.toSet().size
        val reviewsFromDeletedCards = scopedReviewLogs.count { it.flashcardId == null }

        // --- B. Knowledge (current state of Room tables) ---
        val box1Count = scopedCards.count { it.box == 1 }
        val box2Count = scopedCards.count { it.box == 2 }
        val box3Count = scopedCards.count { it.box == 3 }
        val dueCardsCount = scopedCards.count { SpacedRepetition.isDue(it.nextReviewAt, nowMillis) }

        // --- C. Consistency (local calendar days combining reviews + Feynman explanations) ---
        // Exclude non-positive or future timestamps so corrupt clocks/backups cannot inflate streaks or active days.
        val validTimeReviewLogs = scopedReviewLogs.filter { it.reviewedAt in 1L..nowMillis }
        val validTimeExplanationLogs = scopedExplanationLogs.filter { it.createdAt in 1L..nowMillis }
        val reviewsByDay = validTimeReviewLogs.groupBy { toEpochDayIndex(it.reviewedAt, timeZone) }
        val explanationsByDay = validTimeExplanationLogs.groupBy { toEpochDayIndex(it.createdAt, timeZone) }
        val allActiveDayIndices = (reviewsByDay.keys + explanationsByDay.keys).toSortedSet()
        val todayIndex = toEpochDayIndex(nowMillis, timeZone)

        val currentStreak = computeCurrentStreak(allActiveDayIndices, todayIndex)
        val bestStreak = computeBestStreak(allActiveDayIndices)

        val last7Days = buildDailyBuckets(
            todayMillis = nowMillis,
            dayCount = 7,
            reviewsByDay = reviewsByDay,
            explanationsByDay = explanationsByDay,
            timeZone = timeZone
        )
        val last30Days = buildDailyBuckets(
            todayMillis = nowMillis,
            dayCount = 30,
            reviewsByDay = reviewsByDay,
            explanationsByDay = explanationsByDay,
            timeZone = timeZone
        )

        // --- D. Progress by Subject (current counts + historical snapshot attribution) ---
        val logsBySubjectId = scopedReviewLogs.groupBy { it.subjectIdAtReview }
        val explanationsByTopicId = scopedExplanationLogs.groupBy { it.topicId }
        val explanationTimesBySubjectId = mutableMapOf<Long?, Long>()
        validTimeExplanationLogs.forEach { log ->
            val subjectId = topicMap[log.topicId]?.subjectId
            val prev = explanationTimesBySubjectId[subjectId]
            if (prev == null || log.createdAt > prev) {
                explanationTimesBySubjectId[subjectId] = log.createdAt
            }
        }

        val subjectKeys = linkedSetOf<Long?>()
        scopedSubjects.forEach { subjectKeys.add(it.id) }
        if (scopeFilter == StatsScopeFilter.All) {
            val hasNoSubjectItems = scopedDecks.any { it.subjectId == null } ||
                scopedTopics.any { it.subjectId == null } ||
                scopedReviewLogs.any { it.subjectIdAtReview == null }
            if (hasNoSubjectItems) subjectKeys.add(null)

            val knownSubjectIds = subjects.map { it.id }.toSet()
            val deletedSubjectLogIds = scopedReviewLogs
                .mapNotNull { it.subjectIdAtReview }
                .filter { it !in knownSubjectIds }
                .distinct()
            deletedSubjectLogIds.forEach { subjectKeys.add(it) }
        }

        val subjectStats = subjectKeys.map { sid ->
            val subjectDecks = scopedDecks.filter { it.subjectId == sid }
            val subjectDeckIds = subjectDecks.map { it.id }.toSet()
            val subjectCards = scopedCards.filter { it.deckId in subjectDeckIds }
            val subjectTopics = scopedTopics.filter { it.subjectId == sid }
            val subjectLogs = logsBySubjectId[sid].orEmpty()
            val subjectCorrect = subjectLogs.count { it.knewIt }
            val subjectAccuracy = if (subjectLogs.isNotEmpty()) {
                ((subjectCorrect * 100.0) / subjectLogs.size).toInt()
            } else null

            val lastReviewAt = subjectLogs.filter { it.reviewedAt in 1L..nowMillis }.maxOfOrNull { it.reviewedAt }
            val lastExplanationAt = explanationTimesBySubjectId[sid]
            val lastActivityAt = listOfNotNull(lastReviewAt, lastExplanationAt).maxOrNull()

            val subjectEntity = sid?.let { subjectMap[it] }
            val displayName = when {
                sid == null -> SubjectFilter.NO_SUBJECT_LABEL
                subjectEntity != null -> subjectEntity.name
                else -> {
                    val snapshotName = subjectLogs.firstOrNull { it.subjectNameAtReview.isNotBlank() }?.subjectNameAtReview
                    snapshotName?.let { "$it (eliminada)" } ?: "Materia eliminada"
                }
            }
            val periodName = subjectEntity?.periodId?.let { periodMap[it]?.name }

            SubjectProgressStats(
                subjectId = sid,
                subjectName = displayName,
                deckCount = subjectDecks.size,
                cardCount = subjectCards.size,
                box1Count = subjectCards.count { it.box == 1 },
                box2Count = subjectCards.count { it.box == 2 },
                box3Count = subjectCards.count { it.box == 3 },
                topicCount = subjectTopics.size,
                reviewCount = subjectLogs.size,
                correctCount = subjectCorrect,
                accuracyPercent = subjectAccuracy,
                lastActivityAt = lastActivityAt,
                periodId = subjectEntity?.periodId,
                periodName = periodName
            )
        }.sortedWith(
            compareByDescending<SubjectProgressStats> { it.reviewCount }
                .thenByDescending { it.cardCount }
                .thenBy { it.subjectName.lowercase() }
        )

        // --- E. Recent review feed (capped at 15 items for responsive UI) ---
        val recentReviews = scopedReviewLogs
            .sortedWith(compareByDescending<ReviewLogEntity> { it.reviewedAt }.thenByDescending { it.id })
            .take(15)
            .map { log ->
                val resolvedSubjectName = log.subjectIdAtReview?.let { sid -> subjectMap[sid]?.name }
                    ?: log.subjectNameAtReview.ifBlank { SubjectFilter.NO_SUBJECT_LABEL }
                RecentReviewItem(
                    log = log,
                    cardFront = log.flashcardId?.let { cardMap[it]?.front },
                    subjectName = resolvedSubjectName
                )
            }

        // --- F. Cards needing most attention (Box 1 with at least 1 recorded miss) ---
        val attentionCards = scopedReviewLogs
            .filter { it.flashcardId != null }
            .groupBy { it.flashcardId!! }
            .mapNotNull { (cardId, logs) ->
                val card = cardMap[cardId] ?: return@mapNotNull null
                val misses = logs.count { !it.knewIt }
                if (misses == 0 || card.box > 1) return@mapNotNull null
                AttentionCardSummary(
                    card = card,
                    deckName = deckMap[card.deckId]?.name ?: "Mazo",
                    incorrectReviews = misses,
                    totalReviews = logs.size
                )
            }
            .sortedWith(
                compareByDescending<AttentionCardSummary> { it.incorrectReviews }
                    .thenByDescending { it.totalReviews }
            )
            .take(5)

        // --- G. Feynman history summary ---
        val feynmanHistory = scopedTopics.map { topic ->
            val topicLogs = explanationsByTopicId[topic.id].orEmpty()
            val latestLogAt = topicLogs.filter { it.createdAt in 1L..nowMillis }.maxOfOrNull { it.createdAt }
            FeynmanTopicHistorySummary(
                topic = topic,
                subjectName = topic.subjectId?.let { subjectMap[it]?.name } ?: SubjectFilter.NO_SUBJECT_LABEL,
                deckName = topic.deckId?.let { deckMap[it]?.name },
                versionsCount = topicLogs.size,
                lastExplanationAt = latestLogAt ?: topic.lastReviewedAt,
                hasUnsavedLegacyOnly = topicLogs.isEmpty() && topic.lastExplanation.isNotBlank()
            )
        }.sortedWith(
            compareByDescending<FeynmanTopicHistorySummary> { it.lastExplanationAt ?: 0L }
                .thenByDescending { it.versionsCount }
                .thenByDescending { it.topic.createdAt }
        )

        return StudyStatsSnapshot(
            scopeLabel = scopeLabel,
            totalReviews = totalReviews,
            uniqueCardsReviewed = uniqueCardsReviewed,
            reviewsFromDeletedCards = reviewsFromDeletedCards,
            correctReviews = correctReviews,
            incorrectReviews = incorrectReviews,
            accuracyPercent = accuracyPercent,
            totalCards = scopedCards.size,
            box1Count = box1Count,
            box2Count = box2Count,
            box3Count = box3Count,
            dueCardsCount = dueCardsCount,
            totalTopics = scopedTopics.size,
            totalExplanations = scopedExplanationLogs.size,
            activeDaysCount = allActiveDayIndices.size,
            last7Days = last7Days,
            last30Days = last30Days,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            periodStats = periodStats,
            subjectStats = subjectStats,
            recentReviews = recentReviews,
            attentionCards = attentionCards,
            feynmanHistory = feynmanHistory
        )
    }

    /**
     * Converts a timestamp to a monotonically increasing integer local day index
     * using UTC calendar arithmetic on the local (year, month, day) triple so DST
     * spring/fall transitions never produce duplicate or skipped day indices.
     */
    internal fun toEpochDayIndex(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
        val local = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val utcMidnight = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }
        return Math.floorDiv(utcMidnight.timeInMillis, SpacedRepetition.DAY_MILLIS)
    }

    private fun startOfLocalDayMillis(epochDayIndex: Long, timeZone: TimeZone): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDayIndex * SpacedRepetition.DAY_MILLIS
        }
        return Calendar.getInstance(timeZone).apply {
            clear()
            set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        }.timeInMillis
    }

    private fun buildDailyBuckets(
        todayMillis: Long,
        dayCount: Int,
        reviewsByDay: Map<Long, List<ReviewLogEntity>>,
        explanationsByDay: Map<Long, List<FeynmanExplanationLogEntity>>,
        timeZone: TimeZone
    ): List<DailyActivityBucket> {
        val todayIndex = toEpochDayIndex(todayMillis, timeZone)
        val cal = Calendar.getInstance(timeZone)
        return (dayCount - 1 downTo 0).map { offset ->
            val dayIdx = todayIndex - offset
            val dayStart = startOfLocalDayMillis(dayIdx, timeZone)
            cal.timeInMillis = dayStart
            val dayLogs = reviewsByDay[dayIdx].orEmpty()
            val dayExplanations = explanationsByDay[dayIdx].orEmpty()
            DailyActivityBucket(
                dayKey = dayStart,
                dayLabel = shortSpanishWeekday(cal.get(Calendar.DAY_OF_WEEK)),
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                reviewsCount = dayLogs.size,
                correctCount = dayLogs.count { it.knewIt },
                explanationsCount = dayExplanations.size
            )
        }
    }

    private fun shortSpanishWeekday(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.MONDAY -> "L"
        Calendar.TUESDAY -> "M"
        Calendar.WEDNESDAY -> "X"
        Calendar.THURSDAY -> "J"
        Calendar.FRIDAY -> "V"
        Calendar.SATURDAY -> "S"
        else -> "D"
    }

    internal fun computeCurrentStreak(activeDayIndices: Set<Long>, todayIndex: Long): Int {
        if (activeDayIndices.isEmpty()) return 0
        var cursor = when {
            todayIndex in activeDayIndices -> todayIndex
            (todayIndex - 1) in activeDayIndices -> todayIndex - 1
            else -> return 0
        }
        var streak = 0
        while (cursor in activeDayIndices) {
            streak++
            cursor--
        }
        return streak
    }

    internal fun computeBestStreak(activeDayIndices: Set<Long>): Int {
        if (activeDayIndices.isEmpty()) return 0
        val sorted = activeDayIndices.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1] + 1L) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }
        return best
    }
}
