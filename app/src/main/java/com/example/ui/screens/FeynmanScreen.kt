package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FeynmanTopicEntity
import com.example.data.SubjectFilter
import com.example.ui.FeynmanStep
import com.example.ui.StudyUiState
import com.example.ui.components.DeleteFeynmanTopicDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GradientButton
import com.example.ui.components.GradientIconTile
import com.example.ui.components.SubjectFilterRow
import com.example.ui.components.SubjectPickerDialog
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.MissedCoralContainer
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.SuccessMintContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun FeynmanScreen(
    uiState: StudyUiState,
    isKeyboardOpen: Boolean,
    onSelectSubjectFilter: (Long) -> Unit,
    onAssignTopicSubject: (Long, Long?) -> Unit,
    onChooseTopic: (FeynmanTopicEntity) -> Unit,
    onExplanationChange: (String) -> Unit,
    onGoToCompare: () -> Unit,
    onBackToStep: (FeynmanStep) -> Unit,
    onTogglePointCovered: (Int) -> Unit,
    onConvertMissing: (Long?) -> Unit,
    onOpenTopicDetail: (FeynmanTopicEntity) -> Unit,
    onEditTopic: (FeynmanTopicEntity) -> Unit,
    onDeleteTopic: (Long) -> Unit,
    onOpenCreateTopic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTopic = remember(uiState.topics, uiState.selectedTopicId) {
        uiState.topics.firstOrNull { it.id == uiState.selectedTopicId }
    }
    val deckMap = remember(uiState.decks) {
        uiState.decks.associate { it.id to it.name }
    }
    val subjectMap = remember(uiState.subjects) {
        uiState.subjects.associate { it.id to it.name }
    }
    var topicToDelete by remember { mutableStateOf<FeynmanTopicEntity?>(null) }
    var topicToReassign by remember { mutableStateOf<FeynmanTopicEntity?>(null) }
    val bottomPadding = if (isKeyboardOpen) 24.dp else 128.dp

    BackHandler(enabled = uiState.feynmanStep != FeynmanStep.CHOOSE) {
        when (uiState.feynmanStep) {
            FeynmanStep.COMPARE -> onBackToStep(FeynmanStep.EXPLAIN)
            FeynmanStep.EXPLAIN -> onBackToStep(FeynmanStep.CHOOSE)
            FeynmanStep.CHOOSE -> Unit
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.feynmanStep != FeynmanStep.CHOOSE) {
                    GlassIconTile(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Atrás",
                        onClick = {
                            if (uiState.feynmanStep == FeynmanStep.COMPARE) {
                                onBackToStep(FeynmanStep.EXPLAIN)
                            } else {
                                onBackToStep(FeynmanStep.CHOOSE)
                            }
                        },
                        modifier = Modifier.testTag("feynman_back_button")
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.feynman_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = activeTopic?.title ?: stringResource(R.string.feynman_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                if (activeTopic != null) {
                    GlassIconTile(
                        icon = Icons.Outlined.Edit,
                        contentDescription = "Editar tema",
                        tint = AccentCyan,
                        onClick = { onEditTopic(activeTopic) },
                        modifier = Modifier.testTag("feynman_header_edit_topic_button")
                    )
                }
            }

            // 3-step indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassPillChip(
                    text = "1. Tema",
                    selected = uiState.feynmanStep == FeynmanStep.CHOOSE,
                    modifier = Modifier.weight(1f)
                )
                GlassPillChip(
                    text = "2. Explicar",
                    selected = uiState.feynmanStep == FeynmanStep.EXPLAIN,
                    modifier = Modifier.weight(1f)
                )
                GlassPillChip(
                    text = "3. Comparar",
                    selected = uiState.feynmanStep == FeynmanStep.COMPARE,
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedContent(
                targetState = uiState.feynmanStep,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "feynman_step_content"
            ) { step ->
                when (step) {
                    FeynmanStep.CHOOSE -> {
                        FeynmanChooseStep(
                            subjects = uiState.subjects,
                            activeFilter = uiState.feynmanSubjectFilter,
                            onSelectSubjectFilter = onSelectSubjectFilter,
                            topics = uiState.filteredFeynmanTopics,
                            hasAnyTopics = uiState.topics.isNotEmpty(),
                            deckMap = deckMap,
                            subjectMap = subjectMap,
                            onChoose = onChooseTopic,
                            onChangeSubject = { topicToReassign = it },
                            onOpenDetail = onOpenTopicDetail,
                            onEditRequest = onEditTopic,
                            onDeleteRequest = { topicToDelete = it },
                            onOpenCreateTopic = onOpenCreateTopic
                        )
                    }

                    FeynmanStep.EXPLAIN -> {
                        if (activeTopic != null) {
                            FeynmanExplainStep(
                                topic = activeTopic,
                                explanation = uiState.feynmanDraftExplanation,
                                onExplanationChange = onExplanationChange,
                                onCompare = onGoToCompare
                            )
                        }
                    }

                    FeynmanStep.COMPARE -> {
                        if (activeTopic != null) {
                            FeynmanCompareStep(
                                topic = activeTopic,
                                explanation = uiState.feynmanDraftExplanation,
                                coveredIndices = uiState.feynmanCoveredPoints,
                                decks = uiState.decks,
                                onTogglePoint = onTogglePointCovered,
                                onConvertMissing = onConvertMissing,
                                onChooseAnother = { onBackToStep(FeynmanStep.CHOOSE) }
                            )
                        }
                    }
                }
            }
        }
    }

    topicToReassign?.let { topic ->
        SubjectPickerDialog(
            title = "Materia de «${topic.title}»",
            subjects = uiState.subjects,
            currentSubjectId = topic.subjectId,
            onSelect = { newSubjectId -> onAssignTopicSubject(topic.id, newSubjectId) },
            onDismiss = { topicToReassign = null }
        )
    }

    topicToDelete?.let { topic ->
        DeleteFeynmanTopicDialog(
            topic = topic,
            onConfirm = {
                onDeleteTopic(topic.id)
                topicToDelete = null
            },
            onDismiss = { topicToDelete = null }
        )
    }
}

@Composable
private fun FeynmanChooseStep(
    subjects: List<com.example.data.SubjectEntity>,
    activeFilter: Long,
    onSelectSubjectFilter: (Long) -> Unit,
    topics: List<FeynmanTopicEntity>,
    hasAnyTopics: Boolean,
    deckMap: Map<Long, String>,
    subjectMap: Map<Long, String>,
    onChoose: (FeynmanTopicEntity) -> Unit,
    onChangeSubject: (FeynmanTopicEntity) -> Unit,
    onOpenDetail: (FeynmanTopicEntity) -> Unit,
    onEditRequest: (FeynmanTopicEntity) -> Unit,
    onDeleteRequest: (FeynmanTopicEntity) -> Unit,
    onOpenCreateTopic: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = stringResource(R.string.feynman_choose_topic),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )

        SubjectFilterRow(
            subjects = subjects,
            activeFilter = activeFilter,
            onSelectFilter = onSelectSubjectFilter
        )

        if (topics.isEmpty()) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(28.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (hasAnyTopics) "Sin temas en esta materia" else stringResource(R.string.feynman_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (hasAnyTopics) {
                            "Cambia de filtro o crea un tema asignado a esta materia."
                        } else {
                            stringResource(R.string.feynman_empty_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    GradientButton(
                        text = if (hasAnyTopics) "Ver todas las materias" else "Crear tema Feynman",
                        icon = if (hasAnyTopics) null else Icons.Outlined.Add,
                        onClick = {
                            if (hasAnyTopics) onSelectSubjectFilter(SubjectFilter.ALL) else onOpenCreateTopic()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            topics.forEach { topic ->
                val pointsCount = topic.keyPointsList().size
                val linkedDeck = topic.deckId?.let { deckMap[it] }
                val subjectName = topic.subjectId?.let { subjectMap[it] } ?: SubjectFilter.NO_SUBJECT_LABEL

                GlassCard(
                    onClick = { onChoose(topic) },
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feynman_topic_${topic.id}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GradientIconTile(
                                icon = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                size = 46.dp,
                                gradientColors = listOf(AccentCyan, AccentIndigo)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = topic.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "$pointsCount puntos clave",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AccentCyan
                                    )
                                    if (linkedDeck != null) {
                                        Text(
                                            text = "· $linkedDeck",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextTertiary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { onEditRequest(topic) },
                                modifier = Modifier.testTag("edit_topic_${topic.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Editar tema",
                                    tint = AccentCyan,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteRequest(topic) },
                                modifier = Modifier.testTag("delete_topic_${topic.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.delete),
                                    tint = TextTertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassPillChip(
                                text = subjectName,
                                dotColor = if (topic.subjectId == null) TextTertiary else AccentCyan,
                                onClick = { onChangeSubject(topic) },
                                modifier = Modifier.testTag("topic_subject_chip_${topic.id}")
                            )
                            Text(
                                text = "Ver detalle",
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentCyan,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenDetail(topic) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("topic_detail_action_${topic.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeynmanExplainStep(
    topic: FeynmanTopicEntity,
    explanation: String,
    onExplanationChange: (String) -> Unit,
    onCompare: () -> Unit
) {
    val pointsCount = topic.keyPointsList().size
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.feynman_explain_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    GlassPillChip(text = "$pointsCount puntos", dotColor = AccentCyan)
                }

                Text(
                    text = "Explícalo con tus propias palabras, sin ver tus puntos clave.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = explanation,
                    onValueChange = onExplanationChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.feynman_explain_hint),
                            color = TextTertiary
                        )
                    },
                    minLines = 6,
                    maxLines = 12,
                    shape = RoundedCornerShape(20.dp),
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
                        .testTag("feynman_explanation_input")
                )
            }
        }

        GradientButton(
            text = stringResource(R.string.feynman_compare_cta),
            icon = Icons.AutoMirrored.Outlined.ArrowForward,
            enabled = explanation.trim().isNotEmpty(),
            onClick = onCompare,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("feynman_compare_button")
        )
    }
}

@Composable
private fun FeynmanCompareStep(
    topic: FeynmanTopicEntity,
    explanation: String,
    coveredIndices: Set<Int>,
    decks: List<com.example.data.DeckEntity>,
    onTogglePoint: (Int) -> Unit,
    onConvertMissing: (Long?) -> Unit,
    onChooseAnother: () -> Unit
) {
    val points = remember(topic) { topic.keyPointsList() }
    val missingCount = points.indices.count { it !in coveredIndices }
    var targetDeckId by remember(topic.id, decks) {
        mutableStateOf(topic.deckId?.takeIf { id -> decks.any { it.id == id } } ?: decks.firstOrNull()?.id)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.feynman_your_explanation),
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentCyan
                )
                Text(
                    text = explanation.ifBlank { "(Sin texto escrito)" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        Text(
            text = stringResource(R.string.feynman_compare_title),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Text(
            text = stringResource(R.string.feynman_compare_hint),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        points.forEachIndexed { index, point ->
            val covered = index in coveredIndices
            val shape = RoundedCornerShape(20.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (covered) SuccessMintContainer else MissedCoralContainer.copy(alpha = 0.45f))
                    .border(
                        width = 1.dp,
                        color = if (covered) SuccessMint.copy(alpha = 0.55f) else MissedCoral.copy(alpha = 0.35f),
                        shape = shape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = if (covered) SuccessMint else MissedCoral),
                        onClick = { onTogglePoint(index) }
                    )
                    .padding(16.dp)
                    .testTag("feynman_point_$index"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (covered) SuccessMint else Color.Transparent)
                        .border(
                            width = 1.5.dp,
                            color = if (covered) SuccessMint else MissedCoral,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (covered) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Cubierto",
                            tint = Color(0xFF0E1320),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = point,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (covered) "Explicado correctamente" else "Pendiente · se convertirá en flashcard",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (covered) SuccessMint else MissedCoral
                    )
                }
            }
        }

        if (missingCount > 0 && decks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Guardar nuevas flashcards en:",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                decks.forEach { deck ->
                    GlassPillChip(
                        text = deck.name,
                        selected = targetDeckId == deck.id,
                        onClick = { targetDeckId = deck.id }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (missingCount > 0) {
            val label = if (missingCount == 1) {
                "Crear 1 flashcard faltante"
            } else {
                "Crear $missingCount flashcards faltantes"
            }
            GradientButton(
                text = label,
                icon = Icons.Outlined.Style,
                onClick = { onConvertMissing(targetDeckId) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("feynman_convert_missing_button")
            )
        } else {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = SuccessMint,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = stringResource(R.string.feynman_all_covered),
                        style = MaterialTheme.typography.titleMedium,
                        color = SuccessMint
                    )
                }
            }
            GradientButton(
                text = stringResource(R.string.feynman_try_another),
                onClick = onChooseAnother,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
