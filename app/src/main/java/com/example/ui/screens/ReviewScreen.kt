package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FlashcardEntity
import com.example.data.SpacedRepetition
import com.example.ui.StudyUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GradientButton
import com.example.ui.components.SubjectFilterRow
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.CardBackGradient
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.GlassCardStrongBrush
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.MissedCoralContainer
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.SuccessMintContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import kotlin.math.abs

private val SwipeGreenGlow = Color(0xFF22C55E)
private val SwipeRedGlow = Color(0xFFEF4444)

/**
 * Computes swipe decision purely from horizontal screen-space drag distance.
 * Returns true ("La sabía") for right swipe, false ("No la sabía") for left swipe, or null to snap back.
 */
internal fun resolveSwipeAnswer(dragOffsetPx: Float, thresholdPx: Float): Boolean? = when {
    dragOffsetPx >= thresholdPx -> true
    dragOffsetPx <= -thresholdPx -> false
    else -> null
}

@Composable
fun ReviewScreen(
    uiState: StudyUiState,
    isKeyboardOpen: Boolean,
    onSelectSubjectFilter: (Long) -> Unit,
    onSelectDeck: (Long?) -> Unit,
    onFlipCard: () -> Unit,
    onAnswerCard: (Boolean) -> Unit,
    onUndo: () -> Unit,
    onPracticeAll: () -> Unit,
    onBackHome: () -> Unit,
    onOpenCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCard = remember(uiState.flashcards, uiState.currentReviewCardId) {
        uiState.flashcards.firstOrNull { it.id == uiState.currentReviewCardId }
    }
    val deckNameMap = remember(uiState.decks) {
        uiState.decks.associate { it.id to it.name }
    }
    val validDeckIds = remember(uiState.filteredReviewDecks) {
        uiState.filteredReviewDecks.map { it.id }.toSet()
    }
    val cardsInFilter = remember(uiState.flashcards, uiState.selectedReviewDeckId, validDeckIds) {
        if (uiState.selectedReviewDeckId != null) {
            uiState.flashcards.filter { it.deckId == uiState.selectedReviewDeckId }
        } else {
            uiState.flashcards.filter { it.deckId in validDeckIds }
        }
    }
    val bottomPadding = if (isKeyboardOpen) 24.dp else 128.dp

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header with Undo button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.review_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (uiState.canUndoReview) {
                        GlassIconTile(
                            icon = Icons.AutoMirrored.Outlined.Undo,
                            contentDescription = "Deshacer última respuesta",
                            tint = AccentCyan,
                            size = 42.dp,
                            onClick = onUndo,
                            modifier = Modifier.testTag("review_undo_button")
                        )
                    }
                    if (activeCard != null && uiState.reviewSessionTotal > 0) {
                        val step = (uiState.reviewSessionCompleted + 1).coerceAtMost(uiState.reviewSessionTotal)
                        GlassPillChip(
                            text = "$step / ${uiState.reviewSessionTotal}",
                            dotColor = AccentCyan
                        )
                    }
                }
            }

            // Subject filter row
            SubjectFilterRow(
                subjects = uiState.subjects,
                activeFilter = uiState.reviewSubjectFilter,
                onSelectFilter = onSelectSubjectFilter
            )

            // Deck filter row (filtered by active subject)
            if (uiState.filteredReviewDecks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassPillChip(
                        text = stringResource(R.string.review_all_decks),
                        selected = uiState.selectedReviewDeckId == null,
                        onClick = { onSelectDeck(null) },
                        modifier = Modifier.testTag("filter_deck_all")
                    )
                    uiState.filteredReviewDecks.forEach { deck ->
                        GlassPillChip(
                            text = deck.name,
                            selected = uiState.selectedReviewDeckId == deck.id,
                            onClick = { onSelectDeck(deck.id) },
                            modifier = Modifier.testTag("filter_deck_${deck.id}")
                        )
                    }
                }
            }

            // Main Review Area
            when {
                activeCard != null -> {
                    val progress = if (uiState.reviewSessionTotal > 0) {
                        uiState.reviewSessionCompleted.toFloat() / uiState.reviewSessionTotal.toFloat()
                    } else 0f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color(0x4D334155))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0.04f, 1f))
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(listOf(AccentCyan, AccentIndigo))
                                )
                        )
                    }

                    // Single Flipping + Swipeable Card (swipe ONLY enabled after flipping)
                    AnimatedContent(
                        targetState = activeCard,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "review_card_switch"
                    ) { card ->
                        FlippableFlashcard(
                            card = card,
                            deckName = deckNameMap[card.deckId].orEmpty(),
                            isFlipped = uiState.isCardFlipped,
                            onFlip = onFlipCard,
                            onSwipeAnswer = onAnswerCard
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Action Buttons (answer buttons ONLY work & show after flipping)
                    if (!uiState.isCardFlipped) {
                        GradientButton(
                            text = stringResource(R.string.review_show_answer),
                            icon = Icons.Outlined.Flip,
                            onClick = onFlipCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("review_show_answer_button")
                        )
                    } else {
                        val currentBox = activeCard.box.coerceIn(1, 3)
                        val nextIfKnownBox = (currentBox + 1).coerceAtMost(3)
                        val boxHintText = if (currentBox == 3) {
                            "Desliza o pulsa · Si la sabías sigue en ${SpacedRepetition.labelForBox(3)}"
                        } else {
                            "Desliza o pulsa · Si la sabías pasa a ${SpacedRepetition.labelForBox(nextIfKnownBox)}"
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // "No la sabía" button -> Box 1
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MissedCoralContainer)
                                    .border(1.dp, MissedCoral.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(color = MissedCoral.copy(alpha = 0.3f)),
                                        onClick = { onAnswerCard(false) }
                                    )
                                    .testTag("review_didnt_know_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = null,
                                            tint = MissedCoral,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.review_didnt_know),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MissedCoral
                                        )
                                    }
                                    Text(
                                        text = "Caja 1 · Diario",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            // "La sabía" button -> next box
                            GradientButton(
                                text = stringResource(R.string.review_knew_it),
                                icon = Icons.Outlined.Check,
                                onClick = { onAnswerCard(true) },
                                height = 60.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("review_knew_it_button")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Swipe,
                                contentDescription = null,
                                tint = TextTertiary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = boxHintText,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextTertiary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Prominent text Undo option when available
                    if (uiState.canUndoReview) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onUndo)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("review_undo_text_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Undo,
                                    contentDescription = null,
                                    tint = AccentCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Deshacer última respuesta",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AccentCyan
                                )
                            }
                        }
                    }
                }

                cardsInFilter.isEmpty() -> {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp),
                        contentPadding = PaddingValues(30.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Style,
                                contentDescription = null,
                                tint = AccentCyan,
                                modifier = Modifier.size(46.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = stringResource(R.string.review_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.review_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(22.dp))
                            GradientButton(
                                text = "Ir a Crear",
                                onClick = onOpenCreate,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                else -> {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp),
                        shape = RoundedCornerShape(30.dp),
                        contentPadding = PaddingValues(30.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = SuccessMint,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.review_done_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.review_done_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            GradientButton(
                                text = stringResource(R.string.review_practice_all),
                                icon = Icons.Outlined.Refresh,
                                onClick = onPracticeAll,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("practice_all_button")
                            )
                            if (uiState.canUndoReview) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, AccentCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                        .clickable(onClick = onUndo),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.Undo,
                                            contentDescription = null,
                                            tint = AccentCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Deshacer última respuesta",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AccentCyan
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, GlassBorderMid, RoundedCornerShape(16.dp))
                                    .clickable(onClick = onBackHome),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.review_back_home),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Three-layer flashcard architecture to keep gesture coordinates in screen space:
 * 1) Outer static Box: detects horizontal drag (only when flipped) and tap-to-flip.
 * 2) Middle swipe Box: applies horizontal translation, Z-tilt, and dynamic glow shadow.
 * 3) Inner flip Box: applies Y-axis 3D rotation only, with vertically scrollable face bodies.
 */
