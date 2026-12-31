package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AcademicPeriodEntity
import com.example.data.AcademicPeriodStatus
import com.example.data.AttentionCardSummary
import com.example.data.DailyActivityBucket
import com.example.data.FeynmanTopicHistorySummary
import com.example.data.PeriodProgressStats
import com.example.data.RecentReviewItem
import com.example.data.StatsScopeFilter
import com.example.data.StudyStatsSnapshot
import com.example.data.SubjectEntity
import com.example.data.SubjectProgressStats
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPillChip
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.HighlightCardGradient
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.MissedCoralContainer
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.SuccessMintContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatStatsDate(millis: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("es"))
    return formatter.format(Date(millis))
}

private fun formatStatsDateTime(millis: Long): String {
    val formatter = SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("es"))
    return formatter.format(Date(millis))
}

@Composable
fun StatsScreen(
    stats: StudyStatsSnapshot,
    periods: List<AcademicPeriodEntity>,
    subjects: List<SubjectEntity>,
    activeScopeFilter: StatsScopeFilter,
    onSelectScopeFilter: (StatsScopeFilter) -> Unit,
    isKeyboardOpen: Boolean,
    onBack: () -> Unit,
    onOpenTopicHistory: (Long) -> Unit,
    onOpenDeckFromCard: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val bottomPadding = if (isKeyboardOpen) 24.dp else 40.dp

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .testTag("stats_screen_list"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassIconTile(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Volver a Inicio",
                        onClick = onBack,
                        modifier = Modifier.testTag("stats_back_button")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Progreso y estadísticas",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = stats.scopeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = AccentCyan
                        )
                    }
                }
            }

            // Scope filter row (Todo / Período / Materia)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassPillChip(
                            text = "Todo acumulado",
                            selected = activeScopeFilter == StatsScopeFilter.All,
                            onClick = { onSelectScopeFilter(StatsScopeFilter.All) },
                            modifier = Modifier.testTag("stats_filter_all")
                        )
                        periods.forEach { p ->
                            val isActive = p.periodStatus() == AcademicPeriodStatus.ACTIVE
                            GlassPillChip(
                                text = if (isActive) "${p.name} (actual)" else p.name,
                                dotColor = if (isActive) SuccessMint else null,
                                selected = activeScopeFilter == StatsScopeFilter.Period(p.id),
                                onClick = { onSelectScopeFilter(StatsScopeFilter.Period(p.id)) },
                                modifier = Modifier.testTag("stats_filter_period_${p.id}")
                            )
                        }
                    }
                    if (subjects.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            subjects.forEach { s ->
                                GlassPillChip(
                                    text = s.name,
                                    selected = activeScopeFilter == StatsScopeFilter.Subject(s.id),
                                    onClick = { onSelectScopeFilter(StatsScopeFilter.Subject(s.id)) },
                                    modifier = Modifier.testTag("stats_filter_subject_${s.id}")
                                )
                            }
                        }
                    }
                }
            }

            // 1. Resumen general (Actividad)
            item {
                OverviewSummaryCard(stats = stats)
            }

            // 1b. Resumen por período académico (solo en vista total)
            if (activeScopeFilter == StatsScopeFilter.All && stats.periodStats.isNotEmpty()) {
                item {
                    SectionHeading(
                        title = "Por período académico",
                        subtitle = "Separación clara entre período actual y anteriores"
                    )
                }
                items(stats.periodStats, key = { "pstat_${it.period.id}" }) { pStat ->
                    PeriodSummaryCard(
                        stat = pStat,
                        onClick = { onSelectScopeFilter(StatsScopeFilter.Period(pStat.period.id)) }
                    )
                }
            }

            // 2. Constancia de estudio (Rachas, 7 días y mapa de calor 30 días)
            item {
                ConsistencyCard(stats = stats)
            }

            // 3. Distribución de tarjetas por caja Leitner
            item {
                LeitnerDistributionCard(stats = stats)
            }

            // 4. Progreso por materia
            item {
                SectionHeading(
                    title = "Progreso por materia",
                    subtitle = "Actividad histórica atribuida a la materia del momento"
                )
            }

            if (stats.subjectStats.isEmpty()) {
                item {
                    EmptyStatsNote("Aún no hay materias ni actividad registrada.")
                }
            } else {
                items(stats.subjectStats, key = { it.subjectId ?: -1000L }) { subject ->
                    SubjectProgressCard(subject = subject)
                }
            }

            // 5. Tarjetas que necesitan más atención (si existen)
            if (stats.attentionCards.isNotEmpty()) {
                item {
                    SectionHeading(
                        title = "Necesitan más atención",
                        subtitle = "Tarjetas en Caja 1 con fallos registrados"
                    )
                }
                items(stats.attentionCards, key = { "att_${it.card.id}" }) { item ->
                    AttentionCardRow(
                        item = item,
                        onClick = { onOpenDeckFromCard(item.card.deckId, item.card.id) }
                    )
                }
            }

            // 6. Actividad reciente
            item {
                SectionHeading(
                    title = "Actividad reciente",
                    subtitle = "Últimas revisiones respondidas"
                )
            }

            if (stats.recentReviews.isEmpty()) {
                item {
                    EmptyStatsNote(
                        "Todavía no hay revisiones registradas. Las respuestas de repaso aparecerán aquí automáticamente."
                    )
                }
            } else {
                items(stats.recentReviews, key = { "rev_${it.log.id}" }) { item ->
                    RecentReviewRow(item = item)
                }
            }

            // 7. Historial Feynman
            item {
                SectionHeading(
                    title = "Historial Feynman",
                    subtitle = "${stats.totalTopics} temas · ${stats.totalExplanations} explicaciones guardadas"
                )
            }

            if (stats.feynmanHistory.isEmpty()) {
                item {
                    EmptyStatsNote("Aún no has creado temas Feynman.")
                }
            } else {
                items(stats.feynmanHistory, key = { "fey_${it.topic.id}" }) { summary ->
                    FeynmanHistoryRow(
                        summary = summary,
                        onOpenHistory = { onOpenTopicHistory(summary.topic.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary
            )
        }
    }
}

@Composable
private fun EmptyStatsNote(message: String) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(18.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
internal fun OverviewSummaryCard(
    stats: StudyStatsSnapshot,
    onOpenFullStats: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (onOpenFullStats != null) "home_overview_summary_card" else "stats_overview_card"),
        shape = RoundedCornerShape(28.dp),
        brush = HighlightCardGradient,
        borderBrush = Brush.linearGradient(
            listOf(AccentCyan.copy(alpha = 0.5f), GlassBorderBright.copy(alpha = 0.2f), AccentIndigo.copy(alpha = 0.4f))
        ),
        contentPadding = PaddingValues(22.dp),
        onClick = onOpenFullStats
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val accuracyPill: @Composable () -> Unit = {
                GlassPillChip(
                    text = stats.accuracyPercent?.let { "$it% aciertos" } ?: "Sin datos",
                    dotColor = when {
                        stats.accuracyPercent == null -> TextTertiary
                        stats.accuracyPercent >= 75 -> SuccessMint
                        stats.accuracyPercent >= 50 -> WarningAmber
                        else -> MissedCoral
                    }
                )
            }

            if (onOpenFullStats != null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timeline,
                                contentDescription = null,
                                tint = AccentCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Resumen general",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onOpenFullStats,
                            modifier = Modifier.testTag("home_open_stats_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = "Abrir progreso completo",
                                tint = AccentCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    accuracyPill()
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timeline,
                            contentDescription = null,
                            tint = AccentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Resumen general",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    accuracyPill()
                }
            }

            // Key activity counters
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    value = stats.totalReviews.toString(),
                    label = "Revisiones",
                    color = AccentCyan,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    value = stats.uniqueCardsReviewed.toString(),
                    label = "Tarjetas únicas",
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    value = stats.correctReviews.toString(),
                    label = "Correctas",
                    color = SuccessMint,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    value = stats.incorrectReviews.toString(),
                    label = "Incorrectas",
                    color = MissedCoral,
                    modifier = Modifier.weight(1f)
                )
            }

            if (stats.totalReviews > 0) {
                // Visual accuracy proportion bar
                val correctFraction = stats.correctReviews.toFloat() / stats.totalReviews.toFloat()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(Color(0x520E1320))
                    ) {
                        if (correctFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(correctFraction)
                                    .fillMaxHeight()
                                    .background(SuccessMint)
                            )
                        }
                        val wrongFraction = (1f - correctFraction).coerceAtLeast(0f)
                        if (wrongFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(wrongFraction)
                                    .fillMaxHeight()
                                    .background(MissedCoral.copy(alpha = 0.85f))
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append("Calculado sobre ${stats.totalReviews} revisiones registradas")
                            if (stats.reviewsFromDeletedCards > 0) {
                                append(" (${stats.reviewsFromDeletedCards} de tarjetas ya eliminadas)")
                            }
                            append(".")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary
                    )
                }
            } else {
                Text(
                    text = "El porcentaje de aciertos aparecerá tras responder tu primera tarjeta.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x660E1320))
            .border(1.dp, GlassBorderMid, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ConsistencyCard(stats: StudyStatsSnapshot) {
    val weekTotal = stats.last7Days.sumOf { it.totalActivity }
    val monthTotal = stats.last30Days.sumOf { it.totalActivity }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_consistency_card"),
        shape = RoundedCornerShape(26.dp),
        contentPadding = PaddingValues(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Constancia de estudio",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }

            // Streaks row (calm, non-gamified presentation)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    value = "${stats.currentStreakDays} d",
                    label = "Racha actual",
                    color = AccentCyan,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    value = "${stats.bestStreakDays} d",
                    label = "Mejor racha",
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    value = stats.activeDaysCount.toString(),
                    label = "Días activos",
                    color = SuccessMint,
                    modifier = Modifier.weight(1f)
                )
            }

            // Last 7 days bar chart (pure Compose)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Últimos 7 días",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Text(
                        text = "$weekTotal actividades",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary
                    )
                }
                WeeklyActivityBarChart(buckets = stats.last7Days)
            }

            // Last 30 days compact heatmap (6 x 5 grid)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Últimos 30 días",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Text(
                        text = "$monthTotal actividades",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary
                    )
                }
                ThirtyDayHeatmap(buckets = stats.last30Days)
                Text(
                    text = "Incluye revisiones de tarjetas y explicaciones Feynman guardadas.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary
                )
            }
        }
    }
}

