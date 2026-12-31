package com.example.ui.components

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.SubjectEntity
import com.example.data.SubjectFilter
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

/**
 * Horizontal chip bar to filter by subject ("Todas", "Sin materia", and user subjects).
 * Optionally shows a manage icon button to open SubjectsDialog.
 */
@Composable
fun SubjectFilterRow(
    subjects: List<SubjectEntity>,
    activeFilter: Long,
    onSelectFilter: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onManageSubjects: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassPillChip(
                text = "Todas",
                selected = activeFilter == SubjectFilter.ALL,
                onClick = { onSelectFilter(SubjectFilter.ALL) },
                modifier = Modifier.testTag("subject_filter_all")
            )
            GlassPillChip(
                text = SubjectFilter.NO_SUBJECT_LABEL,
                selected = activeFilter == SubjectFilter.NONE,
                onClick = { onSelectFilter(SubjectFilter.NONE) },
                modifier = Modifier.testTag("subject_filter_none")
            )
            subjects.forEach { subject ->
                GlassPillChip(
                    text = subject.name,
                    selected = activeFilter == subject.id,
                    onClick = { onSelectFilter(subject.id) },
                    modifier = Modifier.testTag("subject_filter_${subject.id}")
                )
            }
        }

        if (onManageSubjects != null) {
            GlassIconTile(
                icon = Icons.Outlined.Tune,
                contentDescription = "Gestionar materias",
                tint = AccentCyan,
                size = 44.dp,
                onClick = onManageSubjects,
                modifier = Modifier.testTag("manage_subjects_button")
            )
        }
    }
}

/**
 * Dialog to create, rename, and delete subjects.
 * Deleting a subject keeps all decks and topics by moving them to "Sin materia".
 */
@Composable
fun SubjectsDialog(
    subjects: List<SubjectEntity>,
    onCreateSubject: (String) -> Unit,
    onRenameSubject: (SubjectEntity, String) -> Unit,
    onDeleteSubject: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var newSubjectName by remember { mutableStateOf("") }
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var editingName by remember { mutableStateOf("") }
    var subjectToDelete by remember { mutableStateOf<SubjectEntity?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val shape = RoundedCornerShape(28.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(MidnightElevated, MidnightSurface)),
                    shape
                )
                .border(1.dp, GlassBorderBright.copy(alpha = 0.25f), shape)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GradientIconTile(
                            icon = Icons.Outlined.Book,
                            contentDescription = null,
                            size = 40.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Materias",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("subjects_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = TextSecondary
                        )
                    }
                }

                // Add new subject row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = newSubjectName,
                        onValueChange = { newSubjectName = it },
                        placeholder = { Text("Nueva materia", color = TextTertiary) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = GlassBorderMid,
                            focusedContainerColor = Color(0x660E1320),
                            unfocusedContainerColor = Color(0x4D0E1320),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = AccentCyan
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_subject_input")
                    )
                    GradientIconTile(
                        icon = Icons.Outlined.Add,
                        contentDescription = "Añadir materia",
                        size = 48.dp,
                        onClick = {
                            if (newSubjectName.isNotBlank()) {
                                onCreateSubject(newSubjectName)
                                newSubjectName = ""
                            }
                        },
                        modifier = Modifier.testTag("add_subject_button")
                    )
                }

                Text(
                    text = "Al borrar una materia, sus mazos y temas pasan a «Sin materia».",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(subjects, key = { it.id }) { subject ->
                        val isEditing = editingSubject?.id == subject.id
                        val rowShape = RoundedCornerShape(16.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(Color(0x5C0E1320))
                                .border(1.dp, GlassBorderMid, rowShape)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isEditing) {
                                OutlinedTextField(
                                    value = editingName,
                                    onValueChange = { editingName = it },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AccentCyan,
                                        unfocusedBorderColor = GlassBorderMid,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        cursorColor = AccentCyan
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("edit_subject_input")
                                )
                                IconButton(
                                    onClick = {
                                        if (editingName.isNotBlank()) {
                                            onRenameSubject(subject, editingName)
                                            editingSubject = null
                                        }
                                    },
                                    modifier = Modifier.testTag("save_subject_edit_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Guardar",
                                        tint = AccentCyan
                                    )
                                }
                                IconButton(onClick = { editingSubject = null }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.cancel),
                                        tint = TextSecondary
                                    )
                                }
                            } else {
                                Text(
                                    text = subject.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        editingSubject = subject
                                        editingName = subject.name
                                    },
                                    modifier = Modifier.testTag("edit_subject_${subject.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Editar materia",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { subjectToDelete = subject },
                                    modifier = Modifier.testTag("delete_subject_${subject.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = MissedCoral.copy(alpha = 0.85f),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    subjectToDelete?.let { subject ->
        AlertDialog(
            onDismissRequest = { subjectToDelete = null },
            containerColor = MidnightElevated,
            title = { Text("¿Eliminar «${subject.name}»?", color = TextPrimary) },
            text = {
                Text(
                    "Los mazos y temas asignados a esta materia se conservarán y pasarán a «Sin materia».",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSubject(subject.id)
                        subjectToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.delete), color = MissedCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { subjectToDelete = null }) {
                    Text(stringResource(R.string.cancel), color = TextSecondary)
                }
            }
        )
    }
}

/**
 * Compact picker to reassign the subject of an existing deck or Feynman topic.
 */
@Composable
fun SubjectPickerDialog(
    title: String,
    subjects: List<SubjectEntity>,
    currentSubjectId: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightElevated,
        title = {
            Text(text = title, color = TextPrimary, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SubjectChoiceRow(
                    label = SubjectFilter.NO_SUBJECT_LABEL,
                    selected = currentSubjectId == null,
                    onClick = {
                        onSelect(null)
                        onDismiss()
                    }
                )
                subjects.forEach { subject ->
                    SubjectChoiceRow(
                        label = subject.name,
                        selected = currentSubjectId == subject.id,
                        onClick = {
                            onSelect(subject.id)
                            onDismiss()
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close), color = AccentCyan)
            }
        }
    )
}

@Composable
private fun SubjectChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) AccentCyan.copy(alpha = 0.16f) else Color(0x4D0E1320))
            .border(
                width = 1.dp,
                color = if (selected) AccentCyan.copy(alpha = 0.6f) else GlassBorderMid,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) AccentCyan else TextPrimary
        )
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = AccentCyan,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
