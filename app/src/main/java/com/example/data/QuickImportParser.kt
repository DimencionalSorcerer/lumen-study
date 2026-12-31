package com.example.data

enum class ImportLineStatus {
    VALID,
    DUPLICATE_IN_DECK,
    DUPLICATE_IN_BATCH,
    ERROR
}

data class ParsedImportLine(
    val lineNumber: Int,
    val raw: String,
    val front: String,
    val back: String,
    val status: ImportLineStatus,
    val reason: String? = null
)

data class QuickImportPreview(
    val lines: List<ParsedImportLine>,
    val validCount: Int,
    val duplicateCount: Int,
    val errorCount: Int
) {
    fun validPairs(): List<Pair<String, String>> = lines
        .filter { it.status == ImportLineStatus.VALID }
        .map { it.front to it.back }
}

object QuickImportParser {
    private fun normalize(text: String): String =
        text.trim().lowercase().replace(Regex("\\s+"), " ")

    fun parse(rawText: String, existingFrontsInDeck: Collection<String>): QuickImportPreview {
        val existingNormalized = existingFrontsInDeck.map { normalize(it) }.toSet()
        val seenInBatch = mutableSetOf<String>()

        val parsed = mutableListOf<ParsedImportLine>()
        rawText.lines().forEachIndexed { idx, rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@forEachIndexed

            val lineNumber = idx + 1
            val separatorIndex = when {
                trimmed.contains('|') -> trimmed.indexOf('|')
                trimmed.contains(':') -> trimmed.indexOf(':')
                else -> -1
            }

            if (separatorIndex == -1) {
                parsed += ParsedImportLine(
                    lineNumber = lineNumber,
                    raw = trimmed,
                    front = "",
                    back = "",
                    status = ImportLineStatus.ERROR,
                    reason = "Falta separador «|» o «:»"
                )
                return@forEachIndexed
            }

            val front = trimmed.substring(0, separatorIndex).trim()
            val back = trimmed.substring(separatorIndex + 1).trim()

            if (front.isEmpty() || back.isEmpty()) {
                parsed += ParsedImportLine(
                    lineNumber = lineNumber,
                    raw = trimmed,
                    front = front,
                    back = back,
                    status = ImportLineStatus.ERROR,
                    reason = "Falta la pregunta o la respuesta"
                )
                return@forEachIndexed
            }

            val normFront = normalize(front)
            val status: ImportLineStatus
            val reason: String?
            when {
                normFront in existingNormalized -> {
                    status = ImportLineStatus.DUPLICATE_IN_DECK
                    reason = "Ya existe en este mazo"
                }
                normFront in seenInBatch -> {
                    status = ImportLineStatus.DUPLICATE_IN_BATCH
                    reason = "Repetida en el texto"
                }
                else -> {
                    status = ImportLineStatus.VALID
                    reason = null
                    seenInBatch += normFront
                }
            }

            parsed += ParsedImportLine(
                lineNumber = lineNumber,
                raw = trimmed,
                front = front,
                back = back,
                status = status,
                reason = reason
            )
        }

        return QuickImportPreview(
            lines = parsed,
            validCount = parsed.count { it.status == ImportLineStatus.VALID },
            duplicateCount = parsed.count {
                it.status == ImportLineStatus.DUPLICATE_IN_DECK || it.status == ImportLineStatus.DUPLICATE_IN_BATCH
            },
            errorCount = parsed.count { it.status == ImportLineStatus.ERROR }
        )
    }
}
