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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Layers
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DeckEntity
import com.example.data.FeynmanTopicEntity
import com.example.data.FlashcardEntity
import com.example.ui.SearchUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPillChip
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun GlobalSearchScreen(
    query: String,
    searchState: SearchUiState,
    isKeyboardOpen: Boolean,
    onQueryChange: (String) -> Unit,
    onOpenDeck: (DeckEntity) -> Unit,
    onOpenCard: (FlashcardEntity) -> Unit,
    onOpenTopic: (FeynmanTopicEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val bottomPadding = if (isKeyboardOpen) 24.dp else 40.dp

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    modifier = Modifier.testTag("global_search_back_button")
                )
                Text(
                    text = "Buscar",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text("Preguntas, respuestas, mazos o temas…", color = TextTertiary)
                },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = AccentCyan)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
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
                    .testTag("global_search_input")
            )

            when (searchState) {
                SearchUiState.EmptyQuery -> {
                    SearchCenteredHint(
                        icon = Icons.Outlined.Search,
                        title = "Explora tu conocimiento",
                        subtitle = "Busca cualquier palabra en preguntas, respuestas, mazos o temas Feynman. Todo funciona sin conexión."
                    )
                }

                SearchUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AccentCyan)
                    }
                }

                is SearchUiState.Error -> {
                    SearchCenteredHint(
                        icon = Icons.Outlined.ErrorOutline,
                        iconTint = MissedCoral,
                        title = "No se pudo buscar",
                        subtitle = searchState.message
                    )
                }

                is SearchUiState.NoResults -> {
                    SearchCenteredHint(
                        icon = Icons.Outlined.SearchOff,
                        title = "Sin resultados",
                        subtitle = "No encontramos coincidencias para «${searchState.query}»."
                    )
                }

                is SearchUiState.Results -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text(
                                text = "${searchState.totalCount} ${if (searchState.totalCount == 1) "resultado" else "resultados"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }

                        if (searchState.decks.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Mazos (${searchState.decks.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AccentCyan,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(searchState.decks, key = { "deck_${it.deck.id}" }) { hit ->
                                SearchResultCard(
                                    typeLabel = "Mazo",
                                    typeColor = AccentCyan,
                                    icon = Icons.Outlined.Layers,
                                    title = hit.deck.name,
                                    subtitle = hit.deck.description.ifBlank { "${hit.cardCount} tarjetas" },
                                    meta = "${hit.subjectName} · ${hit.cardCount} tarjetas",
                                    onClick = { onOpenDeck(hit.deck) },
                                    testTag = "search_deck_${hit.deck.id}"
                                )
                            }
                        }

                        if (searchState.flashcards.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Tarjetas (${searchState.flashcards.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SuccessMint,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(searchState.flashcards, key = { "card_${it.card.id}" }) { hit ->
                                SearchResultCard(
                                    typeLabel = "Tarjeta",
                                    typeColor = SuccessMint,
                                    icon = Icons.Outlined.Style,
                                    title = hit.card.front,
                                    subtitle = hit.card.back,
                                    meta = "${hit.subjectName} · ${hit.deckName}",
                                    onClick = { onOpenCard(hit.card) },
                                    testTag = "search_card_${hit.card.id}"
                                )
                            }
                        }

                        if (searchState.topics.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Temas Feynman (${searchState.topics.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AccentIndigo,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(searchState.topics, key = { "topic_${it.topic.id}" }) { hit ->
                                val deckPart = hit.deckName ?: "Sin mazo"
                                SearchResultCard(
                                    typeLabel = "Tema Feynman",
                                    typeColor = AccentIndigo,
                                    icon = Icons.Outlined.AutoAwesome,
                                    title = hit.topic.title,
                                    subtitle = "${hit.keyPointsCount} puntos clave",
                                    meta = "${hit.subjectName} · $deckPart",
                                    onClick = { onOpenTopic(hit.topic) },
                                    testTag = "search_topic_${hit.topic.id}"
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
private fun SearchResultCard(
    typeLabel: String,
    typeColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    meta: String,
    onClick: () -> Unit,
    testTag: String
) {
    GlassCard(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = typeColor, modifier = Modifier.size(16.dp))
                    GlassPillChip(text = typeLabel, dotColor = typeColor)
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SearchCenteredHint(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color = TextTertiary
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(46.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, textAlign = TextAlign.Center)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
        }
    }
}
