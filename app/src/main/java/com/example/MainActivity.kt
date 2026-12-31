package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AcademicPeriodEntity
import com.example.data.BackupPrefs
import com.example.data.BackupSerializer
import com.example.data.DeckEntity
import com.example.data.FeynmanTopicEntity
import com.example.data.FlashcardEntity
import com.example.data.PeriodDeleteStats
import com.example.data.StatsScopeFilter
import com.example.data.StudyDatabase
import com.example.data.StudyRepository
import com.example.data.SubjectEntity
import com.example.data.SubjectFilter
import com.example.ui.DeckDetailUiState
import com.example.ui.StudyViewModel
import com.example.ui.StudyViewModelFactory
import com.example.ui.components.AcademicPeriodEditorDialog
import com.example.ui.components.AddConnectionDialog
import com.example.ui.components.AppTab
import com.example.ui.components.BackupDialog
import com.example.ui.components.BackupImportConfirmDialog
import com.example.ui.components.ConnectionModalMode
import com.example.ui.components.DeckEditorDialog
import com.example.ui.components.DeleteDeckDialog
import com.example.ui.components.DeleteFeynmanTopicDialog
import com.example.ui.components.DeleteFlashcardDialog
import com.example.ui.components.DeletePeriodDialog
import com.example.ui.components.FeynmanHistoryDialog
import com.example.ui.components.FeynmanTopicDetailDialog
import com.example.ui.components.FeynmanTopicEditorDialog
import com.example.ui.components.FlashcardDetailDialog
import com.example.ui.components.FlashcardEditorDialog
import com.example.ui.components.GlassBottomNavBar
import com.example.ui.components.MidnightAtmosphereBackground
import com.example.ui.components.PeriodSwitchConfirmDialog
import com.example.ui.components.SubjectEditorDialog
import com.example.ui.components.SubjectsDialog
import com.example.ui.components.TutorialDialog
import com.example.ui.screens.AcademicArchiveScreen
import com.example.ui.screens.AcademicPeriodsScreen
import com.example.ui.screens.CreateMode
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.DeckDetailScreen
import com.example.ui.screens.FeynmanScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReviewScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.SubjectDetailScreen
import com.example.ui.theme.LumenTheme
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val database = StudyDatabase.getInstance(applicationContext)
        val repository = StudyRepository(database)
        val backupPrefs = BackupPrefs(applicationContext)

        setContent {
            LumenTheme {
                val vm: StudyViewModel = viewModel(
                    factory = StudyViewModelFactory(repository, backupPrefs)
                )
                LumenApp(viewModel = vm)
            }
        }
    }
}

private const val EDITOR_MODE_CREATE = "create"
private const val EDITOR_MODE_EDIT = "edit"

