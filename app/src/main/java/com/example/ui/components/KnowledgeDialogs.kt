package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.DeckEntity
import com.example.data.FeynmanExplanationLogEntity
import com.example.data.FeynmanTopicEntity
import com.example.data.FlashcardEntity
import com.example.data.SpacedRepetition
import com.example.data.SubjectEntity
import com.example.data.SubjectFilter
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DeckGradients
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.MissedCoralContainer
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun editorFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AccentCyan,
    unfocusedBorderColor = GlassBorderMid,
    focusedContainerColor = Color(0x660E1320),
    unfocusedContainerColor = Color(0x4D0E1320),
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = AccentCyan,
    focusedLabelColor = AccentCyan,
    unfocusedLabelColor = TextSecondary
)

private fun formatShortDate(millis: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("es"))
    return formatter.format(Date(millis))
}

@Composable
private fun GlassEditorDialogShell(
    title: String,
    subtitle: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    borderColor: Color = GlassBorderBright.copy(alpha = 0.25f),
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val shape = RoundedCornerShape(28.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(MidnightElevated, MidnightSurface)),
                    shape
                )
                .border(1.dp, borderColor, shape)
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GradientIconTile(
                            icon = icon,
                            contentDescription = null,
                            size = 40.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            if (subtitle != null) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentCyan
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = TextSecondary
                        )
                    }
                }
                content()
            }
        }
    }
}

// ============================================================
// Flashcard Detail, Editor, and Delete Dialogs
// ============================================================

