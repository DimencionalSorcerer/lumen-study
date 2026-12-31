package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AcademicPeriodStatus
import com.example.data.StudyLinkEntity
import com.example.data.SubjectEntity
import com.example.ui.PeriodCardUi
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPillChip
import com.example.ui.components.formatPeriodDateHuman
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.WarningAmber

@Composable
fun AcademicArchiveScreen(
    archivedPeriods: List<PeriodCardUi>,
    allSubjects: List<SubjectEntity>,
    studyLinks: List<StudyLinkEntity>,
    onBack: () -> Unit,
    onOpenSubject: (Long) -> Unit,
    onOpenPeriodStats: (Long) -> Unit,
    onReactivatePeriod: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .testTag("academic_archive_list"),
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
                        modifier = Modifier.testTag("archive_back_button")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Archivo académico", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Períodos finalizados y archivados", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }

            if (archivedPeriods.isEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(28.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Archive, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(40.dp))
                            Text("Archivo vacío", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "Cuando finalices o archives un período, sus materias, tarjetas e historial permanecerán accesibles aquí sin borrarse.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(archivedPeriods, key = { it.period.id }) { card ->
                    val periodSubjects = allSubjects.filter { it.periodId == card.period.id }
                    val status = card.period.periodStatus()
                    val dateRange = buildString {
                        val s = formatPeriodDateHuman(card.period.startDate)
                        val e = formatPeriodDateHuman(card.period.endDate)
                        if (card.period.year != null) append("${card.period.year}")
                        if (s.isNotEmpty() || e.isNotEmpty()) {
                            if (isNotEmpty()) append(" · ")
                            append(if (s.isNotEmpty() && e.isNotEmpty()) "$s — $e" else s.ifEmpty { e })
                        }
                    }

                    GlassCard(
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("archive_period_${card.period.id}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    GlassPillChip(
                                        text = status.label,
                                        dotColor = if (status == AcademicPeriodStatus.FINISHED) WarningAmber else TextTertiary
                                    )
                                    Text(card.period.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    if (dateRange.isNotEmpty()) {
                                        Text(dateRange, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("${card.subjectCount} materias", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text("${card.cardCount} tarjetas", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text("${card.reviewCount} revisiones", style = MaterialTheme.typography.bodySmall, color = AccentCyan)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassPillChip(
                                    text = "Estadísticas",
                                    dotColor = AccentCyan,
                                    onClick = { onOpenPeriodStats(card.period.id) }
                                )
                                GlassPillChip(
                                    text = "Reactivar",
                                    onClick = { onReactivatePeriod(card.period.id) }
                                )
                            }

                            if (periodSubjects.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("Materias del período", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                periodSubjects.forEach { subj ->
                                    val linksCount = studyLinks.count {
                                        it.sourceSubjectId == subj.id || it.targetSubjectId == subj.id
                                    }
                                    GlassCard(
                                        onClick = { onOpenSubject(subj.id) },
                                        shape = RoundedCornerShape(16.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Outlined.School, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(subj.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Text(subj.subjectStatus().label, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                                                    if (linksCount > 0) {
                                                        Icon(Icons.Outlined.Link, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(12.dp))
                                                        Text("$linksCount vínc.", style = MaterialTheme.typography.labelSmall, color = AccentCyan)
                                                    }
                                                }
                                            }
                                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Abrir materia", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
