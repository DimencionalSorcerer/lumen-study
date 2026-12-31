package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONArray

enum class AcademicPeriodStatus(val label: String) {
    PLANNED("Planificado"),
    ACTIVE("Activo"),
    FINISHED("Finalizado"),
    ARCHIVED("Archivado");

    companion object {
        fun fromStorage(raw: String?): AcademicPeriodStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLANNED
    }
}

enum class SubjectStatus(val label: String) {
    IN_PROGRESS("En curso"),
    COMPLETED("Completada"),
    WITHDRAWN("Retirada"),
    ARCHIVED("Archivada");

    companion object {
        fun fromStorage(raw: String?): SubjectStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IN_PROGRESS
    }
}

enum class CurriculumRelationType(val label: String) {
    PREREQUISITE("Prerrequisito"),
    COREQUISITE("Correquisito");

    companion object {
        fun fromStorageOrNull(raw: String?): CurriculumRelationType? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

@Entity(tableName = "academic_periods")
data class AcademicPeriodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    /** Nullable so migrated legacy periods never invent an academic year. */
    val year: Int? = null,
    /** Nullable epoch millis — never fabricated for legacy data. */
    val startDate: Long? = null,
    /** Nullable epoch millis — never fabricated for legacy data. */
    val endDate: Long? = null,
    val status: String = AcademicPeriodStatus.PLANNED.name,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun periodStatus(): AcademicPeriodStatus = AcademicPeriodStatus.fromStorage(status)
}

@Entity(
    tableName = "subjects",
    foreignKeys = [
        ForeignKey(
            entity = AcademicPeriodEntity::class,
            parentColumns = ["id"],
            childColumns = ["periodId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("periodId")]
)
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val code: String? = null,
    val description: String? = null,
    /** Academic period this subject belongs to; same-named subjects in different periods are independent. */
    val periodId: Long? = null,
    val status: String = SubjectStatus.IN_PROGRESS.name
) {
    fun subjectStatus(): SubjectStatus = SubjectStatus.fromStorage(status)
}

/**
 * Curricular relation between two subjects:
 * - PREREQUISITE: directional (sourceSubjectId must be taken before targetSubjectId).
 * - COREQUISITE: symmetric (stored in canonical min/max ID order to prevent duplicates).
 */
@Entity(
    tableName = "curriculum_relations",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceSubjectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["targetSubjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("sourceSubjectId"),
        Index("targetSubjectId"),
        Index(value = ["sourceSubjectId", "targetSubjectId", "relationType"], unique = true)
    ]
)
data class CurriculumRelationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceSubjectId: Long,
    val targetSubjectId: Long,
    val relationType: String,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun type(): CurriculumRelationType =
        CurriculumRelationType.fromStorageOrNull(relationType) ?: CurriculumRelationType.PREREQUISITE
}

/**
 * Symmetric personal study link between two subjects.
 * Always stored in canonical min/max ID order. Links never duplicate decks, cards, or topics.
 */
@Entity(
    tableName = "study_links",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceSubjectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["targetSubjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("sourceSubjectId"),
        Index("targetSubjectId"),
        Index(value = ["sourceSubjectId", "targetSubjectId"], unique = true)
    ]
)
data class StudyLinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceSubjectId: Long,
    val targetSubjectId: Long,
    val label: String? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "decks")
data class DeckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val colorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    /** Null means "Sin materia" (compatible with existing v1 data and backups). */
    val subjectId: Long? = null
)

@Entity(
    tableName = "flashcards",
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deckId")]
)
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val deckId: Long,
    val front: String,
    val back: String,
    /**
     * Spaced repetition box:
     * 1 = Diario (1 día)
     * 2 = Cada 3 días
     * 3 = Semanal (7 días)
     */
    val box: Int = 1,
    val nextReviewAt: Long = System.currentTimeMillis(),
    val lastReviewedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "feynman_topics")
data class FeynmanTopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val deckId: Long? = null,
    val keyPointsJson: String,
    val lastExplanation: String = "",
    val lastReviewedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    /** Null means "Sin materia" (compatible with existing v1 data and backups). */
    val subjectId: Long? = null
) {
    fun keyPointsList(): List<String> = decodeKeyPoints(keyPointsJson)
}

/**
 * Immutable historical record of an answered flashcard review.
 * Uses SET_NULL on flashcardId so deleting a card or deck never corrupts historical stats
 * and never leaves dangling foreign key references.
 * Stores subjectIdAtReview/subjectNameAtReview snapshots so moving decks/cards between subjects
 * never rewrites past activity attribution.
 */
