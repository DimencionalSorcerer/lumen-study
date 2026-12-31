package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AcademicPeriodEntity
import com.example.data.AcademicPeriodStatus
import com.example.data.SubjectEntity
import com.example.ui.PeriodCardUi
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GradientButton
import com.example.ui.components.formatPeriodDateHuman
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.HighlightCardGradient
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.WarningAmber

@Composable
fun AcademicPeriodsScreen(
    periodCards: List<PeriodCardUi>,
    unassignedSubjects: List<SubjectEntity>,
    onBack: () -> Unit,
    onCreatePeriod: () -> Unit,
    onEditPeriod: (AcademicPeriodEntity) -> Unit,
    onActivatePeriod: (AcademicPeriodEntity) -> Unit,
    onChangePeriodStatus: (Long, AcademicPeriodStatus) -> Unit,
    onRequestDeletePeriod: (AcademicPeriodEntity) -> Unit,
    onCreateSubjectInPeriod: (Long?) -> Unit,
    onOpenSubject: (Long) -> Unit,
    onOpenArchive: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .testTag("academic_periods_list"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassIconTile(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Volver",
                        onClick = onBack,
                        modifier = Modifier.testTag("periods_back_button")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Períodos académicos", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Solo puede existir un período activo", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    GlassIconTile(
                        icon = Icons.Outlined.Archive,
                        contentDescription = "Archivo académico",
                        tint = AccentCyan,
                        onClick = onOpenArchive,
                        modifier = Modifier.testTag("periods_open_archive_button")
                    )
                }
            }

            item {
                GradientButton(
                    text = "Crear período académico",
                    icon = Icons.Outlined.Add,
                    onClick = onCreatePeriod,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_period_button")
                )
            }

            if (periodCards.isEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(26.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(38.dp))
                            Text("Aún no tienes períodos", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "Crea un período académico para organizar tus materias por semestre, año o ciclo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(periodCards, key = { it.period.id }) { card ->
                    PeriodManagementCard(
                        card = card,
                        onEdit = { onEditPeriod(card.period) },
                        onActivate = { onActivatePeriod(card.period) },
                        onFinish = { onChangePeriodStatus(card.period.id, AcademicPeriodStatus.FINISHED) },
                        onArchive = { onChangePeriodStatus(card.period.id, AcademicPeriodStatus.ARCHIVED) },
                        onAddSubject = { onCreateSubjectInPeriod(card.period.id) },
                        onRequestDelete = { onRequestDeletePeriod(card.period) }
                    )
                }
            }

            if (unassignedSubjects.isNotEmpty()) {
                item {
                    Text(
                        text = "Materias sin período asignado",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(unassignedSubjects, key = { "unassigned_${it.id}" }) { subject ->
                    GlassCard(
                        onClick = { onOpenSubject(subject.id) },
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.School, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(subject.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("Toca para editar o asignar período", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodManagementCard(
    card: PeriodCardUi,
    onEdit: () -> Unit,
    onActivate: () -> Unit,
    onFinish: () -> Unit,
    onArchive: () -> Unit,
    onAddSubject: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val p = card.period
    val status = p.periodStatus()
    val statusColor = when (status) {
        AcademicPeriodStatus.ACTIVE -> SuccessMint
        AcademicPeriodStatus.PLANNED -> AccentCyan
        AcademicPeriodStatus.FINISHED -> WarningAmber
        AcademicPeriodStatus.ARCHIVED -> TextTertiary
    }
    val dateRange = buildString {
        val s = formatPeriodDateHuman(p.startDate)
        val e = formatPeriodDateHuman(p.endDate)
        if (p.year != null) append("${p.year}")
        if (s.isNotEmpty() || e.isNotEmpty()) {
            if (isNotEmpty()) append(" · ")
            append(
                when {
                    s.isNotEmpty() && e.isNotEmpty() -> "$s — $e"
                    s.isNotEmpty() -> "Desde $s"
                    else -> "Hasta $e"
                }
            )
        }
    }

    GlassCard(
        shape = RoundedCornerShape(24.dp),
        brush = if (status == AcademicPeriodStatus.ACTIVE) HighlightCardGradient else com.example.ui.theme.GlassCardBrush,
        borderBrush = Brush.linearGradient(
            listOf(
                if (status == AcademicPeriodStatus.ACTIVE) SuccessMint.copy(alpha = 0.55f) else GlassBorderMid,
                if (status == AcademicPeriodStatus.ACTIVE) AccentIndigo.copy(alpha = 0.35f) else GlassBorderMid
            )
        ),
        contentPadding = PaddingValues(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("period_card_${p.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    GlassPillChip(text = status.label, dotColor = statusColor)
                    Text(p.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    if (dateRange.isNotEmpty()) {
                        Text(dateRange, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    } else {
                        Text("Sin fechas definidas", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_period_${p.id}")) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Editar período", tint = TextSecondary, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onRequestDelete, modifier = Modifier.testTag("delete_period_${p.id}")) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar período", tint = MissedCoral.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("${card.subjectCount} materias", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text("${card.deckCount} mazos", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text("${card.cardCount} tarjetas", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text("${card.reviewCount} rev.", style = MaterialTheme.typography.bodySmall, color = AccentCyan)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (status != AcademicPeriodStatus.ACTIVE) {
                    GlassPillChip(
                        text = "Activar",
                        dotColor = SuccessMint,
                        onClick = onActivate,
                        modifier = Modifier.testTag("activate_period_${p.id}")
                    )
                }
                if (status == AcademicPeriodStatus.ACTIVE) {
                    GlassPillChip(
                        text = "Finalizar",
                        dotColor = WarningAmber,
                        onClick = onFinish,
                        modifier = Modifier.testTag("finish_period_${p.id}")
                    )
                }
                if (status != AcademicPeriodStatus.ARCHIVED) {
                    GlassPillChip(
                        text = "Archivar",
                        dotColor = TextTertiary,
                        onClick = onArchive,
                        modifier = Modifier.testTag("archive_period_${p.id}")
                    )
                }
                GlassPillChip(
                    text = "+ Materia",
                    dotColor = AccentCyan,
                    onClick = onAddSubject,
                    modifier = Modifier.testTag("add_subject_in_period_${p.id}")
                )
            }
        }
    }
}