@Composable
fun FlashcardDetailDialog(
    card: FlashcardEntity,
    deckName: String,
    subjectName: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val boxColor = when (card.box) {
        1 -> AccentCyan
        2 -> WarningAmber
        else -> SuccessMint
    }
    val isDue = SpacedRepetition.isDue(card.nextReviewAt)

    GlassEditorDialogShell(
        title = "Detalle de tarjeta",
        subtitle = "$deckName · $subjectName",
        icon = Icons.Outlined.Style,
        onDismiss = onDismiss
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassPillChip(
                text = SpacedRepetition.fullLabelForBox(card.box),
                dotColor = boxColor
            )
            GlassPillChip(
                text = if (isDue) "Pendiente hoy" else "Al día",
                dotColor = if (isDue) AccentCyan else SuccessMint
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0x660E1320))
                .border(1.dp, GlassBorderMid, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("PREGUNTA", style = MaterialTheme.typography.labelSmall, color = AccentCyan)
            Text(card.front, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0x660E1320))
                .border(1.dp, GlassBorderMid, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("RESPUESTA", style = MaterialTheme.typography.labelSmall, color = SuccessMint)
            Text(card.back, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Próximo repaso: ${formatShortDate(card.nextReviewAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            card.lastReviewedAt?.let { last ->
                Text(
                    text = "Último repaso: ${formatShortDate(last)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary
                )
            }
            Text(
                text = "Creada: ${formatShortDate(card.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDelete,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MissedCoral),
                border = BorderStroke(1.dp, MissedCoral.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("card_detail_delete_button")
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.delete), style = MaterialTheme.typography.labelLarge)
            }
            GradientButton(
                text = "Editar",
                icon = Icons.Outlined.Edit,
                onClick = onEdit,
                height = 50.dp,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_detail_edit_button")
            )
        }
    }
}

@Composable
fun FlashcardEditorDialog(
    editingCard: FlashcardEntity?,
    initialDeckId: Long?,
    subjects: List<SubjectEntity>,
    decks: List<DeckEntity>,
    onSave: (deckId: Long, front: String, back: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isEditing = editingCard != null
    val startDeckId = editingCard?.deckId ?: initialDeckId ?: decks.firstOrNull()?.id
    val startSubjectFilter = remember(startDeckId, decks) {
        decks.firstOrNull { it.id == startDeckId }?.subjectId ?: SubjectFilter.ALL
    }
    var subjectFilter by remember { mutableStateOf(if (isEditing) SubjectFilter.ALL else startSubjectFilter) }
    var selectedDeckId by remember { mutableStateOf(startDeckId) }
    var front by remember { mutableStateOf(editingCard?.front.orEmpty()) }
    var back by remember { mutableStateOf(editingCard?.back.orEmpty()) }

    val availableDecks = remember(decks, subjectFilter) {
        if (subjectFilter == SubjectFilter.ALL) decks
        else decks.filter { SubjectFilter.matches(it.subjectId, subjectFilter) }
    }
    val effectiveDeckId = selectedDeckId?.takeIf { id -> availableDecks.any { it.id == id } }
        ?: availableDecks.firstOrNull()?.id

    GlassEditorDialogShell(
        title = if (isEditing) "Editar tarjeta" else "Nueva tarjeta",
        subtitle = if (isEditing) SpacedRepetition.fullLabelForBox(editingCard.box) else null,
        icon = Icons.Outlined.Style,
        onDismiss = onDismiss
    ) {
        if (isEditing) {
            Text(
                text = "Al editar o mover la tarjeta, se conservan su caja actual, próxima revisión y progreso.",
                style = MaterialTheme.typography.bodySmall,
                color = AccentCyan
            )
        }

        // Subject helper filter for selecting deck
        Text(
            text = "Filtrar mazo por materia",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary
        )
        SubjectFilterRow(
            subjects = subjects,
            activeFilter = subjectFilter,
            onSelectFilter = { newFilter ->
                subjectFilter = newFilter
                val filtered = if (newFilter == SubjectFilter.ALL) decks
                else decks.filter { SubjectFilter.matches(it.subjectId, newFilter) }
                if (selectedDeckId !in filtered.map { it.id }) {
                    selectedDeckId = filtered.firstOrNull()?.id
                }
            }
        )

        Text(
            text = "Mazo",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary
        )
        if (availableDecks.isEmpty()) {
            Text(
                text = "No hay mazos en esta materia. Selecciona otra o «Todas».",
                style = MaterialTheme.typography.bodySmall,
                color = WarningAmber
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableDecks.forEach { deck ->
                    GlassPillChip(
                        text = deck.name,
                        selected = effectiveDeckId == deck.id,
                        onClick = { selectedDeckId = deck.id }
                    )
                }
            }
        }

        OutlinedTextField(
            value = front,
            onValueChange = { front = it },
            label = { Text(stringResource(R.string.create_card_front)) },
            minLines = 2,
            maxLines = 5,
            shape = RoundedCornerShape(16.dp),
            colors = editorFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_card_front_input")
        )

        OutlinedTextField(
            value = back,
            onValueChange = { back = it },
            label = { Text(stringResource(R.string.create_card_back)) },
            minLines = 3,
            maxLines = 7,
            shape = RoundedCornerShape(16.dp),
            colors = editorFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_card_back_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                border = BorderStroke(1.dp, GlassBorderMid),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("editor_card_cancel_button")
            ) {
                Text(stringResource(R.string.cancel), style = MaterialTheme.typography.labelLarge)
            }
            GradientButton(
                text = if (isEditing) "Guardar" else "Crear",
                enabled = effectiveDeckId != null && front.isNotBlank() && back.isNotBlank(),
                onClick = {
                    if (effectiveDeckId != null) {
                        onSave(effectiveDeckId, front, back)
                    }
                },
                height = 50.dp,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("editor_card_save_button")
            )
        }
    }
}

@Composable
fun DeleteFlashcardDialog(
    card: FlashcardEntity,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightElevated,
        title = { Text("¿Eliminar tarjeta?", color = TextPrimary) },
        text = {
            Text(
                text = "Se eliminará «${card.front.take(80)}». Esta acción no se puede deshacer.",
                color = TextSecondary
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_delete_card_button")
            ) {
                Text(stringResource(R.string.delete), color = MissedCoral)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = TextSecondary)
            }
        }
    )
}

// ============================================================
// Deck Editor & Safe Delete Dialogs
// ============================================================