@Entity(
    tableName = "review_logs",
    foreignKeys = [
        ForeignKey(
            entity = FlashcardEntity::class,
            parentColumns = ["id"],
            childColumns = ["flashcardId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("flashcardId"),
        Index("reviewedAt"),
        Index("subjectIdAtReview"),
        Index("deckIdAtReview")
    ]
)
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val flashcardId: Long?,
    val reviewedAt: Long,
    val knewIt: Boolean,
    val previousBox: Int,
    val newBox: Int,
    val subjectIdAtReview: Long? = null,
    val deckIdAtReview: Long? = null,
    val subjectNameAtReview: String = SubjectFilter.NO_SUBJECT_LABEL
)

/**
 * Historical version of a user's Feynman explanation for a topic.
 * Uses CASCADE on topicId so deleting a topic cleanly removes its explanation history
 * with zero orphan rows, while targeted metadata edits preserve every historical entry.
 */
@Entity(
    tableName = "feynman_explanation_logs",
    foreignKeys = [
        ForeignKey(
            entity = FeynmanTopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("topicId"),
        Index("createdAt")
    ]
)
data class FeynmanExplanationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val topicId: Long,
    val explanation: String,
    val keyPointsSnapshotJson: String,
    val createdAt: Long
) {
    fun keyPointsSnapshotList(): List<String> = decodeKeyPoints(keyPointsSnapshotJson)
}

/** Pure graph validation helpers for curricular relations and personal study links. */
object CurriculumGraphValidator {
    fun canonicalPair(a: Long, b: Long): Pair<Long, Long> = if (a <= b) a to b else b to a

    /**
     * Returns true if adding a directional prerequisite edge (sourceId -> targetId)
     * would form a cycle (including self-loops).
     */
    fun wouldCreatePrerequisiteCycle(
        existingPrerequisites: List<Pair<Long, Long>>,
        newSourceId: Long,
        newTargetId: Long
    ): Boolean {
        if (newSourceId == newTargetId) return true
        val adjacency = mutableMapOf<Long, MutableList<Long>>()
        existingPrerequisites.forEach { (src, tgt) ->
            adjacency.getOrPut(src) { mutableListOf() }.add(tgt)
        }
        // Check if newSourceId is reachable starting from newTargetId
        val visited = mutableSetOf<Long>()
        val queue = ArrayDeque<Long>()
        queue.add(newTargetId)
        visited.add(newTargetId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current == newSourceId) return true
            adjacency[current]?.forEach { next ->
                if (visited.add(next)) queue.add(next)
            }
        }
        return false
    }

    /** Returns true if the given list of prerequisite edges contains any cycle. */
    fun hasPrerequisiteCycle(edges: List<Pair<Long, Long>>): Boolean {
        val adjacency = mutableMapOf<Long, MutableList<Long>>()
        val nodes = mutableSetOf<Long>()
        edges.forEach { (src, tgt) ->
            if (src == tgt) return true
            adjacency.getOrPut(src) { mutableListOf() }.add(tgt)
            nodes.add(src)
            nodes.add(tgt)
        }
        // 0 = unvisited, 1 = visiting, 2 = visited
        val state = mutableMapOf<Long, Int>()
        fun dfs(node: Long): Boolean {
            state[node] = 1
            adjacency[node]?.forEach { next ->
                val st = state[next] ?: 0
                if (st == 1) return true
                if (st == 0 && dfs(next)) return true
            }
            state[node] = 2
            return false
        }
        return nodes.any { (state[it] ?: 0) == 0 && dfs(it) }
    }
}

/** Special filter constants used in Inicio, Repaso, and Feynman subject filter bars. */
object SubjectFilter {
    const val ALL = -1L
    const val NONE = 0L
    const val NO_SUBJECT_LABEL = "Sin materia"

    fun matches(entitySubjectId: Long?, activeFilter: Long): Boolean = when (activeFilter) {
        ALL -> true
        NONE -> entitySubjectId == null
        else -> entitySubjectId == activeFilter
    }
}

fun encodeKeyPoints(points: List<String>): String {
    val arr = JSONArray()
    points.map { it.trim() }
        .filter { it.isNotEmpty() }
        .forEach { arr.put(it) }
    return arr.toString()
}

fun decodeKeyPoints(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val value = arr.optString(i).trim()
                if (value.isNotEmpty()) add(value)
            }
        }
    }.getOrElse {
        raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }
}

object SpacedRepetition {
    const val DAY_MILLIS = 24L * 60L * 60L * 1000L

    fun intervalDaysForBox(box: Int): Int = when (box.coerceIn(1, 3)) {
        1 -> 1
        2 -> 3
        else -> 7
    }

    fun labelForBox(box: Int): String = when (box.coerceIn(1, 3)) {
        1 -> "Diario"
        2 -> "3 días"
        else -> "Semanal"
    }

    fun fullLabelForBox(box: Int): String = when (box.coerceIn(1, 3)) {
        1 -> "Caja 1 · Diario"
        2 -> "Caja 2 · Cada 3 días"
        else -> "Caja 3 · Semanal"
    }

    fun nextReviewAfterAnswer(currentBox: Int, knewIt: Boolean, now: Long = System.currentTimeMillis()): Pair<Int, Long> {
        val newBox = if (knewIt) {
            (currentBox.coerceIn(1, 3) + 1).coerceAtMost(3)
        } else {
            1
        }
        val nextAt = now + intervalDaysForBox(newBox) * DAY_MILLIS
        return newBox to nextAt
    }

    fun isDue(nextReviewAt: Long, now: Long = System.currentTimeMillis()): Boolean = nextReviewAt <= now
}