@Composable
private fun FlippableFlashcard(
    card: FlashcardEntity,
    deckName: String,
    isFlipped: Boolean,
    onFlip: () -> Unit,
    onSwipeAnswer: (Boolean) -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val thresholdPx = with(density) { 105.dp.toPx() }
    val exitDistancePx = with(density) { 460.dp.toPx() }
    val dragX = remember(card.id) { Animatable(0f) }
    var isExiting by remember(card.id) { mutableStateOf(false) }

    // Reset drag offset cleanly if card flips back to front
    LaunchedEffect(card.id, isFlipped) {
        if (!isFlipped) {
            isExiting = false
            dragX.snapTo(0f)
        }
    }

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessLow
        ),
        label = "flashcard_flip"
    )
    val boxColor = when (card.box) {
        1 -> AccentCyan
        2 -> WarningAmber
        else -> SuccessMint
    }
    val shape = RoundedCornerShape(30.dp)

    val swipeFraction = (dragX.value / thresholdPx).coerceIn(-1f, 1f)
    val rightStrength = if (isFlipped) swipeFraction.coerceAtLeast(0f) else 0f
    val leftStrength = if (isFlipped) (-swipeFraction).coerceAtLeast(0f) else 0f
    val activeGlowColor = when {
        rightStrength > 0.04f -> SwipeGreenGlow
        leftStrength > 0.04f -> SwipeRedGlow
        else -> AccentCyan
    }
    val glowStrength = if (isFlipped) abs(swipeFraction) else 0f

    // Layer 1: Static gesture surface (immune to rotationY / translationX coordinate inversion)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .then(
                if (isFlipped && !isExiting) {
                    Modifier.pointerInput(card.id, isFlipped) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (isExiting) return@detectHorizontalDragGestures
                                val decision = resolveSwipeAnswer(dragX.value, thresholdPx)
                                scope.launch {
                                    if (decision != null) {
                                        isExiting = true
                                        val targetX = if (decision) exitDistancePx else -exitDistancePx
                                        dragX.animateTo(targetX, tween(180))
                                        onSwipeAnswer(decision)
                                    } else {
                                        dragX.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                if (isExiting) return@detectHorizontalDragGestures
                                scope.launch {
                                    dragX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (isExiting) return@detectHorizontalDragGestures
                                change.consume()
                                scope.launch {
                                    dragX.snapTo(dragX.value + dragAmount)
                                }
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
            .clickable(
                enabled = !isExiting,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = AccentCyan.copy(alpha = 0.25f)),
                onClick = onFlip
            )
            .testTag("review_flip_card")
    ) {
        // Layer 2: Horizontal translation, subtle Z tilt, and glow shadow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = if (isFlipped) dragX.value else 0f
                    rotationZ = if (isFlipped) swipeFraction * 9f else 0f
                }
                .shadow(
                    elevation = if (glowStrength > 0.05f) (10 + 18 * glowStrength).dp else 0.dp,
                    shape = shape,
                    ambientColor = activeGlowColor.copy(alpha = 0.4f + 0.45f * glowStrength),
                    spotColor = activeGlowColor.copy(alpha = 0.5f + 0.45f * glowStrength)
                )
                .clip(shape)
        ) {
            // Layer 3: Pure 3D Y-axis flip rotation
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationY = rotation
                        cameraDistance = 12f * density.density
                    }
            ) {
                if (rotation <= 90f) {
                    // FRONT FACE (scrollable interior for long questions)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(GlassCardStrongBrush, shape)
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(GlassBorderBright, AccentCyan.copy(alpha = 0.28f), GlassBorderMid)
                                ),
                                shape = shape
                            )
                            .padding(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.review_question_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentCyan,
                                    letterSpacing = 1.2.sp
                                )
                                GlassPillChip(
                                    text = SpacedRepetition.fullLabelForBox(card.box),
                                    dotColor = boxColor
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                                    .verticalScroll(rememberScrollState()),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (deckName.isNotBlank()) {
                                        Text(
                                            text = deckName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextTertiary
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                    }
                                    Text(
                                        text = card.front,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = TextPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Flip,
                                    contentDescription = null,
                                    tint = TextTertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.review_tap_to_flip),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextTertiary
                                )
                            }
                        }
                    }
                } else {
                    // BACK FACE (counter-rotated 180°, scrollable interior for long answers)
                    val backBorderBrush = when {
                        rightStrength > 0.04f -> Brush.linearGradient(
                            listOf(
                                SwipeGreenGlow.copy(alpha = 0.4f + 0.6f * rightStrength),
                                SuccessMint.copy(alpha = 0.35f + 0.6f * rightStrength)
                            )
                        )
                        leftStrength > 0.04f -> Brush.linearGradient(
                            listOf(
                                SwipeRedGlow.copy(alpha = 0.4f + 0.6f * leftStrength),
                                MissedCoral.copy(alpha = 0.35f + 0.6f * leftStrength)
                            )
                        )
                        else -> Brush.linearGradient(
                            listOf(AccentCyan.copy(alpha = 0.6f), AccentIndigo.copy(alpha = 0.5f))
                        )
                    }
                    val backBorderWidth = if (glowStrength > 0.04f) (1f + 2.5f * glowStrength).dp else 1.dp

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationY = 180f }
                            .background(CardBackGradient, shape)
                            .then(
                                when {
                                    rightStrength > 0.04f -> Modifier.background(
                                        SwipeGreenGlow.copy(alpha = 0.14f * rightStrength),
                                        shape
                                    )
                                    leftStrength > 0.04f -> Modifier.background(
                                        SwipeRedGlow.copy(alpha = 0.14f * leftStrength),
                                        shape
                                    )
                                    else -> Modifier
                                }
                            )
                            .border(width = backBorderWidth, brush = backBorderBrush, shape = shape)
                            .padding(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.review_answer_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessMint,
                                    letterSpacing = 1.2.sp
                                )
                                GlassPillChip(
                                    text = SpacedRepetition.labelForBox(card.box),
                                    dotColor = boxColor
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                                    .verticalScroll(rememberScrollState()),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = card.back,
                                    style = MaterialTheme.typography.titleLarge.copy(lineHeight = 28.sp),
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "← No la sabía",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SwipeRedGlow.copy(alpha = 0.4f + 0.6f * leftStrength),
                                    fontWeight = if (leftStrength > 0.35f) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    text = "La sabía →",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SwipeGreenGlow.copy(alpha = 0.4f + 0.6f * rightStrength),
                                    fontWeight = if (rightStrength > 0.35f) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }

                        // Dynamic center-top overlay pill while dragging
                        if (rightStrength > 0.2f) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SuccessMintContainer)
                                    .border(1.dp, SwipeGreenGlow, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "La sabía",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SwipeGreenGlow
                                )
                            }
                        } else if (leftStrength > 0.2f) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MissedCoralContainer)
                                    .border(1.dp, SwipeRedGlow, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "No la sabía",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SwipeRedGlow
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