@Composable
fun DeckEditorDialog(
    deck: DeckEntity,
    subjects: List<SubjectEntity>,
    onSave: (name: String, description: String, colorIndex: Int, subjectId: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(deck.name) }
    var description by remember { mutableStateOf(deck.description) }
    var colorIndex by remember { mutableIntStateOf(deck.colorIndex.coerceIn(0, DeckGradients.lastIndex)) }
    var subjectId by remember { mutableStateOf(deck.subjectId) }

    GlassEditorDialogShell(
        title = "Editar mazo",
        icon = Icons.Outlined.Layers,
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.create_deck_name)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = editorFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_deck_name_input")
        )

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text(stringResource(R.string.create_deck_desc)) },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(16.dp),
            colors = editorFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_deck_desc_input")
        )

        Text("Materia", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassPillChip(
                text = SubjectFilter.NO_SUBJECT_LABEL,
                selected = subjectId == null,
                onClick = { subjectId = null }
            )
            subjects.forEach { subject ->
                GlassPillChip(
                    text = subject.name,
                    selected = subjectId == subject.id,
                    onClick = { subjectId = subject.id }
                )
            }
        }

        Text("Color del ícono", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DeckGradients.forEachIndexed { idx, colors ->
                val selected = colorIndex == idx
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(colors), CircleShape)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                        .clickable { colorIndex = idx },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Color seleccionado",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                border = BorderStroke(1.dp, GlassBorderMid),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text(stringResource(R.string.cancel), style = MaterialTheme.typography.labelLarge)
            }
            GradientButton(
                text = "Guardar",
                enabled = name.isNotBlank(),
                onClick = { onSave(name, description, colorIndex, subjectId) },
                height = 50.dp,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("editor_deck_save_button")
            )
        }
    }
}

/**
 * Protects flashcards from accidental deletion via FK CASCADE.
 * When a deck contains cards, offers: Cancel, Reassign cards to another deck & delete,
 * or explicit destructive delete with clear warning.
 */
@Composable
fun DeleteDeckDialog(
    deck: DeckEntity,
    cardCount: Int,
    linkedTopicsCount: Int,
    otherDecks: List<DeckEntity>,
    onDeleteEmpty: () -> Unit,
    onReassignAndDelete: (targetDeckId: Long) -> Unit,
    onDeleteWithCards: () -> Unit,
    onDismiss: () -> Unit
) {
    if (cardCount == 0) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = MidnightElevated,
            title = { Text("¿Eliminar mazo vacío?", color = TextPrimary) },
            text = {
                Text(
                    text = buildString {
                        append("Se eliminará «${deck.name}».")
                        if (linkedTopicsCount > 0) {
                            append(" Los $linkedTopicsCount temas Feynman asociados se conservarán como «Sin mazo».")
                        }
                    },
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onDeleteEmpty,
                    modifier = Modifier.testTag("confirm_delete_empty_deck_button")
                ) {
                    Text(stringResource(R.string.delete), color = MissedCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel), color = TextSecondary)
                }
            }
        )
        return
    }

    var targetDeckId by remember(otherDecks) { mutableStateOf(otherDecks.firstOrNull()?.id) }

    GlassEditorDialogShell(
        title = "Este mazo tiene tarjetas",
        subtitle = "${deck.name} · $cardCount ${if (cardCount == 1) "tarjeta" else "tarjetas"}",
        icon = Icons.Outlined.WarningAmber,
        borderColor = WarningAmber.copy(alpha = 0.45f),
        onDismiss = onDismiss
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(WarningAmberContainer)
                .border(1.dp, WarningAmber.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Text(
                text = buildString {
                    append("Para evitar perder información, elige qué hacer con las $cardCount tarjetas.")
                    if (linkedTopicsCount > 0) {
                        append(" Hay $linkedTopicsCount temas Feynman vinculados (se conservarán).")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )
        }

        if (otherDecks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Opción segura: mover tarjetas a otro mazo (conserva progreso):",
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentCyan
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    otherDecks.forEach { other ->
                        GlassPillChip(
                            text = other.name,
                            selected = targetDeckId == other.id,
                            onClick = { targetDeckId = other.id }
                        )
                    }
                }
                GradientButton(
                    text = "Mover y eliminar mazo",
                    icon = Icons.Outlined.DriveFileMove,
                    enabled = targetDeckId != null,
                    onClick = { targetDeckId?.let(onReassignAndDelete) },
                    height = 50.dp,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reassign_and_delete_deck_button")
                )
            }
        } else {
            Text(
                text = "No hay otro mazo disponible para mover las tarjetas. Puedes cancelar y crear uno primero.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        OutlinedButton(
            onClick = onDeleteWithCards,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MissedCoralContainer.copy(alpha = 0.35f),
                contentColor = MissedCoral
            ),
            border = BorderStroke(1.dp, MissedCoral.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("force_delete_deck_with_cards_button")
        ) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Eliminar mazo y $cardCount ${if (cardCount == 1) "tarjeta" else "tarjetas"}",
                style = MaterialTheme.typography.labelLarge
            )
        }

        OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
            border = BorderStroke(1.dp, GlassBorderMid),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(stringResource(R.string.cancel), style = MaterialTheme.typography.labelLarge)
        }
    }
}

