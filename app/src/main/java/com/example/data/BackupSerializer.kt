package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val version: Int = 4,
    val subjects: List<SubjectEntity>,
    val hasSubjectsSection: Boolean,
    val decks: List<DeckEntity>,
    val flashcards: List<FlashcardEntity>,
    val feynmanTopics: List<FeynmanTopicEntity>,
    val reviewLogs: List<ReviewLogEntity> = emptyList(),
    val feynmanExplanationLogs: List<FeynmanExplanationLogEntity> = emptyList(),
    val hasHistorySection: Boolean = false,
    val academicPeriods: List<AcademicPeriodEntity> = emptyList(),
    val curriculumRelations: List<CurriculumRelationEntity> = emptyList(),
    val studyLinks: List<StudyLinkEntity> = emptyList(),
    val hasAcademicSection: Boolean = false
)

data class BackupSummary(
    val version: Int,
    val subjectsCount: Int,
    val decksCount: Int,
    val flashcardsCount: Int,
    val topicsCount: Int,
    val hasSubjectsSection: Boolean,
    val reviewLogsCount: Int = 0,
    val explanationLogsCount: Int = 0,
    val hasHistorySection: Boolean = false,
    val academicPeriodsCount: Int = 0,
    val curriculumRelationsCount: Int = 0,
    val studyLinksCount: Int = 0,
    val hasAcademicSection: Boolean = false
)

data class PendingBackupImport(
    val payload: BackupPayload,
    val summary: BackupSummary
)

object BackupSerializer {
    const val APP_NAME = "Lumen"
    const val SCHEMA_VERSION = 4
    const val MIN_SUPPORTED_VERSION = 1
    const val MAX_BACKUP_BYTES = 5 * 1024 * 1024 // 5 MB safety limit

