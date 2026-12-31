package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BackupPrefs
import com.example.data.DeckEntity
import com.example.data.StudyStatsSnapshot
import com.example.data.SubjectFilter
import com.example.ui.ReviewDeckStats
import com.example.ui.StudyUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GradientButton
import com.example.ui.components.GradientIconTile
import com.example.ui.components.SubjectFilterRow
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.DeckGradients
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.HighlightCardGradient
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.WarningAmber
import java.util.Calendar

@Composable
fun HomeScreen(
    uiState: StudyUiState,
    stats: StudyStatsSnapshot,
    isKeyboardOpen: Boolean,
    onOpenSearch: () -> Unit,
    onOpenBackup: () -> Unit,
    onQuickExport: () -> Unit,
    onSelectSubjectFilter: (Long) -> Unit,
    onManageSubjects: () -> Unit,
    onAssignDeckSubject: (Long, Long?) -> Unit,
    onStartReviewAll: () -> Unit,
    onOpenDeckDetail: (Long) -> Unit,
    onOpenDeckReview: (Long) -> Unit,
    onEditDeck: (DeckEntity) -> Unit,
    onRequestDeleteDeck: (DeckEntity, Int, Int) -> Unit,
    onOpenFeynman: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenPeriodsManager: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenSubjectDetail: (Long) -> Unit,
    onOpenCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showHeaderMenu by remember { mutableStateOf(false) }
    val archivedCount = uiState.archivedPeriodCards.size
    val greetingRes = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> R.string.home_greeting_morning
            in 12..18 -> R.string.home_greeting_afternoon
            else -> R.string.home_greeting_evening
        }
    }
    val bottomPadding = if (isKeyboardOpen) 24.dp else 128.dp
    val filteredDecks = uiState.filteredHomeDeckStats

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(greetingRes),
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    GlassIconTile(
                        icon = Icons.Outlined.Search,
                        contentDescription = "Buscar en Lumen",
                        tint = AccentCyan,
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_open_search_button")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    GlassIconTile(
                        icon = Icons.Outlined.SaveAlt,
                        contentDescription = stringResource(R.string.backup_title),
                        tint = AccentCyan,
                        onClick = onOpenBackup,
                        modifier = Modifier.testTag("open_backup_button")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box {
                        GlassIconTile(
                            icon = Icons.Outlined.MoreVert,
                            contentDescription = "Más opciones",
                            tint = AccentCyan,
                            onClick = { showHeaderMenu = true },
                            modifier = Modifier.testTag("home_menu_button")
                        )
                        DropdownMenu(
                            expanded = showHeaderMenu,
                            onDismissRequest = { showHeaderMenu = false },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MidnightElevated,
                            border = BorderStroke(1.dp, GlassBorderMid)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (archivedCount > 0) "Archivo ($archivedCount)" else "Archivo",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Archive,
                                        contentDescription = null,
                                        tint = AccentCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = {
                                    showHeaderMenu = false
                                    onOpenArchive()
                                },
                                modifier = Modifier.testTag("home_open_archive_button")
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Tutorial",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                        contentDescription = null,
                                        tint = AccentCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = {
                                    showHeaderMenu = false
                                    onOpenTutorial()
                                },
                                modifier = Modifier.testTag("home_open_tutorial_button")
                            )
                        }
                    }
                }
            }

            // Discreet 7-day backup reminder banner
            if (uiState.showBackupReminder) {
                item {
                    BackupReminderBanner(
                        lastExportedAt = uiState.lastExportedAt,
                        onExport = onQuickExport,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }

            // Hero Card: Current period integrated + Pending today
            item {
                PendingTodayHeroCard(
                    activePeriodName = uiState.activePeriod?.name,
                    onOpenPeriodsManager = onOpenPeriodsManager,
                    dueCount = uiState.totalDueToday,
                    box1 = uiState.box1Count,
                    box2 = uiState.box2Count,
                    box3 = uiState.box3Count,
                    totalCards = uiState.flashcards.size,
                    onStartReview = onStartReviewAll,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            // Decks Section Header + Subject Filter
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.home_decks_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        GlassPillChip(
                            text = "${filteredDecks.size} mazos",
                            selected = false
                        )
                    }

                    SubjectFilterRow(
                        subjects = uiState.subjects,
                        activeFilter = uiState.homeSubjectFilter,
                        onSelectFilter = onSelectSubjectFilter,
                        onManageSubjects = onManageSubjects
                    )
                }
            }

            // Decks Horizontal Carousel or Empty State
            if (filteredDecks.isEmpty()) {
                item {
                    val hasAnyDecks = uiState.deckStats.isNotEmpty()
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        contentPadding = PaddingValues(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Layers,
                                contentDescription = null,
                                tint = TextTertiary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (hasAnyDecks) "Sin mazos en esta materia" else "Aún no tienes mazos",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (hasAnyDecks) {
                                    "Asigna un mazo a esta materia o crea uno nuevo."
                                } else {
                                    "Crea tu primer mazo para organizar tus tarjetas y repasos diarios."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            GradientButton(
                                text = if (hasAnyDecks) "Ver todas las materias" else "Crear mi primer mazo",
                                icon = if (hasAnyDecks) null else Icons.Outlined.Add,
                                onClick = {
                                    if (hasAnyDecks) onSelectSubjectFilter(SubjectFilter.ALL) else onOpenCreate()
                                },
                                modifier = Modifier.testTag("empty_create_deck_button")
                            )
                        }
                    }
                }
            } else {
                item {
                    val carouselState = rememberLazyListState()
                    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = carouselState)
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val cardWidth = if (filteredDecks.size == 1) {
                            (maxWidth - 40.dp).coerceAtMost(360.dp)
                        } else {
                            ((maxWidth - 40.dp) * 0.78f).coerceIn(220.dp, 280.dp)
                        }

                        LazyRow(
                            state = carouselState,
                            flingBehavior = snapFlingBehavior,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_decks_carousel")
                        ) {
                            items(filteredDecks, key = { it.deck.id }) { deckStats ->
                                val linkedTopics = uiState.topics.count { it.deckId == deckStats.deck.id }
                                DeckCompactCard(
                                    stats = deckStats,
                                    onOpenDetail = { onOpenDeckDetail(deckStats.deck.id) },
                                    onOpenReview = { onOpenDeckReview(deckStats.deck.id) },
                                    onEdit = { onEditDeck(deckStats.deck) },
                                    onRequestDelete = {
                                        onRequestDeleteDeck(deckStats.deck, deckStats.totalCards, linkedTopics)
                                    },
                                    modifier = Modifier.width(cardWidth)
                                )
                            }
                        }
                    }
                }
            }

            // Reused Overview Summary Card from StatsScreen with arrow to open full Progress
            item {
                OverviewSummaryCard(
                    stats = stats,
                    onOpenFullStats = onOpenStats,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
private fun BackupReminderBanner(
    lastExportedAt: Long,
    onExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val days = BackupPrefs.daysSinceExport(lastExportedAt)
    val message = if (days < 0) {
        "Aún no has exportado una copia de seguridad."
    } else {
        "Hace $days días que no exportas tu respaldo."
    }

    GlassCard(
        shape = RoundedCornerShape(20.dp),
        borderBrush = Brush.linearGradient(
            listOf(WarningAmber.copy(alpha = 0.45f), GlassBorderMid)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("backup_reminder_banner")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = null,
                tint = WarningAmber,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.weight(1f)
            )
            GradientButton(
                text = "Exportar",
                onClick = onExport,
                height = 48.dp,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("reminder_export_button")
            )
        }
    }
}

@Composable
private fun PendingTodayHeroCard(
    activePeriodName: String?,
    onOpenPeriodsManager: () -> Unit,
    dueCount: Int,
    box1: Int,
    box2: Int,
    box3: Int,
    totalCards: Int,
    onStartReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val periodShape = RoundedCornerShape(12.dp)
    val cleanPeriodName = activePeriodName?.trim()?.takeIf { it.isNotEmpty() }
    val periodLabel = cleanPeriodName ?: "Sin período"
    val hasActivePeriod = cleanPeriodName != null

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        brush = HighlightCardGradient,
        borderBrush = Brush.linearGradient(
            listOf(AccentCyan.copy(alpha = 0.55f), GlassBorderBright.copy(alpha = 0.25f), AccentIndigo.copy(alpha = 0.45f))
        ),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top row: "Pendientes hoy" on the left + real active period name aligned right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_pending_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1.05f, fill = false)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .minimumInteractiveComponentSize()
                        .clip(periodShape)
                        .clickable(
                            onClickLabel = "Abrir Períodos",
                            onClick = onOpenPeriodsManager
                        )
                        .testTag("home_open_periods_button"),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .background(Color(0x520E1320), periodShape)
                            .border(
                                width = 1.dp,
                                color = if (hasActivePeriod) AccentCyan.copy(alpha = 0.35f) else GlassBorderMid,
                                shape = periodShape
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = if (hasActivePeriod) AccentCyan else TextTertiary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = periodLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasActivePeriod) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (dueCount > 0) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = dueCount.toString(),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = 46.sp,
                                    lineHeight = 48.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (dueCount == 1) "tarjeta" else "tarjetas",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.home_pending_all_done),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.home_pending_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                if (dueCount == 0 && totalCards > 0) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = SuccessMint,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x5C0E1320))
                    .border(1.dp, GlassBorderMid, RoundedCornerShape(18.dp))
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                BoxCounterPill(label = stringResource(R.string.box_daily), count = box1, color = AccentCyan)
                BoxCounterPill(label = stringResource(R.string.box_three_days), count = box2, color = WarningAmber)
                BoxCounterPill(label = stringResource(R.string.box_weekly), count = box3, color = SuccessMint)
            }

            Spacer(modifier = Modifier.height(20.dp))

            GradientButton(
                text = if (dueCount > 0) stringResource(R.string.home_start_review) else stringResource(R.string.review_practice_all),
                icon = Icons.Outlined.PlayArrow,
                onClick = onStartReview,
                enabled = totalCards > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_start_review_button")
            )
        }
    }
}