// ============================================================
// Feynman Topic Detail, Editor & Delete Dialogs
// ============================================================

@Composable
fun FeynmanTopicDetailDialog(
    topic: FeynmanTopicEntity,
    deckName: String?,
    subjectName: String,
    onPractice: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenHistory: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val points = remember(topic.keyPointsJson) { topic.keyPointsList() }

    GlassEditorDialogShell(
        title = topic.title,
        subtitle = "$subjectName · ${deckName ?: "Sin mazo"}",
        icon = Icons.Outlined.AutoAwesome,
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Puntos clave (${points.size})",
                style = MaterialTheme.typography.labelLarge,
                color = AccentCyan
            )
            points.forEachIndexed { idx, pt ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x520E1320))
                        .border(1.dp, GlassBorderMid, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${idx + 1}.", style = MaterialTheme.typography.labelMedium, color = AccentCyan)
                    Text(pt, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
            }
        }

        if (topic.lastExplanation.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x660E1320))
                    .border(1.dp, GlassBorderMid, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Tu última explicación", style = MaterialTheme.typography.labelLarge, color = SuccessMint)
                Text(topic.lastExplanation, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        topic.lastReviewedAt?.let { reviewed ->
            Text(
                text = "Última práctica: ${formatShortDate(reviewed)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary
            )
        }

        GradientButton(
            text = "Practicar con Feynman",
            icon = Icons.Outlined.PlayArrow,
            onClick = onPractice,
            height = 50.dp,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (onOpenHistory != null) {
            OutlinedButton(
                onClick = onOpenHistory,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentCyan),
                border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("topic_detail_history_button")
            ) {
                Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ver historial de explicaciones", style = MaterialTheme.typography.labelLarge)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDelete,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MissedCoral),
                border = BorderStroke(1.dp, MissedCoral.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.delete), style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onEdit,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentCyan),
                border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("topic_detail_edit_button")
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Editar", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun FeynmanTopicEditorDialog(
    topic: FeynmanTopicEntity,
    subjects: List<SubjectEntity>,
    decks: List<DeckEntity>,
    onSave: (title: String, deckId: Long?, subjectId: Long?, rawPoints: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(topic.title) }
    var subjectId by remember { mutableStateOf(topic.subjectId) }
    var deckId by remember { mutableStateOf(topic.deckId) }
    var rawPoints by remember { mutableStateOf(topic.keyPointsList().joinToString("\n")) }
    val detectedCount = remember(rawPoints) { rawPoints.lines().count { it.trim().isNotEmpty() } }

    GlassEditorDialogShell(
        title = "Editar tema Feynman",
        icon = Icons.Outlined.AutoAwesome,
        onDismiss = onDismiss
    ) {
        if (topic.lastExplanation.isNotBlank()) {
            Text(
                text = "Tu última explicación guardada y fecha de práctica se conservarán intactas.",
                style = MaterialTheme.typography.bodySmall,
                color = AccentCyan
            )
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.create_topic_title)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = editorFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_topic_title_input")
        )

        Text("Materia", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassPillChip(
                text = SubjectFilter.NO_SUBJECT_LABEL,
                selected = subjectId == null,
                onClick = { subjectId = null }
            )
            subjects.forEach { subject ->
                GlassPillChip(
                    text = subject.name,
                    selected = subjectId == subject.id,
                    onClick = { subjectId = subject.id }
                )
            }
        }

        Text("Mazo asociado", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassPillChip(
                text = "Sin mazo",
                selected = deckId == null,
                onClick = { deckId = null }
            )
            decks.forEach { deck ->
                GlassPillChip(
                    text = deck.name,
                    selected = deckId == deck.id,
                    onClick = { deckId = deck.id }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Puntos clave (uno por línea)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            if (detectedCount > 0) {
                GlassPillChip(text = "$detectedCount puntos", dotColor = AccentCyan)
            }
        }

        OutlinedTextField(
            value = rawPoints,
            onValueChange = { rawPoints = it },
            minLines = 4,
            maxLines = 9,
            shape = RoundedCornerShape(16.dp),
            colors = editorFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_topic_points_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                border = BorderStroke(1.dp, GlassBorderMid),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text(stringResource(R.string.cancel), style = MaterialTheme.typography.labelLarge)
            }
            GradientButton(
                text = "Guardar",
                enabled = title.isNotBlank() && detectedCount > 0,
                onClick = { onSave(title, deckId, subjectId, rawPoints) },
                height = 50.dp,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("editor_topic_save_button")
            )
        }
    }
}

@Composable
fun DeleteFeynmanTopicDialog(
    topic: FeynmanTopicEntity,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightElevated,
        title = { Text("¿Eliminar tema?", color = TextPrimary) },
        text = {
            Text(
                text = buildString {
                    append("Se eliminará el tema «${topic.title}» y sus puntos clave")
                    if (topic.lastExplanation.isNotBlank()) {
                        append(", junto con tu explicación guardada")
                    }
                    append(". Las flashcards ya creadas no se borrarán.")
                },
                color = TextSecondary
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_delete_topic_button")
            ) {
                Text(stringResource(R.string.delete), color = MissedCoral)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = TextSecondary)
            }
        }
    )
}