    fun exportToJson(
        subjects: List<SubjectEntity>,
        decks: List<DeckEntity>,
        flashcards: List<FlashcardEntity>,
        topics: List<FeynmanTopicEntity>,
        reviewLogs: List<ReviewLogEntity> = emptyList(),
        explanationLogs: List<FeynmanExplanationLogEntity> = emptyList(),
        exportedAt: Long = System.currentTimeMillis(),
        academicPeriods: List<AcademicPeriodEntity> = emptyList(),
        curriculumRelations: List<CurriculumRelationEntity> = emptyList(),
        studyLinks: List<StudyLinkEntity> = emptyList()
    ): String {
        val root = JSONObject().apply {
            put("app", APP_NAME)
            put("version", SCHEMA_VERSION)
            put("exportedAt", exportedAt)

            put(
                "academicPeriods",
                JSONArray().apply {
                    academicPeriods.forEach { p ->
                        put(
                            JSONObject().apply {
                                put("id", p.id)
                                put("name", p.name)
                                put("year", p.year ?: JSONObject.NULL)
                                put("startDate", p.startDate ?: JSONObject.NULL)
                                put("endDate", p.endDate ?: JSONObject.NULL)
                                put("status", p.periodStatus().name)
                                put("createdAt", p.createdAt)
                            }
                        )
                    }
                }
            )

            put(
                "subjects",
                JSONArray().apply {
                    subjects.forEach { s ->
                        put(
                            JSONObject().apply {
                                put("id", s.id)
                                put("name", s.name)
                                put("code", s.code ?: JSONObject.NULL)
                                put("description", s.description ?: JSONObject.NULL)
                                put("periodId", s.periodId ?: JSONObject.NULL)
                                put("status", s.subjectStatus().name)
                                put("createdAt", s.createdAt)
                            }
                        )
                    }
                }
            )

            put(
                "curriculumRelations",
                JSONArray().apply {
                    curriculumRelations.forEach { r ->
                        put(
                            JSONObject().apply {
                                put("id", r.id)
                                put("sourceSubjectId", r.sourceSubjectId)
                                put("targetSubjectId", r.targetSubjectId)
                                put("relationType", r.type().name)
                                put("note", r.note ?: JSONObject.NULL)
                                put("createdAt", r.createdAt)
                            }
                        )
                    }
                }
            )

            put(
                "studyLinks",
                JSONArray().apply {
                    studyLinks.forEach { l ->
                        put(
                            JSONObject().apply {
                                put("id", l.id)
                                put("sourceSubjectId", l.sourceSubjectId)
                                put("targetSubjectId", l.targetSubjectId)
                                put("label", l.label ?: JSONObject.NULL)
                                put("isActive", l.isActive)
                                put("createdAt", l.createdAt)
                            }
                        )
                    }
                }
            )

            put(
                "decks",
                JSONArray().apply {
                    decks.forEach { d ->
                        put(
                            JSONObject().apply {
                                put("id", d.id)
                                put("name", d.name)
                                put("description", d.description)
                                put("colorIndex", d.colorIndex)
                                put("subjectId", d.subjectId ?: JSONObject.NULL)
                                put("createdAt", d.createdAt)
                            }
                        )
                    }
                }
            )

            put(
                "flashcards",
                JSONArray().apply {
                    flashcards.forEach { c ->
                        put(
                            JSONObject().apply {
                                put("id", c.id)
                                put("deckId", c.deckId)
                                put("front", c.front)
                                put("back", c.back)
                                put("box", c.box.coerceIn(1, 3))
                                put("nextReviewAt", c.nextReviewAt)
                                put("lastReviewedAt", c.lastReviewedAt ?: JSONObject.NULL)
                                put("createdAt", c.createdAt)
                            }
                        )
                    }
                }
            )

            put(
                "feynmanTopics",
                JSONArray().apply {
                    topics.forEach { t ->
                        put(
                            JSONObject().apply {
                                put("id", t.id)
                                put("title", t.title)
                                put("deckId", t.deckId ?: JSONObject.NULL)
                                put("subjectId", t.subjectId ?: JSONObject.NULL)
                                put("keyPoints", JSONArray(t.keyPointsList()))
                                put("lastExplanation", t.lastExplanation)
                                put("lastReviewedAt", t.lastReviewedAt ?: JSONObject.NULL)
                                put("createdAt", t.createdAt)
                            }
                        )
                    }
                }
            )

            put(
                "reviewLogs",
                JSONArray().apply {
                    reviewLogs.forEach { r ->
                        put(
                            JSONObject().apply {
                                put("id", r.id)
                                put("flashcardId", r.flashcardId ?: JSONObject.NULL)
                                put("reviewedAt", r.reviewedAt)
                                put("knewIt", r.knewIt)
                                put("previousBox", r.previousBox.coerceIn(1, 3))
                                put("newBox", r.newBox.coerceIn(1, 3))
                                put("subjectIdAtReview", r.subjectIdAtReview ?: JSONObject.NULL)
                                put("deckIdAtReview", r.deckIdAtReview ?: JSONObject.NULL)
                                put("subjectNameAtReview", r.subjectNameAtReview)
                            }
                        )
                    }
                }
            )

            put(
                "feynmanExplanationLogs",
                JSONArray().apply {
                    explanationLogs.forEach { e ->
                        put(
                            JSONObject().apply {
                                put("id", e.id)
                                put("topicId", e.topicId)
                                put("explanation", e.explanation)
                                put("keyPointsSnapshot", JSONArray(e.keyPointsSnapshotList()))
                                put("createdAt", e.createdAt)
                            }
                        )
                    }
                }
            )
        }
        return root.toString(2)
    }

