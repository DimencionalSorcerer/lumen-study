package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DeckCardSortOrder
import com.example.data.DeckEntity
import com.example.data.FlashcardEntity
import com.example.data.SpacedRepetition
import com.example.ui.DeckDetailUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GradientButton
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.HighlightCardGradient
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.WarningAmber

@Composable
fun DeckDetailScreen(
    state: DeckDetailUiState,
    searchQuery: String,
    isKeyboardOpen: Boolean,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortOrderChange: (DeckCardSortOrder) -> Unit,
    onStartReview: (Long) -> Unit,
    onEditDeck: (DeckEntity) -> Unit,
    onRequestDeleteDeck: (DeckEntity, Int, Int) -> Unit,
    onCreateCard: (Long) -> Unit,
    onOpenCard: (FlashcardEntity) -> Unit,
    onEditCard: (FlashcardEntity) -> Unit,
    onDeleteCard: (FlashcardEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val bottomPadding = if (isKeyboardOpen) 24.dp else 40.dp

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        when (state) {
            DeckDetailUiState.Idle, DeckDetailUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    DeckDetailTopBar(title = "Cargando…", onBack = onBack)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = AccentCyan)
                            Text("Cargando mazo…", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }

            is DeckDetailUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    DeckDetailTopBar(title = "Mazo", onBack = onBack)
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(28.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = MissedCoral,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            GradientButton(text = "Volver", onClick = onBack, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            is DeckDetailUiState.Ready -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        DeckDetailTopBar(
                            title = state.deck.name,
                            subtitle = state.subjectName,
                            onBack = onBack,
                            onEdit = { onEditDeck(state.deck) },
                            onDelete = {
                                onRequestDeleteDeck(state.deck, state.totalCardsInDeck, state.linkedTopicsCount)
                            }
                        )
                    }

                    // Deck summary hero card
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(26.dp),
                            brush = HighlightCardGradient,
                            borderBrush = Brush.linearGradient(
                                listOf(
                                    AccentCyan.copy(alpha = 0.45f),
                                    GlassBorderBright.copy(alpha = 0.2f),
                                    AccentIndigo.copy(alpha = 0.4f)
                                )
                            ),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (state.deck.description.isNotBlank()) {
                                    Text(
                                        text = state.deck.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GlassPillChip(
                                        text = "${state.totalCardsInDeck} tarjetas",
                                        dotColor = AccentCyan
                                    )
                                    GlassPillChip(
                                        text = if (state.dueCardsInDeck > 0) "${state.dueCardsInDeck} pendientes" else "Al día",
                                        dotColor = if (state.dueCardsInDeck > 0) WarningAmber else SuccessMint
                                    )
                                    if (state.linkedTopicsCount > 0) {
                                        GlassPillChip(
                                            text = "${state.linkedTopicsCount} temas",
                                            dotColor = AccentIndigo
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GradientButton(
                                        text = "Repasar",
                                        icon = Icons.Outlined.PlayArrow,
                                        enabled = state.totalCardsInDeck > 0,
                                        onClick = { onStartReview(state.deck.id) },
                                        height = 48.dp,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("deck_detail_review_button")
                                    )
                                    GradientButton(
                                        text = "Tarjeta",
                                        icon = Icons.Outlined.Add,
                                        onClick = { onCreateCard(state.deck.id) },
                                        height = 48.dp,
                                        shape = RoundedCornerShape(16.dp),
                                        brush = Brush.linearGradient(listOf(Color(0xFF283755), Color(0xFF1F2B44))),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("deck_detail_add_card_button")
                                    )
                                }
                            }
                        }
                    }

                    // Search inside deck + sort chips
                    if (state.totalCardsInDeck > 0) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    placeholder = {
                                        Text("Buscar por pregunta o respuesta", color = TextTertiary)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = null,
                                            tint = AccentCyan
                                        )
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { onSearchQueryChange("") }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "Limpiar búsqueda",
                                                    tint = TextSecondary
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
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
                                        .fillMaxWidth()
                                        .testTag("deck_detail_search_input")
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Orden:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextTertiary
                                    )
                                    DeckCardSortOrder.entries.forEach { order ->
                                        GlassPillChip(
                                            text = order.label,
                                            selected = state.sortOrder == order,
                                            onClick = { onSortOrderChange(order) },
                                            modifier = Modifier.testTag("deck_sort_${order.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Cards list or empty states
                    when {
                        state.totalCardsInDeck == 0 -> {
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
                                        Icon(
                                            imageVector = Icons.Outlined.Style,
                                            contentDescription = null,
                                            tint = TextTertiary,
                                            modifier = Modifier.size(42.dp)
                                        )
                                        Text(
                                            text = "Este mazo está vacío",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Añade tu primera tarjeta para empezar a estudiarla.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        GradientButton(
                                            text = "Crear primera tarjeta",
                                            icon = Icons.Outlined.Add,
                                            onClick = { onCreateCard(state.deck.id) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        state.cards.isEmpty() -> {
                            item {
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(26.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.SearchOff,
                                            contentDescription = null,
                                            tint = TextTertiary,
                                            modifier = Modifier.size(38.dp)
                                        )
                                        Text(
                                            text = "Sin resultados",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Ninguna tarjeta coincide con «${searchQuery.trim()}».",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            items(state.cards, key = { it.id }) { card ->
                                DeckExplorerCardRow(
                                    card = card,
                                    onOpen = { onOpenCard(card) },
                                    onEdit = { onEditCard(card) },
                                    onDelete = { onDeleteCard(card) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckDetailTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlassIconTile(
            icon = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Volver",
            onClick = onBack,
            modifier = Modifier.testTag("deck_detail_back_button")
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onEdit != null) {
            GlassIconTile(
                icon = Icons.Outlined.Edit,
                contentDescription = "Editar mazo",
                tint = AccentCyan,
                onClick = onEdit,
                modifier = Modifier.testTag("deck_detail_edit_button")
            )
        }
        if (onDelete != null) {
            GlassIconTile(
                icon = Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.delete),
                tint = MissedCoral.copy(alpha = 0.9f),
                onClick = onDelete,
                modifier = Modifier.testTag("deck_detail_delete_button")
            )
        }
    }
}

@Composable
private fun DeckExplorerCardRow(
    card: FlashcardEntity,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val boxColor = when (card.box) {
        1 -> AccentCyan
        2 -> WarningAmber
        else -> SuccessMint
    }
    val isDue = SpacedRepetition.isDue(card.nextReviewAt)

    GlassCard(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explorer_card_${card.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = card.front,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = card.back,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_card_${card.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Editar tarjeta",
                            tint = AccentCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_card_${card.id}")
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x3D0E1320))
                    .border(1.dp, GlassBorderMid.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = SpacedRepetition.fullLabelForBox(card.box),
                    style = MaterialTheme.typography.labelSmall,
                    color = boxColor
                )
                Text(
                    text = if (isDue) "Pendiente hoy" else "Al día",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDue) WarningAmber else SuccessMint
                )
            }
        }
    }
}
