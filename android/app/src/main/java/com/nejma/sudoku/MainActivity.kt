package com.nejma.sudoku

import com.nejma.sudoku.ui.screens.ImportExportDialog
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import com.nejma.sudoku.ui.components.applyFullScreen
import com.nejma.sudoku.ui.components.safeTopPadding
import com.nejma.sudoku.ui.components.ScrollBack
import kotlinx.coroutines.flow.drop
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import com.nejma.sudoku.ui.components.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nejma.sudoku.data.AppTab
import com.nejma.sudoku.engine.Difficulty
import com.nejma.sudoku.engine.GameMode
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import com.nejma.sudoku.data.GameHistoryEntry
import com.nejma.sudoku.data.GameStatus
import com.nejma.sudoku.ui.screens.AcademyScreen
import com.nejma.sudoku.ui.screens.AcademyTrack
import com.nejma.sudoku.ui.screens.CourtyardScreen
import com.nejma.sudoku.ui.screens.DailyCalendarScreen
import com.nejma.sudoku.ui.screens.GameScreen
import com.nejma.sudoku.ui.components.MosaicWallBackground
import com.nejma.sudoku.ui.screens.MyPuzzlesScreen
import com.nejma.sudoku.ui.screens.WallScreen
import com.nejma.sudoku.ui.screens.WorkshopScreen
import com.nejma.sudoku.ui.theme.NejmaAppTheme
import com.nejma.sudoku.ui.theme.NejmaTheme
import com.nejma.sudoku.viewmodel.NejmaViewModel

class MainActivity : ComponentActivity() {
    private var fullScreen = true

    // Xiaomi and others bring the bar back after dialogs or app switching
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyFullScreen(window, fullScreen)
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.nejma.sudoku.data.AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = resources.configuration.layoutDirection
        enableEdgeToEdge()
        setContent {
            val vm: NejmaViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(state.settings.fullScreen) {
                fullScreen = state.settings.fullScreen
                applyFullScreen(window, fullScreen)
            }

            NejmaAppTheme(
                themeMode = state.settings.themeMode,
                highContrast = state.settings.highContrast,
                prizeTheme = state.settings.activePrizeTheme
            ) {
                NejmaRoot(vm = vm)
            }
        }
    }
}