@Composable
private fun WeeklyActivityBarChart(buckets: List<DailyActivityBucket>) {
    val maxCount = (buckets.maxOfOrNull { it.totalActivity } ?: 0).coerceAtLeast(1)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x520E1320))
            .border(1.dp, GlassBorderMid, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        buckets.forEach { bucket ->
            val fraction = if (bucket.totalActivity == 0) 0.06f
            else (bucket.totalActivity.toFloat() / maxCount.toFloat()).coerceIn(0.16f, 1f)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                if (bucket.totalActivity > 0) {
                    Text(
                        text = bucket.totalActivity.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = AccentCyan
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .fillMaxHeight(fraction)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (bucket.hasActivity) {
                                    Brush.verticalGradient(listOf(AccentCyan, AccentIndigo))
                                } else {
                                    Brush.verticalGradient(listOf(Color(0x33475569), Color(0x22334155)))
                                }
                            )
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = bucket.dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (bucket.hasActivity) TextPrimary else TextTertiary
                )
            }
        }
    }
}

@Composable
private fun ThirtyDayHeatmap(buckets: List<DailyActivityBucket>) {
    val rows = buckets.chunked(10)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x520E1320))
            .border(1.dp, GlassBorderMid, RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowItems.forEach { day ->
                    val cellColor = when (day.totalActivity) {
                        0 -> Color(0x29334155)
                        in 1..2 -> AccentBlue.copy(alpha = 0.35f)
                        in 3..6 -> AccentCyan.copy(alpha = 0.58f)
                        else -> AccentCyan.copy(alpha = 0.92f)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.15f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(cellColor)
                            .border(
                                width = 1.dp,
                                color = if (day.hasActivity) AccentCyan.copy(alpha = 0.3f) else GlassBorderMid,
                                shape = RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = day.dayOfMonth.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (day.totalActivity >= 3) Color(0xFF0E1320) else TextTertiary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeitnerDistributionCard(stats: StudyStatsSnapshot) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_leitner_card"),
        shape = RoundedCornerShape(26.dp),
        contentPadding = PaddingValues(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Layers,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Distribución por caja",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                GlassPillChip(
                    text = "${stats.dueCardsCount} pendientes",
                    dotColor = if (stats.dueCardsCount > 0) AccentCyan else SuccessMint
                )
            }

            if (stats.totalCards > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(Color(0x520E1320))
                ) {
                    if (stats.box1Count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(stats.box1Count.toFloat())
                                .fillMaxHeight()
                                .background(AccentCyan)
                        )
                    }
                    if (stats.box2Count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(stats.box2Count.toFloat())
                                .fillMaxHeight()
                                .background(WarningAmber)
                        )
                    }
                    if (stats.box3Count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(stats.box3Count.toFloat())
                                .fillMaxHeight()
                                .background(SuccessMint)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    value = stats.box1Count.toString(),
                    label = "Caja 1 · Diario",
                    color = AccentCyan,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    value = stats.box2Count.toString(),
                    label = "Caja 2 · 3 días",
                    color = WarningAmber,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    value = stats.box3Count.toString(),
                    label = "Caja 3 · Semanal",
                    color = SuccessMint,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Total en tu biblioteca: ${stats.totalCards} tarjetas · ${stats.totalTopics} temas Feynman.",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary
            )
        }
    }
}

