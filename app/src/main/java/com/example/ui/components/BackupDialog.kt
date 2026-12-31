package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.BackupPrefs
import com.example.data.BackupSummary
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@Composable
fun BackupDialog(
    subjectsCount: Int,
    decksCount: Int,
    cardsCount: Int,
    topicsCount: Int,
    lastExportedAt: Long,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onDismiss: () -> Unit
) {
    val daysAgo = BackupPrefs.daysSinceExport(lastExportedAt)
    val statusText = when {
        daysAgo < 0 -> "Aún no has exportado una copia de seguridad."
        daysAgo == 0 -> "Último respaldo: hoy."
        daysAgo == 1 -> "Último respaldo: hace 1 día."
        else -> "Último respaldo: hace $daysAgo días."
    }
    val statusColor = if (BackupPrefs.shouldShowReminder(lastExportedAt)) WarningAmber else SuccessMint

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val shape = RoundedCornerShape(28.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(MidnightElevated, MidnightSurface)),
                    shape
                )
                .border(1.dp, GlassBorderBright.copy(alpha = 0.25f), shape)
                .padding(22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GradientIconTile(
                            icon = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            size = 40.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.backup_dialog_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("backup_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.backup_dialog_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = statusColor
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0x66121826))
                        .border(1.dp, GlassBorderMid, RoundedCornerShape(18.dp))
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryStat(value = subjectsCount.toString(), label = "Materias")
                    SummaryStat(value = decksCount.toString(), label = "Mazos")
                    SummaryStat(value = cardsCount.toString(), label = "Tarjetas")
                    SummaryStat(value = topicsCount.toString(), label = "Temas")
                }

                Spacer(modifier = Modifier.height(20.dp))
                GradientButton(
                    text = stringResource(R.string.backup_export),
                    icon = Icons.Outlined.Download,
                    onClick = onExportJson,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_json_button")
                )

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onImportJson,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentCyan),
                    border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("import_json_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.backup_import),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

/**
 * Confirmation dialog shown after a JSON backup passes validation and before
 * any local database records are replaced.
 */
@Composable
fun BackupImportConfirmDialog(
    incoming: BackupSummary,
    currentSubjects: Int,
    currentDecks: Int,
    currentCards: Int,
    currentTopics: Int,
    currentReviewLogs: Int = 0,
    currentExplanations: Int = 0,
    currentPeriods: Int = 0,
    currentRelations: Int = 0,
    currentStudyLinks: Int = 0,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val shape = RoundedCornerShape(28.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(MidnightElevated, MidnightSurface)),
                    shape
                )
                .border(1.dp, WarningAmber.copy(alpha = 0.4f), shape)
                .padding(22.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(WarningAmberContainer, RoundedCornerShape(12.dp))
                            .border(1.dp, WarningAmber.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Confirmar importación",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Respaldo Lumen v${incoming.version}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentCyan
                        )
                    }
                }

                Text(
                    text = buildString {
                        if (incoming.hasSubjectsSection) {
                            append("Se reemplazarán tus datos actuales en este dispositivo por los del archivo seleccionado.")
                        } else {
                            append("Este archivo v1 no incluye materias: se conservarán tus materias actuales y los mazos/temas importados quedarán en «Sin materia».")
                        }
                        if (!incoming.hasAcademicSection && incoming.hasSubjectsSection) {
                            append(" Este archivo no incluye períodos académicos; las materias se agruparán en «Período anterior a Lumen Fase 04» sin fechas inventadas.")
                        }
                        if (!incoming.hasHistorySection) {
                            append(" No contiene historial previo; no se crearán registros ficticios.")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                // Comparison card: Current vs Incoming
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0x66121826))
                        .border(1.dp, GlassBorderMid, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ComparisonHeaderRow()
                    ComparisonRow(
                        label = "Materias",
                        current = currentSubjects.toString(),
                        incoming = if (incoming.hasSubjectsSection) incoming.subjectsCount.toString() else "Conservar"
                    )
                    ComparisonRow(label = "Mazos", current = currentDecks.toString(), incoming = incoming.decksCount.toString())
                    ComparisonRow(label = "Tarjetas", current = currentCards.toString(), incoming = incoming.flashcardsCount.toString())
                    ComparisonRow(label = "Temas", current = currentTopics.toString(), incoming = incoming.topicsCount.toString())
                    ComparisonRow(
                        label = "Revisiones",
                        current = currentReviewLogs.toString(),
                        incoming = if (incoming.hasHistorySection) incoming.reviewLogsCount.toString() else "0 (sin historial)"
                    )
                    ComparisonRow(
                        label = "Explicaciones",
                        current = currentExplanations.toString(),
                        incoming = if (incoming.hasHistorySection) incoming.explanationLogsCount.toString() else "0 (sin historial)"
                    )
                    ComparisonRow(
                        label = "Períodos",
                        current = currentPeriods.toString(),
                        incoming = when {
                            incoming.hasAcademicSection -> incoming.academicPeriodsCount.toString()
                            incoming.hasSubjectsSection && incoming.subjectsCount > 0 -> "1 (migrado)"
                            incoming.hasSubjectsSection -> "0"
                            else -> "Conservar"
                        }
                    )
                    ComparisonRow(
                        label = "Relaciones",
                        current = currentRelations.toString(),
                        incoming = if (incoming.hasAcademicSection) incoming.curriculumRelationsCount.toString() else "0"
                    )
                    ComparisonRow(
                        label = "Enlaces",
                        current = currentStudyLinks.toString(),
                        incoming = if (incoming.hasAcademicSection) incoming.studyLinksCount.toString() else "0"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                        border = BorderStroke(1.dp, GlassBorderMid),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("confirm_import_cancel_button")
                    ) {
                        Text(text = stringResource(R.string.cancel), style = MaterialTheme.typography.labelLarge)
                    }
                    GradientButton(
                        text = "Reemplazar",
                        onClick = onConfirm,
                        height = 50.dp,
                        shape = RoundedCornerShape(16.dp),
                        brush = Brush.linearGradient(listOf(WarningAmber, MissedCoral)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_import_accept_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun ComparisonHeaderRow() {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Elemento",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.weight(1.4f)
        )
        Text(
            text = "Actual",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = "Respaldo",
            style = MaterialTheme.typography.labelSmall,
            color = AccentCyan,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ComparisonRow(label: String, current: String, incoming: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier.weight(1.4f)
        )
        Text(
            text = current,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = incoming,
            style = MaterialTheme.typography.labelMedium,
            color = AccentCyan,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = AccentCyan
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}