@Composable
private fun NejmaRoot(vm: NejmaViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val colors = NejmaTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val libraryState = rememberSaveableStateHolder()
    var lastAcademyTrackName by rememberSaveable { mutableStateOf<String?>(null) }
    val lastAcademyTrack = lastAcademyTrackName?.let { runCatching { AcademyTrack.valueOf(it) }.getOrNull() }
    var regularAcademyScroll by rememberSaveable { mutableIntStateOf(0) }
    var killerAcademyScroll by rememberSaveable { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                vm.onAppBackgrounded()
            } else if (event == Lifecycle.Event.ON_START) {
                vm.onAppForegrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.dismissBanner()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        MosaicWallBackground(enabled = state.settings.decorativeFrame)
        // Primary four-tab scaffold (hidden beneath GameScreen when playing)
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (state.activeGame == null) {
                    NavigationBar(
                        containerColor = colors.card,
                        contentColor = colors.text,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            val icon = when (tab) {
                                AppTab.COURTYARD -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                AppTab.ACADEMY -> if (selected) Icons.Filled.School else Icons.Outlined.School
                                AppTab.WALL -> if (selected) Icons.Filled.GridView else Icons.Outlined.GridView
                                AppTab.WORKSHOP -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
                            }
                            val tabLabel = stringResource(
                                when (tab) {
                                    AppTab.COURTYARD -> R.string.tab_courtyard
                                    AppTab.ACADEMY -> R.string.tab_academy
                                    AppTab.WALL -> R.string.tab_wall
                                    AppTab.WORKSHOP -> R.string.tab_workshop
                                }
                            )
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = tabLabel) },
                                label = { Text(tabLabel) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.onAccent,
                                    selectedTextColor = colors.text,
                                    indicatorColor = colors.accent,
                                    unselectedIconColor = colors.textSecondary,
                                    unselectedTextColor = colors.textSecondary
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            val tabPager = rememberPagerState(initialPage = state.activeTab.ordinal) { AppTab.entries.size }
            // Tapping the bar moves the pager; swiping the pager updates the bar
            LaunchedEffect(state.activeTab) {
                val target = state.activeTab.ordinal
                if (tabPager.currentPage != target) {
                    if (state.reducedMotion) tabPager.scrollToPage(target) else tabPager.animateScrollToPage(target)
                }
            }
            LaunchedEffect(tabPager) {
                snapshotFlow { tabPager.settledPage }.drop(1).collect { page ->
                    vm.selectTab(AppTab.entries[page])
                }
            }

            HorizontalPager(
                state = tabPager,
                userScrollEnabled = state.activeLesson == null && state.activeGame == null,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) { page ->
                val tab = AppTab.entries[page]
                // The Academy pads its own inner screens so its door can reach the top edge
                Box(modifier = if (tab == AppTab.ACADEMY) Modifier else Modifier.safeTopPadding()) {
                    when (tab) {
                        AppTab.COURTYARD -> CourtyardScreen(
                            state = state,
                            onOpenDailyCalendar = { vm.openDailyCalendar(true) },
                            onContinue = vm::continueSavedGame,
                            onQuickStart = { mode -> vm.openQuickStartDialog(mode) },
                            onSurpriseMe = vm::startSurpriseGame,
                            onOpenMyPuzzles = { vm.openMyPuzzles(true) }
                        )
                        AppTab.ACADEMY -> AcademyScreen(
                            lessonStates = state.profile.lessonStates,
                            activeLesson = state.activeLesson,
                            onSelectLesson = vm::openLesson,
                            onUpdateLessonState = vm::updateLessonState,
                            onRetakeLesson = vm::retakeLesson,
                            onResetWholeRoute = vm::resetWholeAcademyRoute,
                            onResetKillerTrack = vm::resetKillerTrack,
                            onCompleteLesson = vm::completeLesson,
                            reducedMotion = state.reducedMotion,
                            lastUsedTrack = lastAcademyTrack,
                            onLastUsedTrackChange = { lastAcademyTrackName = it.name },
                            regularScrollPos = regularAcademyScroll,
                            onRegularScrollPosChange = { regularAcademyScroll = it },
                            killerScrollPos = killerAcademyScroll,
                            onKillerScrollPosChange = { killerAcademyScroll = it }
                        )
                        AppTab.WALL -> ScrollBack(onBack = { vm.selectTab(AppTab.COURTYARD) }) {
                            WallScreen(
                                state = state,
                                onPlayWallDate = vm::startMissedDaily,
                                onSelectThemePrize = vm::selectOrBuyThemePrize,
                                onSelectTileStyle = vm::selectOrBuyTileStyle
                            )
                        }
                        AppTab.WORKSHOP -> ScrollBack(onBack = { vm.selectTab(AppTab.COURTYARD) }) {
                            WorkshopScreen(
                                settings = state.settings,
                                showImportExport = state.showImportExportDialog && !state.showMyPuzzles,
                                importFeedback = state.importFeedback,
                                isGradingImports = state.isGradingImports,
                                importProgressDone = state.importProgressDone,
                                importProgressTotal = state.importProgressTotal,
                                exportText = state.lastExportText ?: vm.buildExportText(),
                                onUpdateSettings = vm::updateSettings,
                                onOpenImportExport = vm::openImportExport,
                                onValidateImport = vm::validateAndImport,
                                onImportUri = vm::importFromUri,
                                onPlayImported = vm::playImportedPuzzle,
                                onExportCopied = vm::markExported,
                                onBuildBackupJson = vm::buildBackupJson,
                                onBackupSaved = vm::onBackupSaved,
                                onBackupFailed = vm::onBackupFailed,
                                onRestoreBackup = vm::restoreBackupJson,
                                onResetEverything = vm::resetEverything
                            )
                        }
                    }
                }
            }
        }

        // Active Game Screen overlay with smooth slide/fade transition
        AnimatedVisibility(
            visible = state.activeGame != null,
            enter = if (state.reducedMotion) fadeIn(tween(0)) else fadeIn(tween(220)) + slideInVertically { it / 16 },
            exit = if (state.reducedMotion) fadeOut(tween(0)) else fadeOut(tween(180)) + slideOutVertically { it / 16 }
        ) {
            val g = state.activeGame
            if (g != null) {
                GameScreen(
                    game = g,
                    settings = state.settings,
                    reducedMotion = state.reducedMotion,
                    winSummary = state.winSummary,
                    exportTextProvider = vm::buildExportText,
                    onBack = vm::exitGameScreen,
                    note = state.notes[g.puzzle.id].orEmpty(),
                    onSaveNote = { vm.saveNote(g.puzzle.id, it) },
                    onOpenSettings = vm::openSettingsFromGame,
                    onRestart = vm::restartCurrentGame,
                    onTogglePause = vm::togglePause,
                    onShared = vm::markExported,
                    onSelectCell = vm::selectCell,
                    onEnterDigit = vm::enterDigit,
                    onErase = vm::eraseSelected,
                    onToggleNotes = vm::toggleNotesMode,
                    onUndo = vm::undo,
                    onRedo = vm::redo,
                    onHintClick = vm::requestHint,
                    onHintLevelChange = vm::setHintLevel,
                    onHintApply = vm::applyHintMove,
                    onHintDismiss = vm::dismissHint,
                    onCombosToggle = vm::toggleCombosSheet,
                    onAutoFillNotes = vm::autoFillAllNotes,
                    onSolvePuzzle = vm::revealCurrentGame,
                    onPlayAnother = {
                        val mode = g.puzzle.mode
                        val diff = g.puzzle.difficulty
                        vm.exitGameScreen()
                        vm.startQuickGame(mode, diff)
                    }
                )
            }
        }

        // Quick-start difficulty picker dialog
        state.showQuickStartDialog?.let { mode ->
            DifficultyPickerDialog(
                mode = mode,
                onPick = { diff -> vm.startQuickGame(mode, diff) },
                onDismiss = { vm.openQuickStartDialog(null) }
            )
        }

        // Closable Surprise me mode picker dialog (Regular or Killer)
        if (state.showSurpriseDialog) {
            SurpriseMeDialog(
                onPickMode = { mode -> vm.startSurpriseForMode(mode) },
                onDismiss = { vm.openSurpriseDialog(false) }
            )
        }

        // Full-screen My Puzzles library overlay
        AnimatedVisibility(
            visible = state.showMyPuzzles && state.activeGame == null,
            enter = if (state.reducedMotion) fadeIn(tween(0)) else fadeIn(tween(200)) + slideInVertically { it / 16 },
            exit = if (state.reducedMotion) fadeOut(tween(0)) else fadeOut(tween(160)) + slideOutVertically { it / 16 }
        ) {
            libraryState.SaveableStateProvider("my_puzzles") {
            ScrollBack(onBack = { vm.openMyPuzzles(false) }, aboveSystemBar = true) {
                MyPuzzlesScreen(
                    items = state.libraryEntries,
                    notedPuzzleIds = state.notes.keys,
                gameResults = state.gameResults,
                    gameHistory = state.gameHistory,
                    undoEvent = state.undoDeleteEvent,
                    showMosaicBackground = state.settings.decorativeFrame,
                    isGradingImports = state.isGradingImports,
                    importProgressDone = state.importProgressDone,
                    importProgressTotal = state.importProgressTotal,
                    exportTextProvider = vm::exportPuzzleText,
                    onBack = { vm.openMyPuzzles(false) },
                    onPlay = vm::playLibraryPuzzle,
                    onRename = vm::renameLibraryPuzzle,
                    onReset = vm::resetLibraryPuzzle,
                    onDelete = vm::deleteLibraryPuzzle,
                    onUndoDelete = vm::undoDeleteLibraryPuzzle,
                    onClearUndo = vm::clearUndoDeleteEvent,
                    onExported = {},
                    onOpenImport = { vm.openImportExport(true) }
                )
            }
            }
        }

        // Import opened from My Puzzles stays on top of My Puzzles
        if (state.showMyPuzzles && state.showImportExportDialog && state.activeGame == null) {
            ImportExportDialog(
                initialExportText = state.lastExportText ?: vm.buildExportText(),
                feedback = state.importFeedback,
                isGradingImports = state.isGradingImports,
                importProgressDone = state.importProgressDone,
                importProgressTotal = state.importProgressTotal,
                onValidate = vm::validateAndImport,
                onImportUri = vm::importFromUri,
                onPlayImported = vm::playImportedPuzzle,
                onExportCopied = vm::markExported,
                onDismiss = { vm.openImportExport(false) }
            )
        }

        // Full-screen Daily Calendar overlay
        AnimatedVisibility(
            visible = state.showDailyCalendar && state.activeGame == null && !state.showMyPuzzles,
            enter = if (state.reducedMotion) fadeIn(tween(0)) else fadeIn(tween(200)) + slideInVertically { it / 16 },
            exit = if (state.reducedMotion) fadeOut(tween(0)) else fadeOut(tween(160)) + slideOutVertically { it / 16 }
        ) {
            ScrollBack(onBack = { vm.openDailyCalendar(false) }, aboveSystemBar = true) {
                DailyCalendarScreen(
                    todayDateKey = state.todayDateKey,
                    solvedDateKeys = state.profile.wallTiles.keys,
                    inProgressDateKeys = state.dailyInProgressKeys,
                    showMosaicBackground = state.settings.decorativeFrame,
                    onBack = { vm.openDailyCalendar(false) },
                    onSelectDate = vm::openDailyCalendarDate
                )
            }
        }

        // Subtle loading veil while generating a fresh unique puzzle
        if (state.isGenerating) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(32.dp))
                        Text(
                            text = stringResource(R.string.crafting_unique_tile),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.text
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DifficultyPickerDialog(
    mode: GameMode,
    onPick: (Difficulty) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NejmaTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        titleContentColor = colors.text,
        textContentColor = colors.text,
        title = {
            Text(
                text = stringResource(if (mode == GameMode.KILLER) R.string.new_killer_puzzle else R.string.new_regular_puzzle),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Difficulty.entries.forEach { diff ->
                    Surface(
                        onClick = { onPick(diff) },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.background,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_diff_${diff.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        diff.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.text
                                    )
                                    com.nejma.sudoku.ui.components.DifficultyDotMeter(
                                        rankOrder = diff.rankOrder,
                                        dotSize = 6.dp,
                                        spacing = 3.dp,
                                        filledColor = colors.accent,
                                        emptyColor = colors.textSecondary.copy(alpha = 0.5f)
                                    )
                                }
                                Text(
                                    text = diff.hardestTechniqueLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            Text(
                                text = stringResource(R.string.pts_value, diff.basePoints),
                                style = com.nejma.sudoku.ui.theme.TabularDigitStyle.copy(
                                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                    color = colors.cobalt
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun SurpriseMeDialog(
    onPickMode: (GameMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NejmaTheme.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        titleContentColor = colors.text,
        textContentColor = colors.text,
        title = {
            Text(
                text = stringResource(R.string.surprise_me_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.surprise_dialog_mode_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                GameMode.entries.forEach { mode ->
                    val label = stringResource(
                        if (mode == GameMode.KILLER) R.string.mode_killer else R.string.mode_regular
                    )
                    Surface(
                        onClick = { onPickMode(mode) },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.background,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("surprise_pick_mode_${mode.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.text
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("surprise_dialog_close")
            ) {
                Text(stringResource(R.string.action_close), color = colors.text)
            }
        }
    )
}   