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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.School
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AcademicPeriodEntity
import com.example.data.AcademicPeriodStatus
import com.example.data.PeriodDeleteStats
import com.example.data.SubjectEntity
import com.example.data.SubjectStatus
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class ConnectionModalMode(val title: String) {
    PREREQUISITE_NEEDED("Añadir prerrequisito"),
    PREREQUISITE_UNLOCKS("Es prerrequisito de…"),
    COREQUISITE("Añadir correquisito"),
    STUDY_LINK("Vincular para estudiar")
}

private fun academicFieldColors() = @Composable {
    OutlinedTextFieldDefaults.colors(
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
}

internal fun formatOptionalPeriodDate(millis: Long?): String {
    if (millis == null) return ""
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(millis))
}

internal fun formatPeriodDateHuman(millis: Long?): String {
    if (millis == null) return ""
    val fmt = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("es")).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(millis))
}

private fun parseOptionalIsoDate(raw: String): Result<Long?> = runCatching {
    val clean = raw.trim()
    if (clean.isEmpty()) return@runCatching null
    require(Regex("""^\d{4}-\d{2}-\d{2}$""").matches(clean)) {
        "Usa el formato AAAA-MM-DD (ej. 2026-08-15)."
    }
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false
        timeZone = TimeZone.getTimeZone("UTC")
    }
    fmt.parse(clean)?.time ?: error("Fecha inválida.")
}

@Composable
fun AcademicPeriodEditorDialog(
    editingPeriod: AcademicPeriodEntity?,
    onSave: (name: String, year: Int?, startDate: Long?, endDate: Long?, status: AcademicPeriodStatus) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(editingPeriod?.id) { mutableStateOf(editingPeriod?.name.orEmpty()) }
    var yearText by remember(editingPeriod?.id) { mutableStateOf(editingPeriod?.year?.toString().orEmpty()) }
    var startText by remember(editingPeriod?.id) { mutableStateOf(formatOptionalPeriodDate(editingPeriod?.startDate)) }
    var endText by remember(editingPeriod?.id) { mutableStateOf(formatOptionalPeriodDate(editingPeriod?.endDate)) }
    var selectedStatus by remember(editingPeriod?.id) {
        mutableStateOf(editingPeriod?.periodStatus() ?: AcademicPeriodStatus.PLANNED)
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
                .background(Brush.verticalGradient(listOf(MidnightElevated, MidnightSurface)), shape)
                .border(1.dp, GlassBorderBright.copy(alpha = 0.25f), shape)
                .padding(22.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GradientIconTile(icon = Icons.Outlined.CalendarMonth, contentDescription = null, size = 40.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (editingPeriod == null) "Nuevo período" else "Editar período",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close), tint = TextSecondary)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("Nombre del período") },
                    placeholder = { Text("Ej. 2026 - Semestre 1", color = TextTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = academicFieldColors()(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("period_name_input")
                )

                OutlinedTextField(
                    value = yearText,
                    onValueChange = {
                        yearText = it.filter { ch -> ch.isDigit() }.take(4)
                        errorMsg = null
                    },
                    label = { Text("Año (opcional)") },
                    placeholder = { Text("Ej. 2026", color = TextTertiary) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    colors = academicFieldColors()(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("period_year_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = startText,
                        onValueChange = {
                            startText = it
                            errorMsg = null
                        },
                        label = { Text("Inicio (opc.)") },
                        placeholder = { Text("AAAA-MM-DD", color = TextTertiary) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = academicFieldColors()(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endText,
                        onValueChange = {
                            endText = it
                            errorMsg = null
                        },
                        label = { Text("Fin (opc.)") },
                        placeholder = { Text("AAAA-MM-DD", color = TextTertiary) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = academicFieldColors()(),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (editingPeriod == null) {
                    Text("Estado inicial", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AcademicPeriodStatus.entries.forEach { st ->
                            GlassPillChip(
                                text = st.label,
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                modifier = Modifier.testTag("period_status_${st.name.lowercase()}")
                            )
                        }
                    }
                }

                errorMsg?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MissedCoral)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GlassBorderMid),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    GradientButton(
                        text = "Guardar",
                        onClick = {
                            val cleanName = name.trim()
                            if (cleanName.isEmpty()) {
                                errorMsg = "Escribe un nombre para el período."
                                return@GradientButton
                            }
                            val parsedYear = yearText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
                            val startRes = parseOptionalIsoDate(startText)
                            val endRes = parseOptionalIsoDate(endText)
                            val startMs = startRes.getOrElse {
                                errorMsg = it.message ?: "Fecha de inicio inválida."
                                return@GradientButton
                            }
                            val endMs = endRes.getOrElse {
                                errorMsg = it.message ?: "Fecha de fin inválida."
                                return@GradientButton
                            }
                            if (startMs != null && endMs != null && startMs > endMs) {
                                errorMsg = "La fecha de inicio no puede ser posterior al fin."
                                return@GradientButton
                            }
                            onSave(cleanName, parsedYear, startMs, endMs, selectedStatus)
                        },
                        height = 50.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("period_save_button")
                    )
                }
            }
        }
    }
}

@Composable
fun PeriodSwitchConfirmDialog(
    currentActive: AcademicPeriodEntity,
    targetPeriod: AcademicPeriodEntity,
    onConfirm: (AcademicPeriodStatus) -> Unit,
    onCancel: () -> Unit
) {
    var previousTargetStatus by remember { mutableStateOf(AcademicPeriodStatus.FINISHED) }
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = MidnightElevated,
        icon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = WarningAmber) },
        title = { Text("Cambiar período activo", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Solo puede haber un período activo a la vez. «${currentActive.name}» dejará de estar activo al activar «${targetPeriod.name}».",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    "Estado para «${currentActive.name}»:",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPillChip(
                        text = AcademicPeriodStatus.FINISHED.label,
                        selected = previousTargetStatus == AcademicPeriodStatus.FINISHED,
                        onClick = { previousTargetStatus = AcademicPeriodStatus.FINISHED }
                    )
                    GlassPillChip(
                        text = AcademicPeriodStatus.ARCHIVED.label,
                        selected = previousTargetStatus == AcademicPeriodStatus.ARCHIVED,
                        onClick = { previousTargetStatus = AcademicPeriodStatus.ARCHIVED }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(previousTargetStatus) },
                modifier = Modifier.testTag("confirm_switch_period_button")
            ) {
                Text("Activar", color = AccentCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.cancel), color = TextSecondary)
            }
        }
    )
}