/**
 * Displays every saved version of a user's Feynman explanation for a topic,
 * along with the key points snapshot at the time. Never auto-grades explanations.
 */
@Composable
fun FeynmanHistoryDialog(
    topic: FeynmanTopicEntity,
    logs: List<FeynmanExplanationLogEntity>,
    onPractice: () -> Unit,
    onDismiss: () -> Unit
) {
    GlassEditorDialogShell(
        title = "Historial Feynman",
        subtitle = topic.title,
        icon = Icons.Outlined.History,
        onDismiss = onDismiss
    ) {
        if (logs.isEmpty()) {
            if (topic.lastExplanation.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x660E1320))
                        .border(1.dp, GlassBorderMid, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Explicación guardada previamente",
                        style = MaterialTheme.typography.labelLarge,
                        color = AccentCyan
                    )
                    topic.lastReviewedAt?.let { ts ->
                        Text(
                            text = formatShortDate(ts),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary
                        )
                    }
                    Text(
                        text = topic.lastExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Las nuevas explicaciones que guardes se agregarán al historial con su propia fecha.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary
                    )
                }
            } else {
                Text(
                    text = "Aún no hay explicaciones guardadas para este tema.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        } else {
            Text(
                text = "${logs.size} ${if (logs.size == 1) "explicación registrada" else "explicaciones registradas"} (de más reciente a más antigua).",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            logs.forEachIndexed { idx, entry ->
                val snapshotPoints = remember(entry.keyPointsSnapshotJson) { entry.keyPointsSnapshotList() }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x660E1320))
                        .border(
                            width = 1.dp,
                            color = if (idx == 0) AccentCyan.copy(alpha = 0.45f) else GlassBorderMid,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (idx == 0) "Versión actual" else "Versión #${logs.size - idx}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (idx == 0) AccentCyan else TextSecondary
                        )
                        Text(
                            text = formatShortDate(entry.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary
                        )
                    }
                    Text(
                        text = entry.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    if (snapshotPoints.isNotEmpty()) {
                        Text(
                            text = "Puntos clave en ese momento: ${snapshotPoints.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary
                        )
                    }
                }
            }
        }

        GradientButton(
            text = "Escribir nueva explicación",
            icon = Icons.Outlined.PlayArrow,
            onClick = onPractice,
            height = 50.dp,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
