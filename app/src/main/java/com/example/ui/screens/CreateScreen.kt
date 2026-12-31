package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AcademicPeriodEntity
import com.example.data.DeckEntity
import com.example.data.ImportLineStatus
import com.example.data.ParsedImportLine
import com.example.data.QuickImportParser
import com.example.data.SubjectEntity
import com.example.data.SubjectFilter
import com.example.ui.StudyUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GradientButton
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DeckGradients
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.MissedCoralContainer
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.SuccessMintContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

enum class CreateMode(val label: String) {
    CARD("Tarjeta"),
    DECK("Mazo"),
    TOPIC("Tema"),
    IMPORT("Importar")
}

@Composable
fun CreateScreen(
    uiState: StudyUiState,
    isKeyboardOpen: Boolean,
    initialMode: CreateMode = CreateMode.CARD,
    onCreateDeck: (name: String, description: String, colorIndex: Int, subjectId: Long?) -> Unit,
    onCreateCard: (deckId: Long?, front: String, back: String) -> Unit,
    onImportQuickCards: (deckId: Long?, pairs: List<Pair<String, String>>) -> Unit,
    onCreateTopic: (title: String, deckId: Long?, subjectId: Long?, rawPoints: String) -> Unit,
    onManageSubjects: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDeckDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by rememberSaveable { mutableStateOf(initialMode) }
    val bottomPadding = if (isKeyboardOpen) 24.dp else 128.dp

    LaunchedEffect(initialMode) {
        mode = initialMode
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.create_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.create_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                GlassIconTile(
                    icon = Icons.Outlined.Search,
                    contentDescription = "Buscar en Lumen",
                    tint = AccentCyan,
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("create_open_search_button")
                )
            }

            // Segmented glass mode selector (4 modes)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x800E1320))
                    .border(1.dp, GlassBorderMid, RoundedCornerShape(18.dp))
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CreateMode.entries.forEach { entry ->
                    GlassPillChip(
                        text = entry.label,
                        selected = mode == entry,
                        onClick = { mode = entry },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("create_mode_${entry.name.lowercase()}")
                    )
                }
            }

            AnimatedContent(
                targetState = mode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "create_mode_form"
            ) { activeMode ->
                when (activeMode) {
                    CreateMode.CARD -> CreateCardForm(
                        subjects = uiState.subjects,
                        periods = uiState.academicPeriods,
                        decks = uiState.decks,
                        onSubmit = onCreateCard,
                        onSwitchToCreateDeck = { mode = CreateMode.DECK }
                    )

                    CreateMode.DECK -> CreateDeckForm(
                        subjects = uiState.subjects,
                        periods = uiState.academicPeriods,
                        onManageSubjects = onManageSubjects,
                        onSubmit = onCreateDeck
                    )

                    CreateMode.TOPIC -> CreateTopicForm(
                        decks = uiState.decks,
                        subjects = uiState.subjects,
                        periods = uiState.academicPeriods,
                        onManageSubjects = onManageSubjects,
                        onSubmit = onCreateTopic
                    )

                    CreateMode.IMPORT -> QuickImportForm(
                        decks = uiState.decks,
                        flashcards = uiState.flashcards,
                        onConfirmImport = onImportQuickCards,
                        onSwitchToCreateDeck = { mode = CreateMode.DECK }
                    )
                }
            }

            if (uiState.deckStats.isNotEmpty()) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Explorar mis mazos",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.deckStats.forEach { stats ->
                                GlassPillChip(
                                    text = "${stats.deck.name} (${stats.totalCards})",
                                    dotColor = AccentCyan,
                                    onClick = { onOpenDeckDetail(stats.deck.id) },
                                    modifier = Modifier.testTag("create_explore_deck_${stats.deck.id}")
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
private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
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

private fun subjectChipLabel(
    subject: SubjectEntity,
    allSubjects: List<SubjectEntity>,
    periodNameById: Map<Long, String>
): String {
    val periodName = subject.periodId?.let { periodNameById[it] }
    val hasDuplicateName = allSubjects.count { it.name.equals(subject.name, ignoreCase = true) } > 1
    return if (periodName != null && hasDuplicateName) "${subject.name} ($periodName)" else subject.name
}

@Composable
private fun SubjectSelectorSection(
    subjects: List<SubjectEntity>,
    periods: List<AcademicPeriodEntity>,
    selectedSubjectId: Long?,
    onSelect: (Long?) -> Unit,
    onManageSubjects: () -> Unit
) {
    val periodNameById = remember(periods) { periods.associate { it.id to it.name } }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Materia",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
            Text(
                text = "Gestionar",
                style = MaterialTheme.typography.labelMedium,
                color = AccentCyan,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onManageSubjects)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassPillChip(
                text = SubjectFilter.NO_SUBJECT_LABEL,
                selected = selectedSubjectId == null,
                onClick = { onSelect(null) }
            )
            subjects.forEach { subject ->
                GlassPillChip(
                    text = subjectChipLabel(subject, subjects, periodNameById),
                    selected = selectedSubjectId == subject.id,
                    onClick = { onSelect(subject.id) }
                )
            }
        }
    }
}