    /**
     * Strict backward-compatible parser supporting Lumen JSON backups v1, v2, v3, and v4.
     * Validates source app, supported schema version, payload byte size, JSON array/object
     * structures, duplicate IDs, foreign references, relation types, duplicates, and
     * prerequisite cycles before any database write.
     */
    fun parseAndValidate(jsonString: String): Result<BackupPayload> = runCatching {
        require(jsonString.isNotBlank()) { "El archivo JSON está vacío." }
        val byteSize = jsonString.toByteArray(Charsets.UTF_8).size
        require(byteSize <= MAX_BACKUP_BYTES) {
            "El archivo supera el límite seguro de ${MAX_BACKUP_BYTES / (1024 * 1024)} MB."
        }

        val root = runCatching { JSONObject(jsonString) }.getOrElse {
            throw IllegalArgumentException("El archivo no es un JSON válido.")
        }

        // Validate source application
        val app = root.optString("app", "").trim()
        require(app == APP_NAME) {
            if (app.isEmpty()) {
                "El respaldo no indica que provenga de Lumen."
            } else {
                "Este archivo pertenece a «$app» y no a Lumen."
            }
        }

        // Validate schema version
        require(root.has("version") && !root.isNull("version")) {
            "El respaldo no indica el número de versión."
        }
        val versionValue = root.opt("version")
        val versionLong = if (versionValue is Number) {
            val doubleVal = versionValue.toDouble()
            require(doubleVal.isFinite() && doubleVal % 1.0 == 0.0) { "La versión del respaldo no es válida." }
            versionValue.toLong()
        } else {
            throw IllegalArgumentException("La versión del respaldo debe ser un número entero.")
        }
        require(versionLong in MIN_SUPPORTED_VERSION.toLong()..SCHEMA_VERSION.toLong()) {
            "Versión de respaldo no compatible (v$versionLong). Se admiten v$MIN_SUPPORTED_VERSION a v$SCHEMA_VERSION."
        }
        val version = versionLong.toInt()

        // Validate required top-level arrays strictly
        val decksArr = requireJsonArray(root, "decks", required = true)!!
        val cardsArr = requireJsonArray(root, "flashcards", required = true)!!
        val topicsArr = requireJsonArray(root, "feynmanTopics", required = false) ?: JSONArray()

        val hasSubjectsSection = root.has("subjects") && !root.isNull("subjects")
        val subjectsArr = if (hasSubjectsSection) {
            requireJsonArray(root, "subjects", required = true)
        } else {
            null
        }

        val hasPeriodsSection = root.has("academicPeriods") && !root.isNull("academicPeriods")
        val hasRelationsSection = root.has("curriculumRelations") && !root.isNull("curriculumRelations")
        val hasStudyLinksSection = root.has("studyLinks") && !root.isNull("studyLinks")
        val hasAcademicSection = hasPeriodsSection || hasRelationsSection || hasStudyLinksSection || version >= 4

        val periodsArr = if (hasPeriodsSection) requireJsonArray(root, "academicPeriods", required = true) else null
        val relationsArr = if (hasRelationsSection) requireJsonArray(root, "curriculumRelations", required = true) else null
        val studyLinksArr = if (hasStudyLinksSection) requireJsonArray(root, "studyLinks", required = true) else null

        val hasReviewLogsSection = root.has("reviewLogs") && !root.isNull("reviewLogs")
        val hasExplanationLogsSection = root.has("feynmanExplanationLogs") && !root.isNull("feynmanExplanationLogs")
        val hasHistorySection = hasReviewLogsSection || hasExplanationLogsSection
        val reviewLogsArr = if (hasReviewLogsSection) {
            requireJsonArray(root, "reviewLogs", required = true)
        } else null
        val explanationLogsArr = if (hasExplanationLogsSection) {
            requireJsonArray(root, "feynmanExplanationLogs", required = true)
        } else null

        val now = System.currentTimeMillis()

        // Academic periods (optional in v1–v3; never fabricated)
        val seenPeriodIds = mutableSetOf<Long>()
        var activePeriodsCount = 0
        val academicPeriods = buildList {
            if (periodsArr != null) {
                for (i in 0 until periodsArr.length()) {
                    val obj = requireJsonObject(periodsArr, i, "períodos académicos")
                    val name = obj.optString("name", "").trim()
                    require(name.isNotEmpty()) { "El período académico ${i + 1} no tiene nombre." }
                    val id = readPositiveId(obj, "id", (i + 1).toLong(), "períodos académicos", i + 1)
                    require(seenPeriodIds.add(id)) {
                        "Se encontró un ID de período académico duplicado ($id)."
                    }
                    val rawYear = readNullableLong(obj, "year", "período ${i + 1}")
                    if (rawYear != null) {
                        require(rawYear in 1L..9999L) {
                            "El año ($rawYear) del período «$name» no es válido."
                        }
                    }
                    val year = rawYear?.toInt()
                    val startDate = readNullableLong(obj, "startDate", "período ${i + 1}")
                    val endDate = readNullableLong(obj, "endDate", "período ${i + 1}")
                    if (startDate != null && endDate != null) {
                        require(startDate <= endDate) {
                            "El período «$name» tiene fecha de inicio posterior a la fecha de fin."
                        }
                    }
                    val rawStatus = obj.optString("status", AcademicPeriodStatus.PLANNED.name).trim()
                    val status = AcademicPeriodStatus.entries.firstOrNull {
                        it.name.equals(rawStatus, ignoreCase = true)
                    } ?: throw IllegalArgumentException("Estado inválido '$rawStatus' en el período «$name».")
                    if (status == AcademicPeriodStatus.ACTIVE) activePeriodsCount++
                    add(
                        AcademicPeriodEntity(
                            id = id,
                            name = name,
                            year = year,
                            startDate = startDate,
                            endDate = endDate,
                            status = status.name,
                            createdAt = obj.optLong("createdAt", now)
                        )
                    )
                }
            }
        }
        require(activePeriodsCount <= 1) {
            "El respaldo contiene $activePeriodsCount períodos activos; solo se permite 1 período activo."
        }
        val periodIds = academicPeriods.map { it.id }.toSet()

        // Subjects (optional in v1, present in v2–v4)
        val seenSubjectIds = mutableSetOf<Long>()
        val subjects = buildList {
            if (subjectsArr != null) {
                for (i in 0 until subjectsArr.length()) {
                    val obj = requireJsonObject(subjectsArr, i, "materias")
                    val name = obj.optString("name", "").trim()
                    require(name.isNotEmpty()) { "La materia ${i + 1} no tiene nombre." }
                    val id = readPositiveId(obj, "id", (i + 1).toLong(), "materias", i + 1)
                    require(seenSubjectIds.add(id)) {
                        "Se encontró un ID de materia duplicado ($id)."
                    }
                    val rawPeriodId = readNullableLong(obj, "periodId", "materia ${i + 1}")
                    if (hasAcademicSection && rawPeriodId != null) {
                        require(rawPeriodId in periodIds) {
                            "La materia «$name» apunta a un período inexistente (id $rawPeriodId)."
                        }
                    }
                    val rawStatus = if (obj.has("status") && !obj.isNull("status")) {
                        obj.optString("status", SubjectStatus.IN_PROGRESS.name).trim()
                    } else {
                        SubjectStatus.IN_PROGRESS.name
                    }
                    val status = SubjectStatus.entries.firstOrNull {
                        it.name.equals(rawStatus, ignoreCase = true)
                    } ?: throw IllegalArgumentException("Estado inválido '$rawStatus' en la materia «$name».")

                    add(
                        SubjectEntity(
                            id = id,
                            name = name,
                            createdAt = obj.optLong("createdAt", now),
                            code = readNullableString(obj, "code"),
                            description = readNullableString(obj, "description"),
                            periodId = rawPeriodId,
                            status = status.name
                        )
                    )
                }
            }
        }
        val subjectIds = subjects.map { it.id }.toSet()

        // Curricular Relations (v4 optional; validated strictly when present)
        val seenRelationIds = mutableSetOf<Long>()
        val seenPrerequisites = mutableSetOf<Pair<Long, Long>>()
        val seenCorequisites = mutableSetOf<Pair<Long, Long>>()
        val curriculumRelations = buildList {
            if (relationsArr != null) {
                for (i in 0 until relationsArr.length()) {
                    val obj = requireJsonObject(relationsArr, i, "relaciones curriculares")
                    val id = readPositiveId(obj, "id", (i + 1).toLong(), "relaciones curriculares", i + 1)
                    require(seenRelationIds.add(id)) {
                        "Se encontró un ID duplicado en relaciones curriculares ($id)."
                    }
                    val rawType = obj.optString("relationType", "").trim()
                    val relType = CurriculumRelationType.fromStorageOrNull(rawType)
                        ?: throw IllegalArgumentException("Tipo de relación inválido '$rawType' (posición ${i + 1}).")
                    val sourceId = readNullableLong(obj, "sourceSubjectId", "relación ${i + 1}")
                        ?: throw IllegalArgumentException("La relación ${i + 1} no indica materia origen.")
                    val targetId = readNullableLong(obj, "targetSubjectId", "relación ${i + 1}")
                        ?: throw IllegalArgumentException("La relación ${i + 1} no indica materia destino.")
                    require(sourceId != targetId) {
                        "La relación ${i + 1} vincula una materia consigo misma."
                    }
                    require(sourceId in subjectIds) {
                        "La relación ${i + 1} apunta a una materia origen inexistente (id $sourceId)."
                    }
                    require(targetId in subjectIds) {
                        "La relación ${i + 1} apunta a una materia destino inexistente (id $targetId)."
                    }

                    val (storedSource, storedTarget) = when (relType) {
                        CurriculumRelationType.PREREQUISITE -> {
                            require(seenPrerequisites.add(sourceId to targetId)) {
                                "Se encontró un prerrequisito duplicado ($sourceId → $targetId)."
                            }
                            sourceId to targetId
                        }
                        CurriculumRelationType.COREQUISITE -> {
                            val pair = CurriculumGraphValidator.canonicalPair(sourceId, targetId)
                            require(seenCorequisites.add(pair)) {
                                "Se encontró un correquisito duplicado (${pair.first} ↔ ${pair.second})."
                            }
                            pair
                        }
                    }

                    add(
                        CurriculumRelationEntity(
                            id = id,
                            sourceSubjectId = storedSource,
                            targetSubjectId = storedTarget,
                            relationType = relType.name,
                            note = readNullableString(obj, "note"),
                            createdAt = obj.optLong("createdAt", now)
                        )
                    )
                }
            }
        }
        val prereqEdges = curriculumRelations
            .filter { it.type() == CurriculumRelationType.PREREQUISITE }
            .map { it.sourceSubjectId to it.targetSubjectId }
        require(!CurriculumGraphValidator.hasPrerequisiteCycle(prereqEdges)) {
            "El respaldo contiene un ciclo inválido en los prerrequisitos."
        }

        // Personal Study Links (v4 optional; symmetric canonical order)
        val seenLinkIds = mutableSetOf<Long>()
        val seenLinkPairs = mutableSetOf<Pair<Long, Long>>()
        val studyLinks = buildList {
            if (studyLinksArr != null) {
                for (i in 0 until studyLinksArr.length()) {
                    val obj = requireJsonObject(studyLinksArr, i, "enlaces de estudio")
                    val id = readPositiveId(obj, "id", (i + 1).toLong(), "enlaces de estudio", i + 1)
                    require(seenLinkIds.add(id)) {
                        "Se encontró un ID duplicado en enlaces de estudio ($id)."
                    }
                    val sourceId = readNullableLong(obj, "sourceSubjectId", "enlace ${i + 1}")
                        ?: throw IllegalArgumentException("El enlace ${i + 1} no indica materia origen.")
                    val targetId = readNullableLong(obj, "targetSubjectId", "enlace ${i + 1}")
                        ?: throw IllegalArgumentException("El enlace ${i + 1} no indica materia destino.")
                    require(sourceId != targetId) {
                        "El enlace ${i + 1} vincula una materia consigo misma."
                    }
                    require(sourceId in subjectIds) {
                        "El enlace ${i + 1} apunta a una materia inexistente (id $sourceId)."
                    }
                    require(targetId in subjectIds) {
                        "El enlace ${i + 1} apunta a una materia inexistente (id $targetId)."
                    }
                    val pair = CurriculumGraphValidator.canonicalPair(sourceId, targetId)
                    require(seenLinkPairs.add(pair)) {
                        "Se encontró un enlace de estudio duplicado (${pair.first} ↔ ${pair.second})."
                    }
                    val isActive = if (obj.has("isActive") && !obj.isNull("isActive")) {
                        obj.opt("isActive") as? Boolean
                            ?: throw IllegalArgumentException("El campo 'isActive' del enlace ${i + 1} debe ser booleano.")
                    } else true
                    add(
                        StudyLinkEntity(
                            id = id,
                            sourceSubjectId = pair.first,
                            targetSubjectId = pair.second,
                            label = readNullableString(obj, "label"),
                            isActive = isActive,
                            createdAt = obj.optLong("createdAt", now)
                        )
                    )
                }
            }
        }

        // Decks
        val seenDeckIds = mutableSetOf<Long>()
        val decks = buildList {
            for (i in 0 until decksArr.length()) {
                val obj = requireJsonObject(decksArr, i, "mazos")
                val name = obj.optString("name", "").trim()
                require(name.isNotEmpty()) { "El mazo ${i + 1} no tiene nombre." }
                val id = readPositiveId(obj, "id", (i + 1).toLong(), "mazos", i + 1)
                require(seenDeckIds.add(id)) {
                    "Se encontró un ID de mazo duplicado ($id)."
                }
                val rawSubjectId = readNullableLong(obj, "subjectId", "mazo ${i + 1}")
                val validSubjectId = rawSubjectId?.takeIf { it in subjectIds }
                add(
                    DeckEntity(
                        id = id,
                        name = name,
                        description = obj.optString("description", "").trim(),
                        colorIndex = obj.optInt("colorIndex", 0).coerceIn(0, 4),
                        subjectId = validSubjectId,
                        createdAt = obj.optLong("createdAt", now)
                    )
                )
            }
        }
        val deckIds = decks.map { it.id }.toSet()

        // Flashcards
        val seenCardIds = mutableSetOf<Long>()
        val flashcards = buildList {
            for (i in 0 until cardsArr.length()) {
                val obj = requireJsonObject(cardsArr, i, "tarjetas")
                val id = readPositiveId(obj, "id", (i + 1).toLong(), "tarjetas", i + 1)
                require(seenCardIds.add(id)) {
                    "Se encontró un ID de tarjeta duplicado ($id)."
                }
                val deckId = obj.optLong("deckId", -1L)
                require(deckId in deckIds) {
                    "La tarjeta ${i + 1} apunta a un mazo inexistente (id $deckId)."
                }
                val front = obj.optString("front", "").trim()
                val back = obj.optString("back", "").trim()
                require(front.isNotEmpty() && back.isNotEmpty()) {
                    "La tarjeta ${i + 1} tiene pregunta o respuesta vacía."
                }
                val lastReviewed = readNullableLong(obj, "lastReviewedAt", "tarjeta ${i + 1}")
                add(
                    FlashcardEntity(
                        id = id,
                        deckId = deckId,
                        front = front,
                        back = back,
                        box = readBoxInRange(obj, "box", "tarjeta ${i + 1}"),
                        nextReviewAt = obj.optLong("nextReviewAt", now),
                        lastReviewedAt = lastReviewed,
                        createdAt = obj.optLong("createdAt", now)
                    )
                )
            }
        }

        // Feynman Topics
        val seenTopicIds = mutableSetOf<Long>()
        val topics = buildList {
            for (i in 0 until topicsArr.length()) {
                val obj = requireJsonObject(topicsArr, i, "temas Feynman")
                val id = readPositiveId(obj, "id", (i + 1).toLong(), "temas Feynman", i + 1)
                require(seenTopicIds.add(id)) {
                    "Se encontró un ID de tema Feynman duplicado ($id)."
                }
                val title = obj.optString("title", "").trim()
                require(title.isNotEmpty()) { "El tema Feynman ${i + 1} no tiene título." }
                val rawDeckId = readNullableLong(obj, "deckId", "tema Feynman ${i + 1}")
                val validDeckId = rawDeckId?.takeIf { it in deckIds }
                val rawSubjectId = readNullableLong(obj, "subjectId", "tema Feynman ${i + 1}")
                val validSubjectId = rawSubjectId?.takeIf { it in subjectIds }
                val keyPointsArr = requireJsonArray(obj, "keyPoints", required = false) ?: JSONArray()
                val points = buildList {
                    for (j in 0 until keyPointsArr.length()) {
                        val pt = keyPointsArr.optString(j, "").trim()
                        if (pt.isNotEmpty()) add(pt)
                    }
                }
                val lastReviewed = readNullableLong(obj, "lastReviewedAt", "tema Feynman ${i + 1}")
                add(
                    FeynmanTopicEntity(
                        id = id,
                        title = title,
                        deckId = validDeckId,
                        subjectId = validSubjectId,
                        keyPointsJson = encodeKeyPoints(points),
                        lastExplanation = obj.optString("lastExplanation", ""),
                        lastReviewedAt = lastReviewed,
                        createdAt = obj.optLong("createdAt", now)
                    )
                )
            }
        }

        val validCardIds = flashcards.map { it.id }.toSet()
        val validTopicIds = topics.map { it.id }.toSet()

        // Review history logs (optional — absent in v1 and v2; never fabricated)
        val seenReviewLogIds = mutableSetOf<Long>()
        val reviewLogs = buildList {
            if (reviewLogsArr != null) {
                for (i in 0 until reviewLogsArr.length()) {
                    val obj = requireJsonObject(reviewLogsArr, i, "historial de repasos")
                    val id = readPositiveId(obj, "id", (i + 1).toLong(), "historial de repasos", i + 1)
                    require(seenReviewLogIds.add(id)) {
                        "Se encontró un ID duplicado en el historial de repasos ($id)."
                    }
                    val rawCardId = readNullableLong(obj, "flashcardId", "revisión ${i + 1}")
                    val safeCardId = rawCardId?.takeIf { it in validCardIds }
                    require(obj.has("reviewedAt") && !obj.isNull("reviewedAt")) {
                        "La revisión ${i + 1} no tiene fecha."
                    }
                    val reviewedAt = readNullableLong(obj, "reviewedAt", "revisión ${i + 1}")!!
                    require(reviewedAt > 0L) {
                        "La revisión ${i + 1} tiene una fecha inválida."
                    }
                    require(obj.has("knewIt") && obj.opt("knewIt") is Boolean) {
                        "El resultado de la revisión ${i + 1} no es válido."
                    }
                    val knewIt = obj.getBoolean("knewIt")
                    val previousBox = readBoxInRange(obj, "previousBox", "revisión ${i + 1}")
                    val newBox = readBoxInRange(obj, "newBox", "revisión ${i + 1}")
                    val subjectIdAtReview = readNullableLong(obj, "subjectIdAtReview", "revisión ${i + 1}")
                    val deckIdAtReview = readNullableLong(obj, "deckIdAtReview", "revisión ${i + 1}")
                    val subjectNameAtReview = obj.optString("subjectNameAtReview", SubjectFilter.NO_SUBJECT_LABEL)
                        .trim()
                        .ifEmpty { SubjectFilter.NO_SUBJECT_LABEL }
                    add(
                        ReviewLogEntity(
                            id = id,
                            flashcardId = safeCardId,
                            reviewedAt = reviewedAt,
                            knewIt = knewIt,
                            previousBox = previousBox,
                            newBox = newBox,
                            subjectIdAtReview = subjectIdAtReview,
                            deckIdAtReview = deckIdAtReview,
                            subjectNameAtReview = subjectNameAtReview
                        )
                    )
                }
            }
        }

        // Feynman explanation logs (optional — absent in v1 and v2; never fabricated)
        val seenExplanationIds = mutableSetOf<Long>()
        val explanationLogs = buildList {
            if (explanationLogsArr != null) {
                for (i in 0 until explanationLogsArr.length()) {
                    val obj = requireJsonObject(explanationLogsArr, i, "historial Feynman")
                    val id = readPositiveId(obj, "id", (i + 1).toLong(), "historial Feynman", i + 1)
                    require(seenExplanationIds.add(id)) {
                        "Se encontró un ID duplicado en el historial Feynman ($id)."
                    }
                    val topicId = readNullableLong(obj, "topicId", "explicación ${i + 1}")
                        ?: throw IllegalArgumentException("La explicación Feynman ${i + 1} no indica el tema.")
                    require(topicId in validTopicIds) {
                        "La explicación Feynman ${i + 1} apunta a un tema inexistente (id $topicId)."
                    }
                    val explanation = obj.optString("explanation", "").trim()
                    require(explanation.isNotEmpty()) {
                        "La explicación Feynman ${i + 1} está vacía."
                    }
                    val keyPointsArr = requireJsonArray(obj, "keyPointsSnapshot", required = false) ?: JSONArray()
                    val snapshotPoints = buildList {
                        for (j in 0 until keyPointsArr.length()) {
                            val pt = keyPointsArr.optString(j, "").trim()
                            if (pt.isNotEmpty()) add(pt)
                        }
                    }
                    require(obj.has("createdAt") && !obj.isNull("createdAt")) {
                        "La explicación Feynman ${i + 1} no tiene fecha."
                    }
                    val createdAt = readNullableLong(obj, "createdAt", "explicación ${i + 1}")!!
                    require(createdAt > 0L) {
                        "La explicación Feynman ${i + 1} tiene una fecha inválida."
                    }
                    add(
                        FeynmanExplanationLogEntity(
                            id = id,
                            topicId = topicId,
                            explanation = explanation,
                            keyPointsSnapshotJson = encodeKeyPoints(snapshotPoints),
                            createdAt = createdAt
                        )
                    )
                }
            }
        }

        BackupPayload(
            version = version,
            subjects = subjects,
            hasSubjectsSection = hasSubjectsSection,
            decks = decks,
            flashcards = flashcards,
            feynmanTopics = topics,
            reviewLogs = reviewLogs,
            feynmanExplanationLogs = explanationLogs,
            hasHistorySection = hasHistorySection,
            academicPeriods = academicPeriods,
            curriculumRelations = curriculumRelations,
            studyLinks = studyLinks,
            hasAcademicSection = hasAcademicSection
        )
    }