@Composable
fun DeletePeriodDialog(
    period: AcademicPeriodEntity,
    stats: PeriodDeleteStats,
    onDeleteKeepingSubjects: () -> Unit,
    onDeleteWithSubjects: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val shape = RoundedCornerShape(28.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(MidnightElevated, MidnightSurface)), shape)
                .border(1.dp, MissedCoral.copy(alpha = 0.4f), shape)
                .padding(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(WarningAmberContainer, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = WarningAmber)
                    }
                    Text(
                        text = "¿Eliminar «${period.name}»?",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (stats.subjectsCount > 0) {
                    Text(
                        text = "Este período contiene ${stats.subjectsCount} materias, ${stats.decksCount} mazos, ${stats.cardsCount} tarjetas y ${stats.topicsCount} temas Feynman.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "Archivarlo conserva la organización histórica. Si prefieres eliminarlo, elige qué hacer con sus materias:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    GradientButton(
                        text = "Conservar materias (sin período)",
                        onClick = onDeleteKeepingSubjects,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_period_keep_subjects")
                    )
                    OutlinedButton(
                        onClick = onDeleteWithSubjects,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MissedCoral.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MissedCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("delete_period_with_subjects")
                    ) {
                        Text("Eliminar período y sus materias")
                    }
                } else {
                    Text(
                        text = "Este período no tiene materias asignadas. Se eliminará definitivamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    GradientButton(
                        text = "Eliminar período",
                        onClick = onDeleteKeepingSubjects,
                        brush = Brush.linearGradient(listOf(WarningAmber, MissedCoral)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_empty_period_confirm")
                    )
                }

                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.cancel), color = TextSecondary)
                }
            }
        }
    }
}