@Composable
private fun LumenApp(viewModel: StudyViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val deckDetailState by viewModel.deckDetailState.collectAsStateWithLifecycle()
    val subjectDetailState by viewModel.subjectDetailState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val statsState by viewModel.statsState.collectAsStateWithLifecycle()
    val activeTopicExplanationLogs by viewModel.activeTopicExplanationLogs.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val backupPrefs = remember(context) { BackupPrefs(context) }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var createInitialMode by rememberSaveable { mutableStateOf(CreateMode.CARD) }
    var showTutorialDialog by rememberSaveable { mutableStateOf(!backupPrefs.hasSeenTutorial()) }

    // Knowledge Explorer / Editor dialogs (saveable primitives only; entities resolved from uiState)
    var cardDetailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var cardEditorMode by rememberSaveable { mutableStateOf<String?>(null) }
    var cardEditorTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var cardToDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deckToEditId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deckDeleteTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deckDeleteCardCount by rememberSaveable { mutableIntStateOf(0) }
    var deckDeleteTopicsCount by rememberSaveable { mutableIntStateOf(0) }
    var topicDetailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var topicToEditId by rememberSaveable { mutableStateOf<Long?>(null) }
    var topicToDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }

    // Phase 04 Academic dialogs
    var showCreatePeriodDialog by rememberSaveable { mutableStateOf(false) }
    var periodToEditId by rememberSaveable { mutableStateOf<Long?>(null) }
    var periodDeleteTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var periodDeleteSubjectsCount by rememberSaveable { mutableIntStateOf(0) }
    var periodDeleteDecksCount by rememberSaveable { mutableIntStateOf(0) }
    var periodDeleteCardsCount by rememberSaveable { mutableIntStateOf(0) }
    var periodDeleteTopicsCount by rememberSaveable { mutableIntStateOf(0) }
    var subjectEditorMode by rememberSaveable { mutableStateOf<String?>(null) }
    var subjectEditorTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var connectionModalModeName by rememberSaveable { mutableStateOf<String?>(null) }
    var connectionModalSubjectId by rememberSaveable { mutableStateOf<Long?>(null) }

    // Auto-open card detail when navigating from Global Search into a deck
    LaunchedEffect(uiState.pendingOpenCardId, deckDetailState) {
        val targetId = uiState.pendingOpenCardId ?: return@LaunchedEffect
        val ready = deckDetailState as? DeckDetailUiState.Ready ?: return@LaunchedEffect
        val card = ready.cards.firstOrNull { it.id == targetId }
            ?: uiState.flashcards.firstOrNull { it.id == targetId }
        if (card != null) {
            cardDetailId = card.id
            viewModel.consumePendingOpenCard()
        }
    }

    // Reliable keyboard detection across API levels to hide bottom nav bar cleanly
    val isKeyboardOpen = WindowInsets.ime.getBottom(density) > 0
    val isInSecondaryScreen = uiState.isGlobalSearchOpen ||
        uiState.activeDeckDetailId != null ||
        uiState.activeSubjectDetailId != null ||
        uiState.isPeriodsManagerOpen ||
        uiState.isArchiveOpen ||
        uiState.isStatsOpen
    val showBottomBar = !isKeyboardOpen && !isInSecondaryScreen

    // SAF JSON Export Launcher (zero permissions required)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = viewModel.consumePendingExport() ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("No se pudo abrir el archivo destino.")
                }
            }.onSuccess {
                viewModel.notifyExportSuccess()
            }.onFailure {
                viewModel.showFeedback("No se pudo guardar el archivo JSON.", isError = true)
            }
        }
    }

    val startExportFlow: () -> Unit = {
        viewModel.prepareExportJson {
            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            exportLauncher.launch("lumen-respaldo-$dateStr.json")
        }
    }

    // SAF JSON Import Launcher (zero permissions required, bounded read to avoid OOM)
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val maxBytes = BackupSerializer.MAX_BACKUP_BYTES
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val out = ByteArrayOutputStream()
                        val buffer = ByteArray(8 * 1024)
                        var total = 0
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            total += read
                            if (total > maxBytes) {
                                throw IllegalArgumentException(
                                    "El archivo supera el límite seguro de ${maxBytes / (1024 * 1024)} MB."
                                )
                            }
                            out.write(buffer, 0, read)
                        }
                        out.toString(Charsets.UTF_8.name())
                    } ?: error("No se pudo leer el archivo seleccionado.")
                }
            }.onSuccess { json ->
                viewModel.stageImportBackupJson(json)
            }.onFailure { error ->
                viewModel.showFeedback(
                    error.message ?: "No se pudo leer el archivo JSON.",
                    isError = true
                )
            }
        }
    }

    // Refresh due counts and 7-day backup reminder on resume and every minute in foreground
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTimeAndPrefs()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            viewModel.refreshTimeAndPrefs()
        }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        if (uiState.feedbackMessage != null) {
            delay(2800L)
            viewModel.clearFeedback()
        }
    }

    BackHandler(enabled = !isInSecondaryScreen && uiState.currentTab != AppTab.HOME) {
        viewModel.selectTab(AppTab.HOME)
    }

    MidnightAtmosphereBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .imePadding()
        ) {
            when {
                uiState.isGlobalSearchOpen -> {
                    GlobalSearchScreen(
                        query = uiState.globalSearchQuery,
                        searchState = searchState,
                        isKeyboardOpen = isKeyboardOpen,
                        onQueryChange = { viewModel.setGlobalSearchQuery(it) },
                        onOpenDeck = { deck -> viewModel.openDeckDetail(deck.id) },
                        onOpenCard = { card -> viewModel.openDeckDetail(card.deckId, cardIdToOpen = card.id) },
                        onOpenTopic = { topic -> viewModel.openFeynmanTopicFromSearch(topic) },
                        onBack = { viewModel.closeGlobalSearch() }
                    )
                }

                uiState.isStatsOpen -> {
                    StatsScreen(
                        stats = statsState,
                        periods = uiState.academicPeriods,
                        subjects = uiState.subjects,
                        activeScopeFilter = uiState.statsScopeFilter,
                        onSelectScopeFilter = { viewModel.setStatsScopeFilter(it) },
                        isKeyboardOpen = isKeyboardOpen,
                        onBack = { viewModel.closeStats() },
                        onOpenTopicHistory = { topicId -> viewModel.openFeynmanTopicHistory(topicId) },
                        onOpenDeckFromCard = { deckId, cardId ->
                            viewModel.openDeckDetail(deckId, cardIdToOpen = cardId)
                        }
                    )
                }

                uiState.activeDeckDetailId != null -> {
                    DeckDetailScreen(
                        state = deckDetailState,
                        searchQuery = uiState.deckDetailSearchQuery,
                        isKeyboardOpen = isKeyboardOpen,
                        onBack = { viewModel.closeDeckDetail() },
                        onSearchQueryChange = { viewModel.setDeckDetailSearchQuery(it) },
                        onSortOrderChange = { viewModel.setDeckDetailSortOrder(it) },
                        onStartReview = { deckId -> viewModel.startReviewForDeck(deckId) },
                        onEditDeck = { deck -> deckToEditId = deck.id },
                        onRequestDeleteDeck = { deck, cardCount, linkedTopics ->
                            deckDeleteTargetId = deck.id
                            deckDeleteCardCount = cardCount
                            deckDeleteTopicsCount = linkedTopics
                        },
                        onCreateCard = { deckId ->
                            cardEditorMode = EDITOR_MODE_CREATE
                            cardEditorTargetId = deckId
                        },
                        onOpenCard = { card -> cardDetailId = card.id },
                        onEditCard = { card ->
                            cardEditorMode = EDITOR_MODE_EDIT
                            cardEditorTargetId = card.id
                        },
                        onDeleteCard = { card -> cardToDeleteId = card.id }
                    )
                }

                uiState.activeSubjectDetailId != null -> {
                    SubjectDetailScreen(
                        state = subjectDetailState,
                        onBack = { viewModel.closeSubjectDetail() },
                        onUnlockEditing = { viewModel.unlockActiveSubjectForEditing() },
                        onEditSubject = { subj ->
                            subjectEditorMode = EDITOR_MODE_EDIT
                            subjectEditorTargetId = subj.id
                        },
                        onOpenDeck = { deckId -> viewModel.openDeckDetail(deckId) },
                        onOpenFeynmanTopic = { topicId ->
                            val topic = uiState.topics.firstOrNull { it.id == topicId }
                            if (topic != null) viewModel.chooseFeynmanTopic(topic)
                        },
                        onOpenStatsForSubject = { subjectId ->
                            viewModel.openStats(StatsScopeFilter.Subject(subjectId))
                        },
                        onOpenLinkedSubjectReadOnly = { targetId, originName ->
                            viewModel.openSubjectDetail(targetId, readOnlyFromSubjectName = originName)
                        },
                        onRequestAddConnection = { mode, subj ->
                            connectionModalModeName = mode.name
                            connectionModalSubjectId = subj.id
                        },
                        onDeleteRelation = { relId -> viewModel.deleteCurriculumRelation(relId) },
                        onToggleStudyLinkActive = { linkId, active ->
                            viewModel.setStudyLinkActive(linkId, active)
                        },
                        onDeleteStudyLink = { linkId -> viewModel.deleteStudyLink(linkId) }
                    )
                }

                uiState.isPeriodsManagerOpen -> {
                    AcademicPeriodsScreen(
                        periodCards = uiState.periodCards,
                        unassignedSubjects = uiState.unassignedSubjectSummaries.map { it.subject },
                        onBack = { viewModel.closePeriodsManager() },
                        onCreatePeriod = { showCreatePeriodDialog = true },
                        onEditPeriod = { p -> periodToEditId = p.id },
                        onActivatePeriod = { p -> viewModel.requestActivatePeriod(p) },
                        onChangePeriodStatus = { id, status -> viewModel.setPeriodStatus(id, status) },
                        onRequestDeletePeriod = { p ->
                            scope.launch {
                                val stats = viewModel.getPeriodDeleteStats(p.id)
                                periodDeleteTargetId = p.id
                                periodDeleteSubjectsCount = stats.subjectsCount
                                periodDeleteDecksCount = stats.decksCount
                                periodDeleteCardsCount = stats.cardsCount
                                periodDeleteTopicsCount = stats.topicsCount
                            }
                        },
                        onCreateSubjectInPeriod = { pid ->
                            subjectEditorMode = EDITOR_MODE_CREATE
                            subjectEditorTargetId = pid
                        },
                        onOpenSubject = { sid -> viewModel.openSubjectDetail(sid) },
                        onOpenArchive = { viewModel.openArchive() }
                    )
                }

                uiState.isArchiveOpen -> {
                    AcademicArchiveScreen(
                        archivedPeriods = uiState.archivedPeriodCards,
                        allSubjects = uiState.subjects,
                        studyLinks = uiState.studyLinks,
                        onBack = { viewModel.closeArchive() },
                        onOpenSubject = { sid ->
                            viewModel.openSubjectDetail(sid, readOnlyFromSubjectName = "Archivo académico")
                        },
                        onOpenPeriodStats = { pid -> viewModel.openStats(StatsScopeFilter.Period(pid)) },
                        onReactivatePeriod = { pid ->
                            val target = uiState.academicPeriods.firstOrNull { it.id == pid }
                            if (target != null) viewModel.requestActivatePeriod(target)
                        }
                    )
                }

                else -> {
                    AnimatedContent(
                        targetState = uiState.currentTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "main_tab_switch",
                        modifier = Modifier.fillMaxSize()
                    ) { tab ->
                        when (tab) {
                            AppTab.HOME -> HomeScreen(
                                uiState = uiState,
                                stats = statsState,
                                isKeyboardOpen = isKeyboardOpen,
                                onOpenSearch = { viewModel.openGlobalSearch() },
                                onOpenBackup = { viewModel.setShowBackupDialog(true) },
                                onQuickExport = startExportFlow,
                                onSelectSubjectFilter = { viewModel.setHomeSubjectFilter(it) },
                                onManageSubjects = { viewModel.setShowSubjectsDialog(true) },
                                onAssignDeckSubject = { deckId, subjectId ->
                                    viewModel.assignDeckSubject(deckId, subjectId)
                                },
                                onStartReviewAll = {
                                    if (uiState.totalDueToday > 0) {
                                        viewModel.setReviewSubjectFilter(SubjectFilter.ALL)
                                        viewModel.startReviewForDeck(null)
                                    } else {
                                        viewModel.startPracticeAllGlobal()
                                    }
                                },
                                onOpenDeckDetail = { deckId -> viewModel.openDeckDetail(deckId) },
                                onOpenDeckReview = { deckId -> viewModel.startReviewForDeck(deckId) },
                                onEditDeck = { deck -> deckToEditId = deck.id },
                                onRequestDeleteDeck = { deck, cardCount, linkedTopics ->
                                    deckDeleteTargetId = deck.id
                                    deckDeleteCardCount = cardCount
                                    deckDeleteTopicsCount = linkedTopics
                                },
                                onOpenFeynman = { viewModel.selectTab(AppTab.FEYNMAN) },
                                onOpenStats = { viewModel.openStats() },
                                onOpenPeriodsManager = { viewModel.openPeriodsManager() },
                                onOpenArchive = { viewModel.openArchive() },
                                onOpenTutorial = { showTutorialDialog = true },
                                onOpenSubjectDetail = { sid -> viewModel.openSubjectDetail(sid) },
                                onOpenCreate = {
                                    createInitialMode = CreateMode.DECK
                                    viewModel.selectTab(AppTab.CREATE)
                                }
                            )

                            AppTab.REVIEW -> ReviewScreen(
                                uiState = uiState,
                                isKeyboardOpen = isKeyboardOpen,
                                onSelectSubjectFilter = { viewModel.setReviewSubjectFilter(it) },
                                onSelectDeck = { deckId -> viewModel.startReviewForDeck(deckId) },
                                onFlipCard = { viewModel.flipCurrentCard() },
                                onAnswerCard = { knewIt -> viewModel.answerCurrentCard(knewIt) },
                                onUndo = { viewModel.undoLastReviewAnswer() },
                                onPracticeAll = { viewModel.startPracticeAllInCurrentDeck() },
                                onBackHome = { viewModel.selectTab(AppTab.HOME) },
                                onOpenCreate = {
                                    createInitialMode = CreateMode.CARD
                                    viewModel.selectTab(AppTab.CREATE)
                                }
                            )

                            AppTab.FEYNMAN -> FeynmanScreen(
                                uiState = uiState,
                                isKeyboardOpen = isKeyboardOpen,
                                onSelectSubjectFilter = { viewModel.setFeynmanSubjectFilter(it) },
                                onAssignTopicSubject = { topicId, subjectId ->
                                    viewModel.assignTopicSubject(topicId, subjectId)
                                },
                                onChooseTopic = { viewModel.chooseFeynmanTopic(it) },
                                onExplanationChange = { viewModel.updateFeynmanExplanation(it) },
                                onGoToCompare = { viewModel.goToFeynmanCompare() },
                                onBackToStep = { viewModel.backToFeynmanStep(it) },
                                onTogglePointCovered = { viewModel.toggleFeynmanPointCovered(it) },
                                onConvertMissing = { deckId -> viewModel.convertMissingPointsToFlashcards(deckId) },
                                onOpenTopicDetail = { topic -> topicDetailId = topic.id },
                                onEditTopic = { topic -> topicToEditId = topic.id },
                                onDeleteTopic = { viewModel.deleteFeynmanTopic(it) },
                                onOpenCreateTopic = {
                                    createInitialMode = CreateMode.TOPIC
                                    viewModel.selectTab(AppTab.CREATE)
                                }
                            )

                            AppTab.CREATE -> CreateScreen(
                                uiState = uiState,
                                isKeyboardOpen = isKeyboardOpen,
                                initialMode = createInitialMode,
                                onCreateDeck = { name, desc, colorIdx, subjectId ->
                                    viewModel.createDeck(name, desc, colorIdx, subjectId)
                                },
                                onCreateCard = { deckId, front, back ->
                                    viewModel.createFlashcard(deckId, front, back)
                                },
                                onImportQuickCards = { deckId, pairs ->
                                    viewModel.importQuickFlashcards(deckId, pairs)
                                },
                                onCreateTopic = { title, deckId, subjectId, rawPoints ->
                                    viewModel.createFeynmanTopic(title, deckId, subjectId, rawPoints)
                                },
                                onManageSubjects = { viewModel.setShowSubjectsDialog(true) },
                                onOpenSearch = { viewModel.openGlobalSearch() },
                                onOpenDeckDetail = { deckId -> viewModel.openDeckDetail(deckId) }
                            )
                        }
                    }
                }
            }

            // Floating Glass Bottom Nav Bar — hidden while keyboard or secondary screen is open
            AnimatedVisibility(
                visible = showBottomBar,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                GlassBottomNavBar(
                    currentTab = uiState.currentTab,
                    pendingCount = uiState.totalDueToday,
                    onSelectTab = { tab ->
                        if (tab == AppTab.CREATE) {
                            createInitialMode = CreateMode.CARD
                        }
                        viewModel.selectTab(tab)
                    }
                )
            }

            // Floating Feedback Pill (clears bottom bar when visible, sits above keyboard otherwise)
            val toastBottomPadding = if (showBottomBar) 104.dp else 16.dp
            AnimatedVisibility(
                visible = uiState.feedbackMessage != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = toastBottomPadding)
                    .then(
                        if (isKeyboardOpen) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    )
            ) {
                val accent = if (uiState.isFeedbackError) MissedCoral else SuccessMint
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MidnightElevated.copy(alpha = 0.96f))
                        .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (uiState.isFeedbackError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = uiState.feedbackMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }
        }
    }

    if (uiState.showBackupDialog) {
        BackupDialog(
            subjectsCount = uiState.subjects.size,
            decksCount = uiState.decks.size,
            cardsCount = uiState.flashcards.size,
            topicsCount = uiState.topics.size,
            lastExportedAt = uiState.lastExportedAt,
            onExportJson = startExportFlow,
            onImportJson = {
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onDismiss = { viewModel.setShowBackupDialog(false) }
        )
    }

    uiState.pendingImportSummary?.let { incoming ->
        BackupImportConfirmDialog(
            incoming = incoming,
            currentSubjects = uiState.subjects.size,
            currentDecks = uiState.decks.size,
            currentCards = uiState.flashcards.size,
            currentTopics = uiState.topics.size,
            currentReviewLogs = uiState.totalReviewLogsCount,
            currentExplanations = uiState.totalExplanationLogsCount,
            currentPeriods = uiState.academicPeriods.size,
            currentRelations = uiState.curriculumRelations.size,
            currentStudyLinks = uiState.studyLinks.size,
            onConfirm = { viewModel.confirmPendingImport() },
            onCancel = { viewModel.cancelPendingImport() }
        )
    }

    if (uiState.showSubjectsDialog) {
        SubjectsDialog(
            subjects = uiState.subjects,
            onCreateSubject = { viewModel.createSubject(it) },
            onRenameSubject = { subject, newName -> viewModel.renameSubject(subject, newName) },
            onDeleteSubject = { viewModel.deleteSubject(it) },
            onDismiss = { viewModel.setShowSubjectsDialog(false) }
        )
    }

    // Flashcard Detail Dialog
    cardDetailId?.let { id ->
        val freshCard = uiState.flashcards.firstOrNull { it.id == id }
        if (freshCard != null) {
            val deck = uiState.decks.firstOrNull { it.id == freshCard.deckId }
            val subjectName = deck?.subjectId?.let { sid ->
                uiState.subjects.firstOrNull { it.id == sid }?.name
            } ?: SubjectFilter.NO_SUBJECT_LABEL
            FlashcardDetailDialog(
                card = freshCard,
                deckName = deck?.name ?: "Mazo",
                subjectName = subjectName,
                onEdit = {
                    cardDetailId = null
                    cardEditorMode = EDITOR_MODE_EDIT
                    cardEditorTargetId = freshCard.id
                },
                onDelete = {
                    cardDetailId = null
                    cardToDeleteId = freshCard.id
                },
                onDismiss = { cardDetailId = null }
            )
        }
    }

    // Flashcard Create / Edit Dialog
    cardEditorMode?.let { mode ->
        val editing = if (mode == EDITOR_MODE_EDIT) {
            cardEditorTargetId?.let { tid -> uiState.flashcards.firstOrNull { it.id == tid } }
        } else null
        val initialDeckId = when (mode) {
            EDITOR_MODE_CREATE -> cardEditorTargetId
            EDITOR_MODE_EDIT -> editing?.deckId
            else -> null
        }
        if (mode == EDITOR_MODE_CREATE || editing != null) {
            FlashcardEditorDialog(
                editingCard = editing,
                initialDeckId = initialDeckId,
                subjects = uiState.subjects,
                decks = uiState.decks,
                onSave = { deckId, front, back ->
                    if (editing == null) {
                        viewModel.createFlashcard(deckId, front, back)
                    } else {
                        viewModel.updateFlashcardContent(editing.id, deckId, front, back)
                    }
                    cardEditorMode = null
                    cardEditorTargetId = null
                },
                onDismiss = {
                    cardEditorMode = null
                    cardEditorTargetId = null
                }
            )
        }
    }

    // Flashcard Delete Confirmation
    cardToDeleteId?.let { id ->
        val card = uiState.flashcards.firstOrNull { it.id == id }
        if (card != null) {
            DeleteFlashcardDialog(
                card = card,
                onConfirm = {
                    viewModel.deleteFlashcard(card.id)
                    cardToDeleteId = null
                },
                onDismiss = { cardToDeleteId = null }
            )
        }
    }

    // Deck Editor Dialog
    deckToEditId?.let { id ->
        val deck = uiState.decks.firstOrNull { it.id == id }
        if (deck != null) {
            DeckEditorDialog(
                deck = deck,
                subjects = uiState.subjects,
                onSave = { name, desc, colorIdx, subjectId ->
                    viewModel.updateDeckDetails(deck.id, name, desc, colorIdx, subjectId)
                    deckToEditId = null
                },
                onDismiss = { deckToEditId = null }
            )
        }
    }

    // Safe Deck Deletion Dialog (protects flashcards from accidental CASCADE delete)
    deckDeleteTargetId?.let { id ->
        val deck = uiState.decks.firstOrNull { it.id == id }
        if (deck != null) {
            val otherDecks = uiState.decks.filter { it.id != deck.id }
            DeleteDeckDialog(
                deck = deck,
                cardCount = deckDeleteCardCount,
                linkedTopicsCount = deckDeleteTopicsCount,
                otherDecks = otherDecks,
                onDeleteEmpty = {
                    viewModel.deleteDeckIfEmpty(deck.id) { actualCount ->
                        deckDeleteTargetId = deck.id
                        deckDeleteCardCount = actualCount
                    }
                    deckDeleteTargetId = null
                },
                onReassignAndDelete = { targetDeckId ->
                    viewModel.reassignCardsAndDeleteDeck(deck.id, targetDeckId)
                    deckDeleteTargetId = null
                },
                onDeleteWithCards = {
                    viewModel.deleteDeckWithCards(deck.id)
                    deckDeleteTargetId = null
                },
                onDismiss = { deckDeleteTargetId = null }
            )
        }
    }

    // Feynman Topic Detail Dialog
    topicDetailId?.let { id ->
        val freshTopic = uiState.topics.firstOrNull { it.id == id }
        if (freshTopic != null) {
            val deckName = freshTopic.deckId?.let { did -> uiState.decks.firstOrNull { it.id == did }?.name }
            val subjectName = freshTopic.subjectId?.let { sid ->
                uiState.subjects.firstOrNull { it.id == sid }?.name
            } ?: SubjectFilter.NO_SUBJECT_LABEL
            FeynmanTopicDetailDialog(
                topic = freshTopic,
                deckName = deckName,
                subjectName = subjectName,
                onPractice = {
                    topicDetailId = null
                    viewModel.chooseFeynmanTopic(freshTopic)
                },
                onEdit = {
                    topicDetailId = null
                    topicToEditId = freshTopic.id
                },
                onDelete = {
                    topicDetailId = null
                    topicToDeleteId = freshTopic.id
                },
                onOpenHistory = {
                    topicDetailId = null
                    viewModel.openFeynmanTopicHistory(freshTopic.id)
                },
                onDismiss = { topicDetailId = null }
            )
        }
    }

    // Feynman Topic Editor Dialog
    topicToEditId?.let { id ->
        val topic = uiState.topics.firstOrNull { it.id == id }
        if (topic != null) {
            FeynmanTopicEditorDialog(
                topic = topic,
                subjects = uiState.subjects,
                decks = uiState.decks,
                onSave = { title, deckId, subjectId, rawPoints ->
                    viewModel.updateFeynmanTopicDetails(topic.id, title, deckId, subjectId, rawPoints)
                    topicToEditId = null
                },
                onDismiss = { topicToEditId = null }
            )
        }
    }

    // Feynman Topic Delete Confirmation
    topicToDeleteId?.let { id ->
        val topic = uiState.topics.firstOrNull { it.id == id }
        if (topic != null) {
            DeleteFeynmanTopicDialog(
                topic = topic,
                onConfirm = {
                    viewModel.deleteFeynmanTopic(topic.id)
                    topicToDeleteId = null
                },
                onDismiss = { topicToDeleteId = null }
            )
        }
    }

    // Feynman Explanation History Dialog
    uiState.activeFeynmanHistoryTopicId?.let { topicId ->
        val topic = uiState.topics.firstOrNull { it.id == topicId }
        if (topic != null) {
            FeynmanHistoryDialog(
                topic = topic,
                logs = activeTopicExplanationLogs,
                onPractice = {
                    viewModel.closeFeynmanTopicHistory()
                    viewModel.chooseFeynmanTopic(topic)
                    viewModel.selectTab(AppTab.FEYNMAN)
                },
                onDismiss = { viewModel.closeFeynmanTopicHistory() }
            )
        }
    }

    // Phase 04: Academic Period Create / Edit Dialog
    if (showCreatePeriodDialog || periodToEditId != null) {
        val editing = periodToEditId?.let { pid -> uiState.academicPeriods.firstOrNull { it.id == pid } }
        if (showCreatePeriodDialog || editing != null) {
            AcademicPeriodEditorDialog(
                editingPeriod = editing,
                onSave = { name, year, startMs, endMs, status ->
                    if (editing == null) {
                        viewModel.createAcademicPeriod(name, year, startMs, endMs, status)
                    } else {
                        viewModel.updateAcademicPeriod(editing, name, year, startMs, endMs)
                    }
                    showCreatePeriodDialog = false
                    periodToEditId = null
                },
                onDismiss = {
                    showCreatePeriodDialog = false
                    periodToEditId = null
                }
            )
        }
    }

    // Phase 04: Single-Active Period Switch Confirmation
    uiState.pendingPeriodActivation?.let { req ->
        PeriodSwitchConfirmDialog(
            currentActive = req.currentActivePeriod,
            targetPeriod = req.targetPeriod,
            onConfirm = { previousTargetStatus ->
                viewModel.confirmActivatePeriod(req.targetPeriod.id, previousTargetStatus)
            },
            onCancel = { viewModel.cancelPeriodActivation() }
        )
    }

    // Phase 04: Safe Period Delete Confirmation
    periodDeleteTargetId?.let { id ->
        val period = uiState.academicPeriods.firstOrNull { it.id == id }
        if (period != null) {
            val stats = PeriodDeleteStats(
                subjectsCount = periodDeleteSubjectsCount,
                decksCount = periodDeleteDecksCount,
                cardsCount = periodDeleteCardsCount,
                topicsCount = periodDeleteTopicsCount
            )
            DeletePeriodDialog(
                period = period,
                stats = stats,
                onDeleteKeepingSubjects = {
                    viewModel.deletePeriodKeepingSubjects(period.id)
                    periodDeleteTargetId = null
                },
                onDeleteWithSubjects = {
                    viewModel.deletePeriodWithSubjects(period.id)
                    periodDeleteTargetId = null
                },
                onDismiss = { periodDeleteTargetId = null }
            )
        }
    }

    // Phase 04: Subject Create / Edit Dialog (with code, description, period, status)
    subjectEditorMode?.let { mode ->
        val editing = if (mode == EDITOR_MODE_EDIT) {
            subjectEditorTargetId?.let { sid -> uiState.subjects.firstOrNull { it.id == sid } }
        } else null
        val defaultPeriodId = when (mode) {
            EDITOR_MODE_CREATE -> subjectEditorTargetId
            EDITOR_MODE_EDIT -> editing?.periodId
            else -> null
        }
        if (mode == EDITOR_MODE_CREATE || editing != null) {
            SubjectEditorDialog(
                editingSubject = editing,
                periods = uiState.academicPeriods,
                defaultPeriodId = defaultPeriodId,
                onSave = { name, code, description, periodId, status ->
                    if (editing == null) {
                        viewModel.createSubjectWithDetails(name, code, description, periodId, status)
                    } else {
                        viewModel.updateSubjectDetails(editing, name, code, description, periodId, status)
                    }
                    subjectEditorMode = null
                    subjectEditorTargetId = null
                },
                onDismiss = {
                    subjectEditorMode = null
                    subjectEditorTargetId = null
                }
            )
        }
    }

    // Phase 04: Curricular Relation / Personal Study Link Dialog
    val resolvedConnectionMode = connectionModalModeName?.let { name ->
        ConnectionModalMode.entries.firstOrNull { it.name == name }
    }
    val resolvedConnectionSubject = connectionModalSubjectId?.let { sid ->
        uiState.subjects.firstOrNull { it.id == sid }
    }
    if (resolvedConnectionMode != null && resolvedConnectionSubject != null) {
        val candidates = uiState.subjects.filter { it.id != resolvedConnectionSubject.id }
        val periodNameById = uiState.academicPeriods.associate { it.id to it.name }
        AddConnectionDialog(
            mode = resolvedConnectionMode,
            currentSubject = resolvedConnectionSubject,
            candidates = candidates,
            periodNameById = periodNameById,
            onConfirm = { selectedId, noteOrLabel ->
                when (resolvedConnectionMode) {
                    ConnectionModalMode.PREREQUISITE_NEEDED ->
                        viewModel.addPrerequisite(selectedId, resolvedConnectionSubject.id, noteOrLabel)
                    ConnectionModalMode.PREREQUISITE_UNLOCKS ->
                        viewModel.addPrerequisite(resolvedConnectionSubject.id, selectedId, noteOrLabel)
                    ConnectionModalMode.COREQUISITE ->
                        viewModel.addCorequisite(resolvedConnectionSubject.id, selectedId, noteOrLabel)
                    ConnectionModalMode.STUDY_LINK ->
                        viewModel.addStudyLink(resolvedConnectionSubject.id, selectedId, noteOrLabel)
                }
                connectionModalModeName = null
                connectionModalSubjectId = null
            },
            onDismiss = {
                connectionModalModeName = null
                connectionModalSubjectId = null
            }
        )
    }

    if (showTutorialDialog) {
        TutorialDialog(
            onFinish = {
                backupPrefs.markTutorialSeen()
                showTutorialDialog = false
            }
        )
    }
}

