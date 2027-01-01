package com.nejma.sudoku.ui.screens

import com.nejma.sudoku.ui.components.safeTopPadding
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import com.nejma.sudoku.ui.components.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.nejma.sudoku.R
import com.nejma.sudoku.data.DigitStyle
import com.nejma.sudoku.data.GameOutcome
import com.nejma.sudoku.data.InputMethod
import com.nejma.sudoku.data.NejmaSettings
import com.nejma.sudoku.data.WinSummary
import com.nejma.sudoku.engine.BoardAnalysis
import com.nejma.sudoku.engine.GameMode
import com.nejma.sudoku.engine.HintStep
import com.nejma.sudoku.engine.KillerCage
import com.nejma.sudoku.engine.KillerEngine
import com.nejma.sudoku.engine.Technique
import com.nejma.sudoku.engine.TechniqueDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.nejma.sudoku.ui.components.KhatamIcon
import com.nejma.sudoku.ui.components.SudokuBoard
import com.nejma.sudoku.ui.components.WinStarBurst
import com.nejma.sudoku.ui.components.MosaicWallBackground
import com.nejma.sudoku.ui.components.ZelligeBoardFrame
import com.nejma.sudoku.ui.components.buildKhatamStarPath
import com.nejma.sudoku.ui.theme.FigtreeFontFamily
import com.nejma.sudoku.ui.theme.NejmaTheme
import com.nejma.sudoku.ui.theme.TabularDigitStyle
import com.nejma.sudoku.viewmodel.ActiveGameState
import kotlin.math.sqrt