@Composable
private fun CreateCardForm(
    subjects: List<SubjectEntity>,
    periods: List<AcademicPeriodEntity>,
    decks: List<DeckEntity>,
    onSubmit: (Long?, String, String) -> Unit,
    onSwitchToCreateDeck: () -> Unit
) {
    val periodNameById = remember(periods) { periods.associate { it.id to it.name } }
    var subjectFilterRaw by rememberSaveable { mutableStateOf(SubjectFilter.ALL) }
    LaunchedEffect(subjects) {
        if (subjectFilterRaw > 0L && subjects.none { it.id == subjectFilterRaw }) {
            subjectFilterRaw = SubjectFilter.ALL
        }
    }
    val filteredDecks = remember(decks, subjectFilterRaw) {
        if (subjectFilterRaw == SubjectFilter.ALL) decks
        else decks.filter { SubjectFilter.matches(it.subjectId, subjectFilterRaw) }
    }
    var selectedDeckIdRaw by rememberSaveable { mutableStateOf(-1L) }
    LaunchedEffect(filteredDecks) {
        if (filteredDecks.isEmpty()) {
            selectedDeckIdRaw = -1L
        } else if (filteredDecks.none { it.id == selectedDeckIdRaw }) {
            selectedDeckIdRaw = filteredDecks.first().id
        }
    }
    val selectedDeckId: Long? = selectedDeckIdRaw.takeIf { it >= 0L }
    var front by rememberSaveable { mutableStateOf("") }
    var back by rememberSaveable { mutableStateOf("") }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Style,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Nueva tarjeta",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            if (decks.isEmpty()) {
                Text(
                    text = "Primero necesitas crear al menos un mazo para guardar tarjetas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                GradientButton(
                    text = "Crear un mazo",
                    icon = Icons.Outlined.Layers,
                    onClick = onSwitchToCreateDeck,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = "Materia",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassPillChip(
                        text = "Todas",
                        selected = subjectFilterRaw == SubjectFilter.ALL,
                        onClick = { subjectFilterRaw = SubjectFilter.ALL }
                    )
                    GlassPillChip(
                        text = SubjectFilter.NO_SUBJECT_LABEL,
                        selected = subjectFilterRaw == SubjectFilter.NONE,
                        onClick = { subjectFilterRaw = SubjectFilter.NONE }
                    )
                    subjects.forEach { subject ->
                        GlassPillChip(
                            text = subjectChipLabel(subject, subjects, periodNameById),
                            selected = subjectFilterRaw == subject.id,
                            onClick = { subjectFilterRaw = subject.id }
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.create_card_deck),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                if (filteredDecks.isEmpty()) {
                    Text(
                        text = "No hay mazos en esta materia. Elige «Todas» o crea un mazo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningAmber
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filteredDecks.forEach { deck ->
                            GlassPillChip(
                                text = deck.name,
                                selected = selectedDeckId == deck.id,
                                onClick = { selectedDeckIdRaw = deck.id }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text(stringResource(R.string.create_card_front)) },
                    placeholder = { Text(stringResource(R.string.create_card_front_hint), color = TextTertiary) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp),
                    colors = darkFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_front_input")
                )

                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it },
                    label = { Text(stringResource(R.string.create_card_back)) },
                    placeholder = { Text(stringResource(R.string.create_card_back_hint), color = TextTertiary) },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(18.dp),
                    colors = darkFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_back_input")
                )

                Spacer(modifier = Modifier.height(4.dp))
                GradientButton(
                    text = stringResource(R.string.create_card_cta),
                    icon = Icons.Outlined.Add,
                    enabled = front.isNotBlank() && back.isNotBlank(),
                    onClick = {
                        onSubmit(selectedDeckId, front, back)
                        front = ""
                        back = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_card_submit")
                )
            }
        }
    }
}

