package com.example

import com.example.data.BackupPrefs
import com.example.data.BackupSerializer
import com.example.data.DeckEntity
import com.example.data.FeynmanTopicEntity
import com.example.data.FlashcardEntity
import com.example.data.ImportLineStatus
import com.example.data.QuickImportParser
import com.example.data.SpacedRepetition
import com.example.data.SubjectEntity
import com.example.data.encodeKeyPoints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuickImportAndBackupTest {

    @Test
    fun quickImport_prefersPipeOverColon_andSplitsOnFirstColon() {
        val input = """
            Mitosis | División: celular en dos hijas
            Sinapsis: Unión entre neuronas: permite señales
            Linea sin separador
            | Falta frente
            Solo concepto:
            Mitosis | Repetida en texto
            Pregunta existente | Respuesta nueva
        """.trimIndent()

        val preview = QuickImportParser.parse(input, listOf("  pregunta   EXISTENTE "))
        assertEquals(2, preview.validCount)
        assertEquals(2, preview.duplicateCount)
        assertEquals(3, preview.errorCount)

        val valid = preview.validPairs()
        assertEquals("Mitosis" to "División: celular en dos hijas", valid[0])
        assertEquals("Sinapsis" to "Unión entre neuronas: permite señales", valid[1])

        assertEquals(ImportLineStatus.ERROR, preview.lines[2].status)
        assertEquals(ImportLineStatus.DUPLICATE_IN_BATCH, preview.lines[5].status)
        assertEquals(ImportLineStatus.DUPLICATE_IN_DECK, preview.lines[6].status)
    }

    @Test
    fun backupSerializer_importsLegacyV1JsonWithoutSubjects() {
        val v1Json = """
            {
              "app": "Lumen",
              "version": 1,
              "exportedAt": 1700000000000,
              "decks": [
                { "id": 1, "name": "Viejo mazo", "description": "Desc", "colorIndex": 1, "createdAt": 100 }
              ],
              "flashcards": [
                { "id": 10, "deckId": 1, "front": "¿P?", "back": "R", "box": 2, "nextReviewAt": 200, "lastReviewedAt": null, "createdAt": 100 }
              ],
              "feynmanTopics": [
                { "id": 5, "title": "Viejo tema", "deckId": 1, "keyPoints": ["A", "B"], "lastExplanation": "hola", "lastReviewedAt": null, "createdAt": 100 }
              ]
            }
        """.trimIndent()

        val result = BackupSerializer.parseAndValidate(v1Json)
        assertTrue(result.isSuccess)
        val payload = result.getOrThrow()
        assertFalse(payload.hasSubjectsSection)
        assertEquals(1, payload.decks.size)
        assertNull(payload.decks[0].subjectId)
        assertEquals(1, payload.feynmanTopics.size)
        assertNull(payload.feynmanTopics[0].subjectId)
        assertEquals(1, payload.flashcards.size)
        assertEquals(2, payload.flashcards[0].box)
    }

    @Test
    fun backupSerializer_roundTripsV2JsonWithSubjects() {
        val subjects = listOf(SubjectEntity(id = 7, name = "Biología Básica", createdAt = 10))
        val decks = listOf(DeckEntity(id = 1, name = "Célula", description = "Base", colorIndex = 0, createdAt = 20, subjectId = 7))
        val cards = listOf(FlashcardEntity(id = 2, deckId = 1, front = "ATP", back = "Energía celular", box = 1, nextReviewAt = 30, createdAt = 25))
        val topics = listOf(FeynmanTopicEntity(id = 3, title = "Osmosis", deckId = 1, subjectId = 7, keyPointsJson = encodeKeyPoints(listOf("Agua", "Membrana")), createdAt = 40))

        val json = BackupSerializer.exportToJson(subjects, decks, cards, topics, exportedAt = 500L)
        val parsed = BackupSerializer.parseAndValidate(json).getOrThrow()

        assertTrue(parsed.hasSubjectsSection)
        assertEquals(1, parsed.subjects.size)
        assertEquals("Biología Básica", parsed.subjects[0].name)
        assertEquals(7L, parsed.decks[0].subjectId)
        assertEquals(7L, parsed.feynmanTopics[0].subjectId)
    }

    @Test
    fun backupPrefs_reminderThresholdIsSevenDays() {
        val now = 100L * SpacedRepetition.DAY_MILLIS
        assertTrue(BackupPrefs.shouldShowReminder(0L, now))
        assertFalse(BackupPrefs.shouldShowReminder(now - 6L * SpacedRepetition.DAY_MILLIS, now))
        assertTrue(BackupPrefs.shouldShowReminder(now - 8L * SpacedRepetition.DAY_MILLIS, now))
        assertEquals(8, BackupPrefs.daysSinceExport(now - 8L * SpacedRepetition.DAY_MILLIS, now))
    }
}