    private fun requireJsonArray(parent: JSONObject, key: String, required: Boolean): JSONArray? {
        if (!parent.has(key) || parent.isNull(key)) {
            if (required) throw IllegalArgumentException("Falta la sección '$key' en el respaldo.")
            return null
        }
        return parent.optJSONArray(key)
            ?: throw IllegalArgumentException("La sección '$key' debe ser una lista válida.")
    }

    private fun requireJsonObject(array: JSONArray, index: Int, sectionLabel: String): JSONObject {
        return array.optJSONObject(index)
            ?: throw IllegalArgumentException("Elemento ${index + 1} en '$sectionLabel' no tiene un formato válido.")
    }

    private fun readBoxInRange(obj: JSONObject, key: String, itemLabel: String): Int {
        if (!obj.has(key) || obj.isNull(key)) return 1
        val raw = obj.opt(key)
        if (raw is Number) {
            val doubleVal = raw.toDouble()
            require(doubleVal.isFinite() && doubleVal % 1.0 == 0.0) {
                "El campo '$key' en $itemLabel debe ser un entero entre 1 y 3."
            }
            val value = raw.toLong()
            require(value in 1L..3L) {
                "Valor de caja inválido ($value) en '$key' de $itemLabel. Se permite únicamente 1, 2 o 3."
            }
            return value.toInt()
        }
        throw IllegalArgumentException("El campo '$key' en $itemLabel debe ser un número entero entre 1 y 3.")
    }

    private fun readPositiveId(
        obj: JSONObject,
        key: String,
        fallback: Long,
        sectionLabel: String,
        position: Int
    ): Long {
        if (!obj.has(key) || obj.isNull(key)) return fallback
        val raw = obj.opt(key)
        val value = if (raw is Number) {
            raw.toLong()
        } else {
            throw IllegalArgumentException("ID inválido en $sectionLabel (posición $position).")
        }
        require(value > 0L) { "ID debe ser mayor que 0 en $sectionLabel (posición $position)." }
        return value
    }

    private fun readNullableLong(obj: JSONObject, key: String, itemLabel: String): Long? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key)
        return if (raw is Number) {
            raw.toLong()
        } else {
            throw IllegalArgumentException("El campo '$key' en $itemLabel no es numérico.")
        }
    }

    private fun readNullableString(obj: JSONObject, key: String): String? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return obj.optString(key, "").trim().takeIf { it.isNotEmpty() }
    }
}