@Composable
private fun CreateDeckForm(
    subjects: List<SubjectEntity>,
    periods: List<AcademicPeriodEntity>,
    onManageSubjects: () -> Unit,
    onSubmit: (String, String, Int, Long?) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var colorIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedSubjectIdRaw by rememberSaveable { mutableStateOf(-1L) }
    LaunchedEffect(subjects) {
        if (selectedSubjectIdRaw >= 0L && subjects.none { it.id == selectedSubjectIdRaw }) {
            selectedSubjectIdRaw = -1L
        }
    }
    val selectedSubjectId: Long? = selectedSubjectIdRaw.takeIf { it >= 0L }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Nuevo mazo",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.create_deck_name)) },
                placeholder = { Text(stringResource(R.string.create_deck_name_hint), color = TextTertiary) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = darkFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deck_name_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.create_deck_desc)) },
                placeholder = { Text(stringResource(R.string.create_deck_desc_hint), color = TextTertiary) },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(18.dp),
                colors = darkFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deck_desc_input")
            )

            SubjectSelectorSection(
                subjects = subjects,
                periods = periods,
                selectedSubjectId = selectedSubjectId,
                onSelect = { selectedSubjectIdRaw = it ?: -1L },
                onManageSubjects = onManageSubjects
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Color del ícono",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DeckGradients.forEachIndexed { idx, colors ->
                        val selected = colorIndex == idx
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(colors), CircleShape)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                                .clickable { colorIndex = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Color seleccionado",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            GradientButton(
                text = stringResource(R.string.create_deck_cta),
                icon = Icons.Outlined.Add,
                enabled = name.isNotBlank(),
                onClick = {
                    onSubmit(name, description, colorIndex, selectedSubjectId)
                    name = ""
                    description = ""
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_deck_submit")
            )
        }
    }
}

@Composable
private fun CreateTopicForm(
    decks: List<DeckEntity>,
    subjects: List<SubjectEntity>,
    periods: List<AcademicPeriodEntity>,
    onManageSubjects: () -> Unit,
    onSubmit: (String, Long?, Long?, String) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    // -2L = unset (auto-pick first available deck once loaded), -1L = explicitly "Sin mazo"
    var selectedDeckIdRaw by rememberSaveable { mutableStateOf(-2L) }
    LaunchedEffect(decks) {
        selectedDeckIdRaw = when {
            decks.isEmpty() -> -1L
            selectedDeckIdRaw == -2L -> decks.first().id
            selectedDeckIdRaw >= 0L && decks.none { it.id == selectedDeckIdRaw } -> -1L
            else -> selectedDeckIdRaw
        }
    }
    val selectedDeckId: Long? = selectedDeckIdRaw.takeIf { it >= 0L }

    var selectedSubjectIdRaw by rememberSaveable { mutableStateOf(-1L) }
    LaunchedEffect(subjects) {
        if (selectedSubjectIdRaw >= 0L && subjects.none { it.id == selectedSubjectIdRaw }) {
            selectedSubjectIdRaw = -1L
        }
    }
    val selectedSubjectId: Long? = selectedSubjectIdRaw.takeIf { it >= 0L }
    var rawPoints by rememberSaveable { mutableStateOf("") }
    val detectedCount = remember(rawPoints) {
        rawPoints.lines().count { it.trim().isNotEmpty() }
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Nuevo tema Feynman",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.create_topic_title)) },
                placeholder = { Text(stringResource(R.string.create_topic_title_hint), color = TextTertiary) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = darkFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("topic_title_input")
            )

            SubjectSelectorSection(
                subjects = subjects,
                periods = periods,
                selectedSubjectId = selectedSubjectId,
                onSelect = { selectedSubjectIdRaw = it ?: -1L },
                onManageSubjects = onManageSubjects
            )

            if (decks.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.create_topic_deck),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassPillChip(
                        text = "Sin mazo",
                        selected = selectedDeckId == null,
                        onClick = { selectedDeckIdRaw = -1L }
                    )
                    decks.forEach { deck ->
                        GlassPillChip(
                            text = deck.name,
                            selected = selectedDeckId == deck.id,
                            onClick = { selectedDeckIdRaw = deck.id }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.create_topic_points),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                if (detectedCount > 0) {
                    GlassPillChip(text = "$detectedCount puntos", dotColor = AccentCyan)
                }
            }

            OutlinedTextField(
                value = rawPoints,
                onValueChange = { rawPoints = it },
                placeholder = { Text(stringResource(R.string.create_topic_points_hint), color = TextTertiary) },
                minLines = 5,
                maxLines = 10,
                shape = RoundedCornerShape(18.dp),
                colors = darkFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("topic_points_input")
            )

            Spacer(modifier = Modifier.height(4.dp))
            GradientButton(
                text = stringResource(R.string.create_topic_cta),
                icon = Icons.Outlined.Add,
                enabled = title.isNotBlank() && detectedCount > 0,
                onClick = {
                    onSubmit(title, selectedDeckId, selectedSubjectId, rawPoints)
                    title = ""
                    rawPoints = ""
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_topic_submit")
            )
        }
    }
}