@Composable
private fun SubjectProgressCard(subject: SubjectProgressStats) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_subject_${subject.subjectId ?: "none"}"),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.School,
                        contentDescription = null,
                        tint = if (subject.subjectId == null) TextTertiary else AccentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = subject.subjectName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassPillChip(
                    text = subject.accuracyPercent?.let { "$it% aciertos" } ?: "Sin repasos",
                    dotColor = when {
                        subject.accuracyPercent == null -> TextTertiary
                        subject.accuracyPercent >= 75 -> SuccessMint
                        subject.accuracyPercent >= 50 -> WarningAmber
                        else -> MissedCoral
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${subject.deckCount} mazos",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "${subject.cardCount} tarjetas",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "${subject.reviewCount} revisiones",
                    style = MaterialTheme.typography.bodySmall,
                    color = AccentCyan
                )
                Text(
                    text = "${subject.topicCount} temas",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (subject.cardCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color(0x520E1320))
                ) {
                    if (subject.box1Count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(subject.box1Count.toFloat())
                                .fillMaxHeight()
                                .background(AccentCyan)
                        )
                    }
                    if (subject.box2Count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(subject.box2Count.toFloat())
                                .fillMaxHeight()
                                .background(WarningAmber)
                        )
                    }
                    if (subject.box3Count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(subject.box3Count.toFloat())
                                .fillMaxHeight()
                                .background(SuccessMint)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "C1: ${subject.box1Count} · C2: ${subject.box2Count} · C3: ${subject.box3Count}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary
                )
                Text(
                    text = subject.lastActivityAt?.let { "Última: ${formatStatsDate(it)}" } ?: "Sin actividad",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary
                )
            }
        }
    }
}