@Composable
private fun BoxCounterPill(
    label: String,
    count: Int,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(color, CircleShape)
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun DeckCompactCard(
    stats: ReviewDeckStats,
    onOpenDetail: () -> Unit,
    onOpenReview: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCardMenu by remember { mutableStateOf(false) }
    val gradientColors = DeckGradients[stats.deck.colorIndex.coerceIn(0, DeckGradients.lastIndex)]

    GlassCard(
        onClick = onOpenDetail,
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 6.dp, bottom = 10.dp),
        modifier = modifier
            .heightIn(min = 172.dp)
            .testTag("deck_card_${stats.deck.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 150.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top row: icon, deck name, overflow menu (Editar / Borrar)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GradientIconTile(
                        icon = Icons.Outlined.Layers,
                        contentDescription = null,
                        size = 38.dp,
                        gradientColors = gradientColors
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stats.deck.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    IconButton(
                        onClick = { showCardMenu = true },
                        modifier = Modifier.testTag("deck_menu_${stats.deck.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Opciones del mazo",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showCardMenu,
                        onDismissRequest = { showCardMenu = false },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MidnightElevated,
                        border = BorderStroke(1.dp, GlassBorderMid)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Editar",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = AccentCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showCardMenu = false
                                onEdit()
                            },
                            modifier = Modifier.testTag("edit_deck_${stats.deck.id}")
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Borrar",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MissedCoral
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = MissedCoral,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showCardMenu = false
                                onRequestDelete()
                            },
                            modifier = Modifier.testTag("delete_deck_${stats.deck.id}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Middle row: pending count + total count (wraps cleanly on narrow widths / large fonts)
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                GlassPillChip(
                    text = if (stats.dueCards > 0) "${stats.dueCards} pendientes" else "Al día",
                    dotColor = if (stats.dueCards > 0) AccentCyan else SuccessMint
                )
                Text(
                    text = "${stats.totalCards} tarjetas",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom row: Repasar action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenReview)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("deck_review_action_${stats.deck.id}")
                ) {
                    Text(
                        text = "Repasar",
                        style = MaterialTheme.typography.labelLarge,
                        color = AccentCyan
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = "Repasar mazo",
                        tint = AccentCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