@Composable
private fun QuickImportForm(
    decks: List<DeckEntity>,
    flashcards: List<com.example.data.FlashcardEntity>,
    onConfirmImport: (Long?, List<Pair<String, String>>) -> Unit,
    onSwitchToCreateDeck: () -> Unit
) {
    var selectedDeckIdRaw by rememberSaveable { mutableStateOf(-1L) }
    LaunchedEffect(decks) {
        if (decks.isEmpty()) {
            selectedDeckIdRaw = -1L
        } else if (decks.none { it.id == selectedDeckIdRaw }) {
            selectedDeckIdRaw = decks.first().id
        }
    }
    val selectedDeckId: Long? = selectedDeckIdRaw.takeIf { it >= 0L }
    var rawText by rememberSaveable { mutableStateOf("") }

    val existingFronts = remember(flashcards, selectedDeckId) {
        flashcards.filter { it.deckId == selectedDeckId }.map { it.front }
    }
    val preview = remember(rawText, existingFronts) {
        QuickImportParser.parse(rawText, existingFronts)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentPaste,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Importar rápido",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }

                Text(
                    text = "Una tarjeta por línea. Si incluye «|», se separa ahí; si no, por el primer «:».",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                if (decks.isEmpty()) {
                    Text(
                        text = "Primero crea un mazo destino para importar tarjetas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    GradientButton(
                        text = "Crear un mazo",
                        icon = Icons.Outlined.Layers,
                        onClick = onSwitchToCreateDeck,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = "Mazo destino",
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
                                selected = selectedDeckId == deck.id,
                                onClick = { selectedDeckIdRaw = deck.id }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        placeholder = {
                            Text(
                                text = "Mitosis | División celular ecuacional\nSinapsis: Unión funcional entre neuronas",
                                color = TextTertiary
                            )
                        },
                        minLines = 5,
                        maxLines = 12,
                        shape = RoundedCornerShape(18.dp),
                        colors = darkFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_import_input")
                    )

                    if (preview.lines.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassPillChip(
                                text = "${preview.validCount} listas",
                                dotColor = SuccessMint
                            )
                            if (preview.duplicateCount > 0) {
                                GlassPillChip(
                                    text = "${preview.duplicateCount} duplicadas",
                                    dotColor = WarningAmber
                                )
                            }
                            if (preview.errorCount > 0) {
                                GlassPillChip(
                                    text = "${preview.errorCount} con error",
                                    dotColor = MissedCoral
                                )
                            }
                        }
                    }

                    val ctaText = when (preview.validCount) {
                        0 -> "Importar tarjetas"
                        1 -> "Importar 1 tarjeta"
                        else -> "Importar ${preview.validCount} tarjetas"
                    }
                    GradientButton(
                        text = ctaText,
                        icon = Icons.Outlined.Add,
                        enabled = preview.validCount > 0,
                        onClick = {
                            onConfirmImport(selectedDeckId, preview.validPairs())
                            rawText = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_import_confirm_button")
                    )
                }
            }
        }

        // Live preview card list
        if (preview.lines.isNotEmpty() && decks.isNotEmpty()) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Vista previa",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    preview.lines.forEach { item ->
                        QuickImportPreviewRow(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickImportPreviewRow(item: ParsedImportLine) {
    val bgColor: Color
    val borderColor: Color
    val accent: Color
    val icon = when (item.status) {
        ImportLineStatus.VALID -> {
            bgColor = SuccessMintContainer
            borderColor = SuccessMint.copy(alpha = 0.45f)
            accent = SuccessMint
            Icons.Outlined.CheckCircle
        }
        ImportLineStatus.DUPLICATE_IN_DECK, ImportLineStatus.DUPLICATE_IN_BATCH -> {
            bgColor = WarningAmberContainer
            borderColor = WarningAmber.copy(alpha = 0.45f)
            accent = WarningAmber
            Icons.Outlined.WarningAmber
        }
        ImportLineStatus.ERROR -> {
            bgColor = MissedCoralContainer
            borderColor = MissedCoral.copy(alpha = 0.45f)
            accent = MissedCoral
            Icons.Outlined.ErrorOutline
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (item.status == ImportLineStatus.ERROR) {
                Text(
                    text = "Línea ${item.lineNumber}: ${item.reason}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
                Text(
                    text = item.raw,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                Text(
                    text = item.front,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
                Text(
                    text = item.back,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (item.reason != null) {
                    Text(
                        text = "Línea ${item.lineNumber} · ${item.reason}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }
        }
    }
}