@Composable
fun SubjectEditorDialog(
    editingSubject: SubjectEntity?,
    periods: List<AcademicPeriodEntity>,
    defaultPeriodId: Long?,
    onSave: (name: String, code: String?, description: String?, periodId: Long?, status: SubjectStatus) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(editingSubject?.id) { mutableStateOf(editingSubject?.name.orEmpty()) }
    var code by remember(editingSubject?.id) { mutableStateOf(editingSubject?.code.orEmpty()) }
    var description by remember(editingSubject?.id) { mutableStateOf(editingSubject?.description.orEmpty()) }
    var selectedPeriodId by remember(editingSubject?.id, defaultPeriodId) {
        mutableStateOf(editingSubject?.periodId ?: defaultPeriodId)
    }
    var selectedStatus by remember(editingSubject?.id) {
        mutableStateOf(editingSubject?.subjectStatus() ?: SubjectStatus.IN_PROGRESS)
    }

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
                .background(Brush.verticalGradient(listOf(MidnightElevated, MidnightSurface)), shape)
                .border(1.dp, GlassBorderBright.copy(alpha = 0.25f), shape)
                .padding(22.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GradientIconTile(icon = Icons.Outlined.School, contentDescription = null, size = 40.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (editingSubject == null) "Nueva materia" else "Editar materia",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close), tint = TextSecondary)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la materia") },
                    placeholder = { Text("Ej. Anatomía Humana", color = TextTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = academicFieldColors()(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_editor_name")
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Código (opcional)") },
                    placeholder = { Text("Ej. BIO-201", color = TextTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = academicFieldColors()(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    colors = academicFieldColors()(),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Período académico", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassPillChip(
                        text = "Sin período",
                        selected = selectedPeriodId == null,
                        onClick = { selectedPeriodId = null }
                    )
                    periods.forEach { p ->
                        GlassPillChip(
                            text = p.name,
                            dotColor = if (p.periodStatus() == AcademicPeriodStatus.ACTIVE) SuccessMint else null,
                            selected = selectedPeriodId == p.id,
                            onClick = { selectedPeriodId = p.id }
                        )
                    }
                }

                Text("Estado de la materia", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubjectStatus.entries.forEach { st ->
                        GlassPillChip(
                            text = st.label,
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st }
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GlassBorderMid),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    GradientButton(
                        text = "Guardar",
                        enabled = name.isNotBlank(),
                        onClick = {
                            onSave(name.trim(), code.trim().takeIf { it.isNotEmpty() }, description.trim().takeIf { it.isNotEmpty() }, selectedPeriodId, selectedStatus)
                        },
                        height = 50.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("subject_editor_save")
                    )
                }
            }
        }
    }
}

@Composable
fun AddConnectionDialog(
    mode: ConnectionModalMode,
    currentSubject: SubjectEntity,
    candidates: List<SubjectEntity>,
    periodNameById: Map<Long, String>,
    onConfirm: (selectedSubjectId: Long, noteOrLabel: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var noteText by remember { mutableStateOf("") }

    val (icon, helperText, noteLabel, accent) = when (mode) {
        ConnectionModalMode.PREREQUISITE_NEEDED -> Quadruple(
            Icons.Outlined.AccountTree,
            "La materia seleccionada debe cursarse antes que «${currentSubject.name}».",
            "Nota (opcional)",
            WarningAmber
        )
        ConnectionModalMode.PREREQUISITE_UNLOCKS -> Quadruple(
            Icons.Outlined.AccountTree,
            "«${currentSubject.name}» quedará marcada como prerrequisito de la materia que elijas.",
            "Nota (opcional)",
            WarningAmber
        )
        ConnectionModalMode.COREQUISITE -> Quadruple(
            Icons.Outlined.Hub,
            "Relación académica simétrica entre dos materias que deben cursarse juntas.",
            "Nota (opcional)",
            AccentIndigo
        )
        ConnectionModalMode.STUDY_LINK -> Quadruple(
            Icons.Outlined.Link,
            "Conexión personal para consultar contenidos entre materias sin duplicar tarjetas ni mazos.",
            "Motivo o etiqueta (opcional)",
            AccentCyan
        )
    }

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
                .background(Brush.verticalGradient(listOf(MidnightElevated, MidnightSurface)), shape)
                .border(1.dp, accent.copy(alpha = 0.35f), shape)
                .padding(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(accent.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(mode.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close), tint = TextSecondary)
                    }
                }

                Text(helperText, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                if (candidates.isEmpty()) {
                    Text(
                        "No hay otras materias disponibles para vincular. Crea primero otra materia.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningAmber
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(candidates, key = { it.id }) { candidate ->
                            val isSelected = selectedId == candidate.id
                            val pName = candidate.periodId?.let { periodNameById[it] }
                            val rowShape = RoundedCornerShape(14.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .background(if (isSelected) accent.copy(alpha = 0.18f) else Color(0x4D0E1320))
                                    .border(1.dp, if (isSelected) accent else GlassBorderMid, rowShape)
                                    .clickable { selectedId = candidate.id }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = candidate.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) accent else TextPrimary
                                    )
                                    Text(
                                        text = buildString {
                                            append(pName ?: "Sin período")
                                            if (!candidate.code.isNullOrBlank()) append(" · ${candidate.code}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextTertiary
                                    )
                                }
                                if (isSelected) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(noteLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = academicFieldColors()(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GlassBorderMid),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    GradientButton(
                        text = "Confirmar",
                        enabled = selectedId != null,
                        onClick = {
                            selectedId?.let { id ->
                                onConfirm(id, noteText.trim().takeIf { it.isNotEmpty() })
                            }
                        },
                        height = 50.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("connection_confirm_button")
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