/**
 * Full-screen Regular / Killer game experience:
 * - Compact header: back, mode chip, difficulty chip, pause, overflow menu (restart/settings/share).
 * - Slim status line: "Mistakes X/3 · Hints Y · M:SS".
 * - Thin zellige frame around a completely plain 9×9 board.
 * - One row of five tools (Undo, Redo, Erase, Notes with long-press auto-fill menu, Hint).
 * - Two-row centered zellige octagon number pad (5 above 4, offset) filling full viewport height.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun GameScreen(
    game: ActiveGameState,
    settings: NejmaSettings,
    reducedMotion: Boolean,
    winSummary: WinSummary?,
    exportTextProvider: () -> String,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onRestart: () -> Unit,
    onTogglePause: () -> Unit,
    onShared: () -> Unit,
    onSelectCell: (Int) -> Unit,
    onEnterDigit: (Int) -> Unit,
    onErase: () -> Unit,
    onToggleNotes: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onHintClick: () -> Unit,
    onHintLevelChange: (Int) -> Unit,
    onHintApply: () -> Unit,
    onHintDismiss: () -> Unit,
    onCombosToggle: (Boolean) -> Unit,
    onAutoFillNotes: () -> Unit,
    onSolvePuzzle: () -> Unit,
    onPlayAnother: () -> Unit,
    note: String = "",
    onSaveNote: (String) -> Unit = {}
) {
    val colors = NejmaTheme.colors
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    var overflowExpanded by remember { mutableStateOf(false) }
    var notesMenuExpanded by remember { mutableStateOf(false) }
    val tipPrefs = remember(context) { context.getSharedPreferences("nejma_storage_v1", Context.MODE_PRIVATE) }
    var showFillCandidatesTip by remember { mutableStateOf(false) }
    var showSolveConfirm by remember { mutableStateOf(false) }
    var showAnalyzer by remember { mutableStateOf(false) }
    var levelChipHeightPx by remember { mutableIntStateOf(0) }
    val puzzleAnalysisKey = remember(game.puzzle.id, game.puzzle.givens.contentHashCode()) {
        game.puzzle.id to game.puzzle.givens.contentHashCode()
    }
    var analyzerResult by remember(puzzleAnalysisKey) { mutableStateOf<BoardAnalysis?>(null) }
    var selectedDigitFirst by remember(game.sessionId, settings.inputMethod) { mutableStateOf<Int?>(null) }
    var popupCell by remember(game.sessionId, settings.inputMethod) { mutableStateOf<Int?>(null) }
    var boardBoxSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val levelChipHeightDp = with(density) {
        if (levelChipHeightPx > 0) levelChipHeightPx.toDp() else 26.dp
    }

    LaunchedEffect(showAnalyzer, puzzleAnalysisKey) {
        if (showAnalyzer && analyzerResult == null) {
            analyzerResult = withContext(Dispatchers.Default) {
                TechniqueDetector.analyzePuzzle(game.puzzle)
            }
        }
    }

    val triggerFillCandidates: () -> Unit = {
        onAutoFillNotes()
        if (!tipPrefs.getBoolean("fill_candidates_tip_seen", false)) {
            tipPrefs.edit().putBoolean("fill_candidates_tip_seen", true).apply()
            showFillCandidatesTip = true
        }
    }

    // Frame ripple synced to completed row/col/box
    val frameRipple = remember { Animatable(1f) }
    LaunchedEffect(game.rippleEvent?.id) {
        if (game.rippleEvent != null && !reducedMotion) {
            frameRipple.snapTo(0f)
            frameRipple.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
        } else {
            frameRipple.snapTo(1f)
        }
    }

    val remainingCounts = remember(game.values.contentHashCode()) {
        IntArray(10) { d -> if (d == 0) 0 else 9 - game.values.count { it == d } }
    }
    val outOfMistakes = settings.limitMistakes && game.mistakes >= 3
    val controlsEnabled = !game.isPaused && !outOfMistakes
    // A finished board is never "paused": it shows the solved grid and only offers Replay
    val showPaused = game.isPaused && !game.isFinished
    val selectedCage = remember(game.selectedCell, game.puzzle.cages) {
        KillerEngine.cageAt(game.puzzle.cages, game.selectedCell)
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        MosaicWallBackground(enabled = settings.decorativeFrame)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeTopPadding()
                .navigationBarsPadding()
                .widthIn(max = 540.dp)
                .align(Alignment.Center)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header: Back arrow, mode chip, difficulty chip, Pause, Overflow menu (no star in title)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("game_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = colors.text
                        )
                    }

                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val modeLabel = stringResource(
                            if (game.puzzle.mode == GameMode.KILLER) R.string.mode_killer else R.string.mode_regular
                        )
                        val modeChipText = if (game.puzzle.dailyDateKey != null) {
                            stringResource(R.string.mode_daily_prefix, modeLabel)
                        } else {
                            modeLabel
                        }

                        // Regular / Killer chip
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (game.puzzle.mode == GameMode.KILLER) {
                                colors.accent.copy(alpha = if (colors.isDark) 0.24f else 0.16f)
                            } else {
                                colors.cobalt.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (game.puzzle.mode == GameMode.KILLER) colors.accent.copy(alpha = 0.6f) else colors.cobalt.copy(alpha = 0.5f)
                            )
                        ) {
                            Text(
                                text = modeChipText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.text,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        // Difficulty chip with compact 5-dot meter
                        Surface(
                            modifier = Modifier.onSizeChanged { levelChipHeightPx = it.height },
                            shape = RoundedCornerShape(999.dp),
                            color = colors.card,
                            border = BorderStroke(1.dp, colors.borderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = game.puzzle.levelLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                                com.nejma.sudoku.ui.components.DifficultyDotMeter(
                                    rankOrder = game.puzzle.levelRankOrder,
                                    dotSize = 4.5.dp,
                                    spacing = 2.dp,
                                    filledColor = colors.accent,
                                    emptyColor = colors.textSecondary.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val analyzerCd = stringResource(R.string.cd_open_analyzer)
                    IconButton(
                        onClick = { showAnalyzer = true },
                        modifier = Modifier
                            .testTag("analyzer_button")
                            .semantics { contentDescription = analyzerCd }
                    ) {
                        KhatamIcon(
                            modifier = Modifier.size(levelChipHeightDp),
                            color = colors.accent,
                            secondaryColor = null,
                            filled = true
                        )
                    }

                    IconButton(
                        onClick = onTogglePause,
                        enabled = !game.isFinished,
                        modifier = Modifier.testTag("pause_button")
                    ) {
                        Icon(
                            imageVector = if (showPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                            contentDescription = stringResource(if (showPaused) R.string.cd_resume else R.string.cd_pause),
                            tint = colors.text
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { overflowExpanded = true },
                            modifier = Modifier.testTag("overflow_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = stringResource(R.string.cd_more_options),
                                tint = colors.text
                            )
                        }
                        val shareSubject = stringResource(R.string.game_share_subject)
                        val shareChooser = stringResource(R.string.game_share_chooser)
                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false },
                            containerColor = colors.card
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_restart), color = colors.text) },
                                leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null, tint = colors.text) },
                                onClick = {
                                    overflowExpanded = false
                                    onRestart()
                                },
                                modifier = Modifier.testTag("menu_restart")
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_settings), color = colors.text) },
                                leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null, tint = colors.text) },
                                onClick = {
                                    overflowExpanded = false
                                    onOpenSettings()
                                },
                                modifier = Modifier.testTag("menu_settings")
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_share), color = colors.text) },
                                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null, tint = colors.text) },
                                onClick = {
                                    overflowExpanded = false
                                    val payload = exportTextProvider()
                                    if (payload.isNotBlank()) {
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                                            putExtra(Intent.EXTRA_TEXT, payload)
                                        }
                                        context.startActivity(Intent.createChooser(send, shareChooser))
                                        onShared()
                                    }
                                },
                                modifier = Modifier.testTag("menu_share")
                            )
                        }
                    }
                }
            }

            // Slim status line directly under header
            val statusParts = mutableListOf<String>()
            statusParts.add(
                if (settings.limitMistakes) {
                    stringResource(R.string.status_mistakes_part, game.mistakes.coerceAtMost(3))
                } else {
                    stringResource(R.string.status_mistakes_unlimited_part, game.mistakes)
                }
            )
            if (settings.allowHints) {
                statusParts.add(stringResource(R.string.status_hints_part, game.hintsUsed))
            }
            if (!settings.hideTimer) {
                statusParts.add(formatClock(game.elapsedSeconds))
            }
            val statusText = statusParts.joinToString(" · ")
            // Fixed 44dp block between header and board: row 1 (20dp) status, 4dp gap, row 2 (20dp) note
            val showNote = game.gentleMismatchCell != null || game.lastCompletedUnitLabel != null
            val isGentle = game.gentleMismatchCell != null
            val noteText = if (isGentle) {
                stringResource(R.string.game_gentle_note)
            } else {
                game.lastCompletedUnitLabel.orEmpty()
            }
            // Killer: the selected cage is summarised on the same free line, at no extra height
            val cage = if (game.puzzle.mode == GameMode.KILLER && !showPaused) selectedCage else null
            val cageText = cage?.let {
                val placed = it.cells.map { c -> game.values[c] }.filter { v -> v in 1..9 }.toSet()
                stringResource(R.string.killer_cage_banner, it.sum, it.cells.size, KillerEngine.getCombos(it.sum, it.cells.size, placed).size)
            }
            // The note button sits under the overflow menu without taking any height from the board or pad
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (statusText.isNotEmpty()) {
                            Text(
                                text = statusText,
                                style = TabularDigitStyle.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isGentle) colors.error else colors.textSecondary
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("game_status_line")
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!(showNote && noteText.isNotEmpty()) && cageText != null) {
                            Text(
                                text = cageText,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.cobalt,
                                maxLines = 1,
                                modifier = Modifier
                                    .clickable { onCombosToggle(true) }
                                    .testTag("killer_combos_banner")
                            )
                        }
                        if (showNote && noteText.isNotEmpty()) {
                            Text(
                                text = noteText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isGentle) colors.error else colors.cobalt,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                if (cage != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .size(width = 48.dp, height = 44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = { onCombosToggle(true) },
                            modifier = Modifier.testTag("killer_combos_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Calculate,
                                contentDescription = stringResource(R.string.cd_open_cage_combos),
                                tint = colors.cobalt
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(width = 48.dp, height = 44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PuzzleNoteButton(puzzleId = game.puzzle.id, note = note, onSave = onSaveNote)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Thin zellige border frame strictly OUTSIDE the plain 9×9 board
            KeepLeftToRight {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { boardBoxSize = it }
                ) {
                    ZelligeBoardFrame(
                        decorativeFrame = settings.decorativeFrame,
                        rippleProgress = frameRipple.value,
                        frameThickness = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SudokuBoard(
                            values = if (showPaused) IntArray(81) else game.values,
                            givens = if (showPaused) IntArray(81) else game.puzzle.givens,
                            notes = if (showPaused) Array(81) { 0 } else game.notes,
                            cages = if (showPaused) emptyList() else game.puzzle.cages,
                            selectedCell = game.selectedCell,
                            conflicts = if (showPaused) emptySet() else game.conflicts,
                            invalidCageCells = if (showPaused) emptySet() else game.invalidCageCells,
                            gentleMismatchCell = if (showPaused) null else game.gentleMismatchCell,
                            activeHint = if (showPaused) null else game.activeHint,
                            hintLevel = if (showPaused) 0 else game.hintLevel,
                            rippleEvent = game.rippleEvent,
                            reducedMotion = reducedMotion,
                            highlightFilledMatches = settings.highlightFilledMatches,
                            digitStyle = settings.digitStyle,
                            onCellTap = { cellIdx ->
                                if (game.isPaused || game.isFinished || outOfMistakes) return@SudokuBoard
                                onSelectCell(cellIdx)
                                when (settings.inputMethod) {
                                    InputMethod.CELL_FIRST -> Unit
                                    InputMethod.DIGIT_FIRST -> {
                                        val d = selectedDigitFirst
                                        if (d != null) onEnterDigit(d)
                                    }
                                    InputMethod.POPUP -> {
                                        popupCell = if (game.puzzle.givens[cellIdx] == 0) cellIdx else null
                                    }
                                }
                            }
                        )
                    }

                    // Small 3×3 digit popup next to tapped cell (Popup input method)
                    val activePopupCell = popupCell
                    if (
                        settings.inputMethod == InputMethod.POPUP &&
                        activePopupCell != null &&
                        !showPaused &&
                        !game.isFinished &&
                        !outOfMistakes &&
                        boardBoxSize.width > 0 &&
                        boardBoxSize.height > 0
                    ) {
                        val framePx = with(density) { 2.dp.toPx() }
                        val gridWidthPx = (boardBoxSize.width - framePx * 2f).coerceAtLeast(1f)
                        val cellPx = gridWidthPx / 9f
                        val row = activePopupCell / 9
                        val col = activePopupCell % 9
                        val popupPx = with(density) { 168.dp.roundToPx() }
                        val gapPx = with(density) { 6.dp.roundToPx() }
                        val cellLeft = framePx + col * cellPx
                        val cellRight = cellLeft + cellPx
                        val cellTop = framePx + row * cellPx
                        val cellBottom = cellTop + cellPx
                        val x = if (cellRight + gapPx + popupPx <= boardBoxSize.width) {
                            (cellRight + gapPx).toInt()
                        } else {
                            (cellLeft - gapPx - popupPx).toInt().coerceIn(0, (boardBoxSize.width - popupPx).coerceAtLeast(0))
                        }
                        val y = if (cellTop + popupPx <= boardBoxSize.height) {
                            cellTop.toInt().coerceIn(0, (boardBoxSize.height - popupPx).coerceAtLeast(0))
                        } else {
                            (cellBottom - popupPx).toInt().coerceIn(0, (boardBoxSize.height - popupPx).coerceAtLeast(0))
                        }
                        Popup(
                            offset = IntOffset(x, y),
                            onDismissRequest = { popupCell = null },
                            properties = PopupProperties(focusable = true)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.card,
                                shadowElevation = 6.dp,
                                border = BorderStroke(
                                    1.dp,
                                    if (game.notesMode) colors.cobalt else colors.borderSubtle
                                ),
                                modifier = Modifier
                                    .width(168.dp)
                                    .testTag("cell_digit_popup")
                            ) {
                                Column(
                                    modifier = Modifier.padding(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (r in 0..2) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            for (c in 0..2) {
                                                val d = r * 3 + c + 1
                                                val bit = 1 shl (d - 1)
                                                val hasNote = game.notesMode && (game.notes[activePopupCell] and bit) != 0
                                                Surface(
                                                    onClick = {
                                                        onEnterDigit(d)
                                                        if (!game.notesMode) popupCell = null
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = when {
                                                        hasNote -> colors.cobalt.copy(alpha = 0.22f)
                                                        game.notesMode -> colors.cobalt.copy(alpha = 0.08f)
                                                        else -> colors.background
                                                    },
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (hasNote) colors.cobalt else colors.borderSubtle
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("popup_digit_$d")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = settings.digitStyle.formatDigit(d),
                                                            style = TabularDigitStyle.copy(
                                                                fontFamily = settings.digitStyle.fontFamily(),
                                                                fontSize = 18.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (hasNote) colors.cobalt else colors.text
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Calm Pause curtain overlay
                    if (showPaused) {
                        Surface(
                            color = colors.card.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .matchParentSize()
                                .padding(2.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(stringResource(R.string.paused_title), style = MaterialTheme.typography.headlineMedium, color = colors.text)
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onTogglePause,
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                                    modifier = Modifier.testTag("resume_game_button")
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.cd_resume))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Two-column area under the board:
            // LEFT: 3x3 digit grid (1-2-3, 4-5-6, 7-8-9)
            // RIGHT: borderless left-aligned tool column (Undo, Redo, Erase, Notes, Hint)
            // Both columns share the exact same total height with keys spaced evenly inside it.
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val gridGap = 8.dp
                val colGap = 12.dp
                val toolColWidth = if (maxWidth > 400.dp) 128.dp else 112.dp
                val actionCount = if (settings.allowHints) 5 else 4
                val minActionKey = 48.dp
                val minActionHeight = minActionKey * actionCount
                val keyByWidth = ((maxWidth - gridGap * 2 - colGap - toolColWidth) / 3f).coerceAtLeast(48.dp)
                val keyByHeight = ((maxHeight - gridGap * 2) / 3f).coerceAtLeast(48.dp)
                val keySize = minOf(keyByWidth, keyByHeight)
                val areaHeight = maxOf(keySize * 3 + gridGap * 2, minActionHeight)
                    .coerceAtMost(maxOf(maxHeight, minActionHeight))
                val gridWidth = keySize * 3 + gridGap * 2

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(areaHeight),
                    horizontalArrangement = Arrangement.spacedBy(colGap, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // LEFT: 3x3 digit grid (1-2-3 / 4-5-6 / 7-8-9)
                    Column(
                        modifier = Modifier
                            .width(gridWidth)
                            .height(areaHeight),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val selectedCell = game.selectedCell
                        val selectedIsEmpty = selectedCell in 0..80 && game.values[selectedCell] == 0
                        val selectedCandidatesMask = if (selectedIsEmpty) game.notes[selectedCell] else 0
                        val hasCellCandidates = game.notesMode && selectedCandidatesMask != 0
                        KeepLeftToRight {
                            for (row in 0..2) {
                                Row(
                                    modifier = Modifier.width(gridWidth),
                                    horizontalArrangement = Arrangement.spacedBy(gridGap),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    for (col in 0..2) {
                                        val d = row * 3 + col + 1
                                        val isCandidate = hasCellCandidates && (selectedCandidatesMask and (1 shl (d - 1))) != 0
                                        StarDigitTile(
                                            digit = d,
                                            digitStyle = settings.digitStyle,
                                            remaining = remainingCounts[d].coerceAtLeast(0),
                                            notesMode = game.notesMode,
                                            isCandidate = isCandidate,
                                            dimAsNonCandidate = hasCellCandidates && !isCandidate,
                                            selected = settings.inputMethod == InputMethod.DIGIT_FIRST && selectedDigitFirst == d,
                                            enabled = controlsEnabled,
                                            onClick = {
                                                if (settings.inputMethod == InputMethod.DIGIT_FIRST) {
                                                    selectedDigitFirst = if (selectedDigitFirst == d) null else d
                                                } else {
                                                    onEnterDigit(d)
                                                }
                                            },
                                            modifier = Modifier.size(keySize)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // RIGHT: borderless vertical column of tools (equal total height)
                    Column(
                        modifier = Modifier
                            .width(toolColWidth)
                            .height(areaHeight),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.Start
                    ) {
                        GameActionChip(
                            icon = Icons.AutoMirrored.Filled.Undo,
                            label = stringResource(R.string.undo_label),
                            enabled = game.canUndo && controlsEnabled,
                            active = false,
                            tag = "undo_button",
                            onClick = onUndo,
                            compactInColumn = true,
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )
                        GameActionChip(
                            icon = Icons.AutoMirrored.Filled.Redo,
                            label = stringResource(R.string.redo_label),
                            enabled = game.canRedo && controlsEnabled,
                            active = false,
                            tag = "redo_button",
                            onClick = onRedo,
                            compactInColumn = true,
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )
                        GameActionChip(
                            icon = Icons.AutoMirrored.Outlined.Backspace,
                            label = stringResource(R.string.erase_label),
                            enabled = controlsEnabled,
                            active = false,
                            tag = "erase_button",
                            onClick = onErase,
                            compactInColumn = true,
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )
                        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.CenterStart) {
                            GameActionChip(
                                icon = Icons.Outlined.Edit,
                                label = stringResource(if (game.notesMode) R.string.notes_on_label else R.string.notes_label),
                                enabled = controlsEnabled,
                                active = game.notesMode,
                                tag = "notes_toggle_button",
                                onClick = onToggleNotes,
                                onLongClick = { notesMenuExpanded = true },
                                compactInColumn = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(
                                expanded = notesMenuExpanded,
                                onDismissRequest = { notesMenuExpanded = false },
                                containerColor = colors.card
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.fill_pencil_candidates), color = colors.text) },
                                    leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = colors.cobalt) },
                                    onClick = {
                                        notesMenuExpanded = false
                                        triggerFillCandidates()
                                    },
                                    modifier = Modifier.testTag("auto_notes_button")
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(if (game.notesMode) R.string.notes_turn_off else R.string.notes_turn_on),
                                            color = colors.text
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, tint = colors.text) },
                                    onClick = {
                                        notesMenuExpanded = false
                                        onToggleNotes()
                                    }
                                )
                            }
                        }
                        if (settings.allowHints) {
                            GameActionChip(
                                icon = Icons.Outlined.Lightbulb,
                                label = stringResource(R.string.hint_label),
                                enabled = controlsEnabled,
                                active = game.hintLevel > 0,
                                tag = "hint_button",
                                onClick = onHintClick,
                                compactInColumn = true,
                                modifier = Modifier.fillMaxWidth().weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Equal-width "Fill candidates" and "Solve" controls below the pad
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (game.isFinished && winSummary == null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.accent.copy(alpha = 0.16f).compositeOver(colors.card),
                        border = BorderStroke(1.dp, colors.accent),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.daily_finished_label, game.puzzle.levelLabel),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Button(
                        onClick = onRestart,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("finished_replay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_replay))
                    }
                } else {
                val bottomOutlineAlpha = if (colors.isHighContrast) 1f else 0.5f
                Surface(
                    onClick = triggerFillCandidates,
                    enabled = controlsEnabled && !game.isFinished,
                    shape = RoundedCornerShape(999.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.cobalt.copy(alpha = bottomOutlineAlpha)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("fill_candidates_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = colors.cobalt,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.fill_pencil_candidates),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!controlsEnabled || game.isFinished) colors.textSecondary else colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = { showSolveConfirm = true },
                    enabled = controlsEnabled && !game.isFinished,
                    shape = RoundedCornerShape(999.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.cobalt.copy(alpha = bottomOutlineAlpha)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("solve_puzzle_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = colors.cobalt,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.solve_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!controlsEnabled || game.isFinished) colors.textSecondary else colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                }
            }
        }

        // One-time Fill pencil candidates explanation pop-up
        if (showFillCandidatesTip) {
            AlertDialog(
                onDismissRequest = { showFillCandidatesTip = false },
                shape = RoundedCornerShape(24.dp),
                containerColor = colors.card,
                text = {
                    Text(
                        text = stringResource(R.string.fill_candidates_popup_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { showFillCandidatesTip = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier.testTag("fill_candidates_got_it_button")
                    ) {
                        Text(stringResource(R.string.fill_candidates_popup_button))
                    }
                }
            )
        }

        // Puzzle Analyzer popup (real step-by-step solve from original givens, off main thread)
        if (showAnalyzer) {
            AnalyzerDialog(
                mode = game.puzzle.mode,
                levelName = game.puzzle.levelLabel,
                rankOrder = game.puzzle.levelRankOrder,
                elapsedSeconds = game.elapsedSeconds,
                mistakes = game.mistakes,
                hintsUsed = game.hintsUsed,
                analysis = analyzerResult,
                reducedMotion = reducedMotion,
                onDismiss = { showAnalyzer = false }
            )
        }

        // 3-Level Hint Bottom Sheet
        if (settings.allowHints && game.activeHint != null && game.hintLevel > 0 && !showPaused && !outOfMistakes) {
            HintBottomSheet(
                hint = game.activeHint,
                level = game.hintLevel,
                digitStyle = settings.digitStyle,
                onSelectLevel = onHintLevelChange,
                onApply = onHintApply,
                onDismiss = onHintDismiss
            )
        }

        // Killer Combos Helper Bottom Sheet
        if (game.showCombosSheet && selectedCage != null && !showPaused) {
            KillerCombosSheet(
                cage = selectedCage,
                values = game.values,
                digitStyle = settings.digitStyle,
                onDismiss = { onCombosToggle(false) }
            )
        }

        // Solve Confirmation Bottom Sheet
        if (showSolveConfirm && !game.isFinished) {
            val confirmSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showSolveConfirm = false },
                sheetState = confirmSheetState,
                containerColor = colors.card,
                contentColor = colors.text
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.solve_confirm_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.text
                    )
                    Text(
                        text = stringResource(R.string.solve_confirm_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showSolveConfirm = false },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("solve_cancel_button")
                        ) {
                            Text(stringResource(R.string.action_cancel))
                        }
                        Button(
                            onClick = {
                                showSolveConfirm = false
                                onSolvePuzzle()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("solve_confirm_button")
                        ) {
                            Text(stringResource(R.string.solve_label))
                        }
                    }
                }
            }
        }

        // Calm sheet shown after revealing the puzzle solution
        if (winSummary?.outcome == GameOutcome.REVEALED) {
            val revealedSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = onBack,
                sheetState = revealedSheetState,
                containerColor = colors.card,
                contentColor = colors.text
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.puzzle_revealed_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.text
                    )
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("revealed_back_button")
                    ) {
                        Text(stringResource(R.string.cd_back_courtyard))
                    }
                }
            }
        }

        // Sheet shown immediately when Limit mistakes is ON and mistakes >= 3
        if (outOfMistakes && !game.isFinished) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BottomSheetDefaults.ScrimColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                )
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = colors.card,
                    contentColor = colors.text,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 540.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("out_of_mistakes_sheet")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.out_of_mistakes_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.text
                        )
                        Button(
                            onClick = onRestart,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("out_of_mistakes_restart_button")
                        ) {
                            Text(stringResource(R.string.restart_puzzle_button))
                        }
                        OutlinedButton(
                            onClick = onBack,
                            border = BorderStroke(1.dp, colors.borderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = colors.text
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("out_of_mistakes_back_button")
                        ) {
                            Text(stringResource(R.string.cd_back_courtyard))
                        }
                    }
                }
            }
        }

        // Win Star Burst Overlay (solved games only)
        AnimatedVisibility(
            visible = winSummary != null && winSummary.outcome == GameOutcome.SOLVED,
            enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.94f, animationSpec = tween(320)),
            exit = fadeOut(tween(200))
        ) {
            if (winSummary != null && winSummary.outcome == GameOutcome.SOLVED) {
                WinOverlay(
                    summary = winSummary,
                    reducedMotion = reducedMotion,
                    onDone = onBack,
                    onPlayAnother = onPlayAnother
                )
            }
        }
    }
}

@Composable
private fun StarDigitTile(
    digit: Int,
    digitStyle: DigitStyle,
    remaining: Int,
    notesMode: Boolean,
    isCandidate: Boolean = false,
    dimAsNonCandidate: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    val done = remaining == 0
    val isCandidateHighlighted = !done && isCandidate
    val isNonCandidateDimmed = !done && dimAsNonCandidate
    val contentAlpha = if (isNonCandidateDimmed) 0.38f else 1f
    val tileFill = when {
        done -> colors.tileEmpty.copy(alpha = 0.45f)
        isCandidateHighlighted -> colors.accent
        isNonCandidateDimmed -> colors.tileEmpty
        selected -> if (notesMode) colors.cobalt.copy(alpha = 0.28f) else colors.accent.copy(alpha = 0.24f)
        notesMode -> colors.cobalt.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
        else -> colors.card
    }
    val baseBorderColor = when {
        done -> colors.borderSubtle
        isCandidateHighlighted -> if (colors.isHighContrast) colors.text else colors.accent
        isNonCandidateDimmed -> colors.borderSubtle
        selected -> if (notesMode) colors.cobalt else colors.accent
        notesMode -> colors.cobalt
        colors.isHighContrast -> colors.text
        else -> colors.borderSubtle
    }
    val borderColor = when {
        colors.isHighContrast -> baseBorderColor.copy(alpha = 1f)
        isCandidateHighlighted -> colors.accent
        else -> colors.gridLine.copy(alpha = 0.7f)
    }
    val digitColor = when {
        done -> colors.textSecondary.copy(alpha = 0.45f)
        isCandidateHighlighted -> colors.onAccent
        else -> colors.text
    }
    val counterColor = when {
        done -> colors.success.copy(alpha = 0.7f)
        isCandidateHighlighted -> colors.onAccent.copy(alpha = if (colors.isHighContrast) 0.95f else 0.85f)
        else -> colors.textSecondary.copy(alpha = 0.7f)
    }
    val sizeRefStrokeDp = if (selected || colors.isHighContrast) 2.dp else 1.dp
    val strokeDp = 1.dp
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "numpad_press_scale"
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = 56.dp, minHeight = 56.dp)
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            )
            .testTag("numpad_$digit"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = contentAlpha }
        ) {
            val s = minOf(size.width, size.height)
            val strokePx = strokeDp.toPx()
            val sizeRefPx = sizeRefStrokeDp.toPx()
            val sqSide = (s - sizeRefPx * 2f) * 0.695f
            val outerR = sqSide * 0.5f * sqrt(2f)
            val c = Offset(size.width / 2f, size.height / 2f)
            val starPath = buildKhatamStarPath(c, outerR)

            // Single closed 16-point star: fill pass first, then rounded-join stroke
            drawPath(
                path = starPath,
                color = tileFill,
                style = Fill
            )
            drawPath(
                path = starPath,
                color = borderColor,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        Text(
            text = digitStyle.formatDigit(digit),
            style = TabularDigitStyle.copy(
                fontFamily = digitStyle.fontFamily(),
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = digitColor
            ),
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer { alpha = contentAlpha }
        )
        Text(
            text = if (done) "✓" else remaining.toString(),
            style = TabularDigitStyle.copy(
                fontSize = 11.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Medium,
                color = counterColor
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .graphicsLayer { alpha = contentAlpha }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GameActionChip(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    active: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compactInColumn: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    val colors = NejmaTheme.colors
    if (compactInColumn) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
            targetValue = if (isPressed) 0.96f else 1f,
            animationSpec = tween(durationMillis = 100),
            label = "tool_press_scale"
        )
        val tintColor = if (active) colors.accent else colors.text
        Row(
            modifier = modifier
                .heightIn(min = 48.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                    alpha = if (enabled) 1f else 0.38f
                }
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 4.dp)
                .testTag(tag),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tintColor,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = tintColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        return
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .testTag(tag)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = when {
                active -> colors.accent
                enabled -> colors.card
                else -> colors.card.copy(alpha = 0.45f)
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (active) colors.accent else colors.borderSubtle
            ),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = when {
                        active -> colors.onAccent
                        enabled -> colors.text
                        else -> colors.textSecondary.copy(alpha = 0.4f)
                    },
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) colors.text else colors.textSecondary.copy(alpha = 0.45f),
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HintBottomSheet(
    hint: HintStep,
    level: Int,
    digitStyle: DigitStyle = DigitStyle.LATIN,
    onSelectLevel: (Int) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NejmaTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card,
        contentColor = colors.text
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KhatamIcon(modifier = Modifier.size(20.dp), color = colors.accent, secondaryColor = colors.cobalt)
                Text(
                    text = if (level == 1) stringResource(R.string.hint_gentle_nudge) else hint.technique.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.text
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    1 to stringResource(R.string.hint_tab_area),
                    2 to stringResource(R.string.hint_tab_technique),
                    3 to stringResource(R.string.hint_tab_full_step)
                ).forEach { (lvl, lbl) ->
                    FilterChip(
                        selected = level == lvl,
                        onClick = { onSelectLevel(lvl) },
                        label = { Text(lbl, fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Medium) },
                        modifier = Modifier.testTag("hint_level_$lvl")
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.background,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = when (level) {
                        1 -> hint.level1Nudge
                        2 -> hint.level2Guidance
                        else -> hint.level3Explanation
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.text,
                    modifier = Modifier.padding(16.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.action_close))
                }
                if (level < 3) {
                    Button(
                        onClick = { onSelectLevel(level + 1) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.hint_next_clue))
                    }
                } else {
                    Button(
                        onClick = onApply,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("apply_hint_button")
                    ) {
                        Text(stringResource(R.string.hint_apply))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun KillerCombosSheet(
    cage: KillerCage,
    values: IntArray,
    digitStyle: DigitStyle = DigitStyle.LATIN,
    onDismiss: () -> Unit
) {
    val colors = NejmaTheme.colors
    val placed = cage.cells.map { values[it] }.filter { it in 1..9 }.toSet()
    val combos = KillerEngine.getCombos(cage.sum, cage.cells.size, placed)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card,
        contentColor = colors.text
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.killer_combos_title, cage.sum, cage.cells.size),
                style = MaterialTheme.typography.titleLarge,
                color = colors.text
            )
            if (placed.isNotEmpty()) {
                Text(
                    text = stringResource(
                        R.string.killer_combos_placed,
                        placed.sorted().joinToString(", ") { digitStyle.formatDigit(it) }
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = digitStyle.fontFamily()),
                    color = colors.cobalt
                )
            }
            if (combos.isEmpty()) {
                Text(
                    text = stringResource(R.string.killer_combos_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.error
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    combos.forEach { combo ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.background,
                            border = BorderStroke(1.dp, colors.borderSubtle)
                        ) {
                            Text(
                                text = combo.joinToString(" + ") { digitStyle.formatDigit(it) },
                                style = TabularDigitStyle.copy(
                                    fontFamily = digitStyle.fontFamily(),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.text
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.back_to_board))
            }
        }
    }
}

@Composable
private fun WinOverlay(
    summary: WinSummary,
    reducedMotion: Boolean,
    onDone: () -> Unit,
    onPlayAnother: () -> Unit
) {
    val colors = NejmaTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background.copy(alpha = 0.96f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 380.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WinStarBurst(reducedMotion = reducedMotion, modifier = Modifier.size(168.dp))
            Text(
                text = stringResource(if (summary.isDaily) R.string.win_tile_placed else R.string.win_pattern_complete),
                style = MaterialTheme.typography.displaySmall,
                color = colors.text,
                textAlign = TextAlign.Center
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modeName = stringResource(
                        if (summary.puzzle.mode == GameMode.KILLER) R.string.mode_killer else R.string.mode_regular
                    )
                    Text(
                        text = stringResource(R.string.win_mode_label, summary.puzzle.levelLabel, modeName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    com.nejma.sudoku.ui.components.DifficultyDotMeter(
                        rankOrder = summary.puzzle.levelRankOrder,
                        dotSize = 6.dp,
                        spacing = 3.dp,
                        filledColor = colors.accent,
                        emptyColor = colors.textSecondary.copy(alpha = 0.45f)
                    )
                }
                Text(
                    text = stringResource(
                        R.string.win_subtitle_format,
                        if (summary.puzzle.isUnrated) summary.puzzle.levelLabel else summary.puzzle.difficulty.hardestTechniqueLabel,
                        formatClock(summary.elapsedSeconds)
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatCell(stringResource(R.string.pts_plus, summary.pointsEarned), stringResource(R.string.stat_points))
                    StatCell("${summary.mistakes}", stringResource(R.string.stat_slips))
                    StatCell("${summary.hintsUsed}", stringResource(R.string.stat_hints))
                }
            }

            if (summary.newAchievements.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cobalt.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.win_new_badge),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.cobalt
                        )
                        Text(
                            text = summary.newAchievements.joinToString(", ") { it.title },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.text,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDone,
                    modifier = Modifier.weight(1f).testTag("win_home_button")
                ) {
                    Text(stringResource(R.string.tab_courtyard))
                }
                Button(
                    onClick = onPlayAnother,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.weight(1f).testTag("win_next_button")
                ) {
                    Text(stringResource(R.string.win_new_puzzle))
                }
            }
        }
    }
}

@Composable
private fun StatCell(value: String, label: String) {
    val colors = NejmaTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = TabularDigitStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.text)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
    }
}

fun formatClock(seconds: Long): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}

private fun Technique.academyName(): String = when (this) {
    Technique.KILLER_SUM -> "Cage Sum"
    Technique.NAKED_SINGLE -> "Naked Single"
    Technique.HIDDEN_SINGLE -> "Hidden Single"
    Technique.POINTING -> "Pointing Pair / Triple"
    Technique.CLAIMING -> "Box/Line Reduction"
    Technique.NAKED_PAIR -> "Naked Pair"
    Technique.HIDDEN_PAIR -> "Hidden Pair"
    Technique.NAKED_TRIPLE -> "Naked Triple"
    Technique.HIDDEN_TRIPLE -> "Hidden Triple"
    Technique.NAKED_QUAD -> "Naked Quad"
    Technique.HIDDEN_QUAD -> "Hidden Quad"
    Technique.X_WING -> "X-Wing"
    Technique.SKYSCRAPER -> "Skyscraper"
    Technique.TWO_STRING_KITE -> "2-String Kite"
    Technique.XY_WING -> "XY-Wing"
    Technique.SWORDFISH -> "Swordfish"
    Technique.FORCING_CHAIN -> "Forcing Chain"
}

@Composable
private fun AnalyzerDialog(
    mode: GameMode,
    levelName: String,
    rankOrder: Int,
    elapsedSeconds: Long,
    mistakes: Int,
    hintsUsed: Int,
    analysis: BoardAnalysis?,
    reducedMotion: Boolean,
    onDismiss: () -> Unit
) {
    val colors = NejmaTheme.colors
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    val enterDuration = if (reducedMotion) 0 else 250
    val modeLabel = stringResource(if (mode == GameMode.KILLER) R.string.mode_killer else R.string.mode_regular)

    Dialog(onDismissRequest = onDismiss) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(animationSpec = tween(durationMillis = enterDuration)) +
                scaleIn(
                    initialScale = 0.92f,
                    animationSpec = tween(durationMillis = enterDuration)
                )
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .testTag("analyzer_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Mode and level header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KhatamIcon(
                            modifier = Modifier.size(24.dp),
                            color = colors.accent,
                            secondaryColor = null,
                            filled = true
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.analyzer_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.text
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.analyzer_subtitle_format, modeLabel, levelName),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                                com.nejma.sudoku.ui.components.DifficultyDotMeter(
                                    rankOrder = rankOrder,
                                    dotSize = 4.5.dp,
                                    spacing = 2.dp,
                                    filledColor = colors.accent,
                                    emptyColor = colors.textSecondary.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }

                    // Cards for time, mistakes, hints
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnalyzerStatCard(
                            label = stringResource(R.string.analyzer_stat_time),
                            value = formatClock(elapsedSeconds),
                            modifier = Modifier.weight(1f)
                        )
                        AnalyzerStatCard(
                            label = stringResource(R.string.analyzer_stat_mistakes),
                            value = mistakes.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        AnalyzerStatCard(
                            label = stringResource(R.string.stat_hints),
                            value = hintsUsed.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = colors.borderSubtle)

                    if (analysis == null) {
                        Text(
                            text = stringResource(R.string.analyzer_analyzing),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        val entries = analysis.techniqueCounts.entries
                            .filter { it.value > 0 }
                            .sortedWith(
                                compareByDescending<Map.Entry<Technique, Int>> {
                                    if (mode == GameMode.REGULAR) {
                                        TechniqueDetector.REGULAR_TECHNIQUE_TIER[it.key] ?: it.key.tier
                                    } else {
                                        it.key.tier
                                    }
                                }.thenByDescending { it.key.ordinal }
                            )

                        if (entries.isEmpty()) {
                            Text(
                                text = stringResource(R.string.analyzer_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        } else {
                            val maxCount = entries.maxOf { it.value }.coerceAtLeast(1)
                            val hardestTier = if (mode == GameMode.REGULAR) {
                                TechniqueDetector.REGULAR_TECHNIQUE_TIER[entries.first().key] ?: entries.first().key.tier
                            } else {
                                entries.first().key.tier
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                entries.forEach { (technique, count) ->
                                    val tier = if (mode == GameMode.REGULAR) {
                                        TechniqueDetector.REGULAR_TECHNIQUE_TIER[technique] ?: technique.tier
                                    } else {
                                        technique.tier
                                    }
                                    val fraction = (count.toFloat() / maxCount.toFloat()).coerceIn(0.06f, 1f)
                                    val barColor = if (tier == hardestTier) colors.accent else colors.cobalt

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = technique.academyName(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 12.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.analyzer_count_format, count),
                                                style = TabularDigitStyle.copy(
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.text
                                                )
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(colors.borderSubtle.copy(alpha = 0.55f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(fraction)
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(barColor)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.borderSubtle)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.analyzer_total_steps),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = entries.sumOf { it.value }.toString(),
                                    style = TabularDigitStyle.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.accent
                                    )
                                )
                            }
                        }

                        if (!analysis.solvedLogically) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.accent.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(
                                        if (mode == GameMode.KILLER) {
                                            R.string.analyzer_incomplete_killer
                                        } else {
                                            R.string.analyzer_incomplete_regular
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.text,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("analyzer_close_button")
                        ) {
                            Text(stringResource(R.string.action_close))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyzerStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = TabularDigitStyle.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text
                ),
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