@Composable
private fun AttentionCardRow(
    item: AttentionCardSummary,
    onClick: () -> Unit
) {
    GlassCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        borderBrush = Brush.linearGradient(listOf(MissedCoral.copy(alpha = 0.4f), GlassBorderMid)),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(MissedCoralContainer, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.PriorityHigh,
                    contentDescription = null,
                    tint = MissedCoral,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.card.front,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.deckName} · ${item.incorrectReviews} fallos de ${item.totalReviews}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MissedCoral
                )
            }
        }
    }
}

@Composable
private fun RecentReviewRow(item: RecentReviewItem) {
    val knewIt = item.log.knewIt
    val accent = if (knewIt) SuccessMint else MissedCoral
    val container = if (knewIt) SuccessMintContainer else MissedCoralContainer

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(container, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (knewIt) Icons.Outlined.CheckCircle else Icons.Outlined.Close,
                    contentDescription = if (knewIt) "La sabía" else "No la sabía",
                    tint = accent,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.cardFront ?: "Tarjeta eliminada",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.cardFront != null) TextPrimary else TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.subjectName} · Caja ${item.log.previousBox} → ${item.log.newBox}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Text(
                text = formatStatsDateTime(item.log.reviewedAt),
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary
            )
        }
    }
}

@Composable
private fun FeynmanHistoryRow(
    summary: FeynmanTopicHistorySummary,
    onOpenHistory: () -> Unit
) {
    GlassCard(
        onClick = onOpenHistory,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_feynman_${summary.topic.id}"),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        Brush.linearGradient(listOf(AccentCyan.copy(alpha = 0.25f), AccentIndigo.copy(alpha = 0.35f))),
                        RoundedCornerShape(12.dp)
                    )
                    .border(1.dp, AccentCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = summary.topic.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(summary.subjectName)
                        if (summary.deckName != null) append(" · ${summary.deckName}")
                        append(" · ")
                        append(
                            when {
                                summary.versionsCount > 0 -> "${summary.versionsCount} ${if (summary.versionsCount == 1) "versión" else "versiones"}"
                                summary.hasUnsavedLegacyOnly -> "1 explicación previa"
                                else -> "Sin explicaciones"
                            }
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                summary.lastExplanationAt?.let { ts ->
                    Text(
                        text = "Última: ${formatStatsDateTime(ts)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenHistory)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = "Ver historial Feynman",
                    tint = AccentCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun PeriodSummaryCard(
    stat: PeriodProgressStats,
    onClick: () -> Unit
) {
    val isActive = stat.period.periodStatus() == AcademicPeriodStatus.ACTIVE
    GlassCard(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        borderBrush = Brush.linearGradient(
            listOf(if (isActive) SuccessMint.copy(alpha = 0.45f) else GlassBorderMid, GlassBorderMid)
        ),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stat.period.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                GlassPillChip(
                    text = stat.period.periodStatus().label,
                    dotColor = if (isActive) SuccessMint else TextTertiary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("${stat.subjectCount} materias", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("${stat.cardCount} tarjetas", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("${stat.reviewCount} rev.", style = MaterialTheme.typography.labelSmall, color = AccentCyan)
                stat.accuracyPercent?.let { acc ->
                    Text("$acc% aciertos", style = MaterialTheme.typography.labelSmall, color = SuccessMint)
                }
            }
        }
    }
}

