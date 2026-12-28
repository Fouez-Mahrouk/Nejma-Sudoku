package com.nejma.sudoku.ui.screens

import com.nejma.sudoku.data.GameResult
import androidx.compose.ui.text.style.TextOverflow
import com.nejma.sudoku.ui.components.safeTopPadding
import com.nejma.sudoku.data.PuzzleLibrary
import com.nejma.sudoku.data.ResolvedLibraryItem
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import com.nejma.sudoku.ui.components.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nejma.sudoku.R
import com.nejma.sudoku.data.GameHistoryEntry
import com.nejma.sudoku.data.GameStatus
import com.nejma.sudoku.data.LibraryPuzzle
import com.nejma.sudoku.data.UndoDeleteLibraryEvent
import com.nejma.sudoku.engine.Difficulty
import com.nejma.sudoku.engine.GameMode
import com.nejma.sudoku.engine.SudokuPuzzle
import com.nejma.sudoku.ui.components.DifficultyDotMeter
import com.nejma.sudoku.ui.components.KhatamIcon
import com.nejma.sudoku.ui.theme.NejmaTheme
import com.nejma.sudoku.ui.theme.TabularDigitStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full-screen "My Puzzles" library of imported puzzles.
 * Features inline rename, mode chip, level with 5-dot meter, import date, best time,
 * Play, Export, and swipe-to-delete with an Undo snackbar.
 */
private enum class MyPuzzlesSort {
    DATE_NEWEST,
    DATE_OLDEST
}


private data class LevelGroup(
    val key: String,
    val label: String,
    val rankOrder: Int,
    val items: List<ResolvedLibraryItem>,
    val totalCount: Int,
    val solvedCount: Int
)

private val LEVEL_GROUP_ORDER = listOf(
    Difficulty.EASY,
    Difficulty.MEDIUM,
    Difficulty.HARD,
    Difficulty.EXPERT,
    Difficulty.LEGENDARY
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPuzzlesScreen(
    notedPuzzleIds: Set<String>,
    gameResults: List<GameResult>,
    items: List<LibraryPuzzle>,
    gameHistory: List<GameHistoryEntry> = emptyList(),
    undoEvent: UndoDeleteLibraryEvent?,
    showMosaicBackground: Boolean = true,
    isGradingImports: Boolean = false,
    importProgressDone: Int = 0,
    importProgressTotal: Int = 0,
    exportTextProvider: (SudokuPuzzle) -> String,
    onBack: () -> Unit,
    onPlay: (LibraryPuzzle) -> Unit,
    onRename: (String, String) -> Unit,
    onReset: (LibraryPuzzle) -> Unit = {},
    onDelete: (String) -> Unit,
    onUndoDelete: () -> Unit,
    onClearUndo: () -> Unit,
    onExported: () -> Unit,
    onOpenImport: () -> Unit
) {
    val colors = NejmaTheme.colors
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    var sortMode by rememberSaveable { mutableStateOf(MyPuzzlesSort.DATE_NEWEST) }
    var statusFilter by rememberSaveable { mutableStateOf<GameStatus?>(null) }
    var levelFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var withNoteOnly by rememberSaveable { mutableStateOf(false) }
    var withMistakesOnly by rememberSaveable { mutableStateOf(false) }
    var withHintsOnly by rememberSaveable { mutableStateOf(false) }
    var expandedGroupKeys by rememberSaveable { mutableStateOf(emptyList<String>()) }
    // Folders are closed without filters and open while one is applied
    val hasFilter = statusFilter != null || levelFilter != null || withNoteOnly || withMistakesOnly || withHintsOnly
    val filterKey = "$statusFilter|$levelFilter|$withNoteOnly|$withMistakesOnly|$withHintsOnly"
    var appliedFilterKey by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(filterKey) {
        if (filterKey != appliedFilterKey) {
            appliedFilterKey = filterKey
            expandedGroupKeys = if (hasFilter) LEVEL_GROUP_ORDER.map { it.name } + "UNRATED" else emptyList()
        }
    }
    var pendingResetItem by remember { mutableStateOf<LibraryPuzzle?>(null) }
    val unratedLabel = stringResource(R.string.my_puzzles_unrated)

    val resolvedItems = remember(items, gameHistory, gameResults) {
        PuzzleLibrary.resolve(items, gameHistory, gameResults)
    }

    val filteredItems = remember(resolvedItems, sortMode, statusFilter, levelFilter, withNoteOnly, withMistakesOnly, withHintsOnly, notedPuzzleIds) {
        PuzzleLibrary.filter(
            resolved = resolvedItems,
            status = statusFilter,
            level = levelFilter,
            withNoteOnly = withNoteOnly,
            notedPuzzleIds = notedPuzzleIds,
            newestFirst = sortMode == MyPuzzlesSort.DATE_NEWEST,
            withMistakesOnly = withMistakesOnly,
            withHintsOnly = withHintsOnly
        )
    }

    val levelGroups = remember(resolvedItems, filteredItems, unratedLabel) {
        val allByKey = resolvedItems.groupBy { r ->
            if (r.item.puzzle.isUnrated) "UNRATED" else r.item.puzzle.difficulty.name
        }
        val filteredByKey = filteredItems.groupBy { r ->
            if (r.item.puzzle.isUnrated) "UNRATED" else r.item.puzzle.difficulty.name
        }
        val groups = mutableListOf<LevelGroup>()
        LEVEL_GROUP_ORDER.forEach { diff ->
            val matching = filteredByKey[diff.name].orEmpty()
            if (matching.isNotEmpty()) {
                val allInLevel = allByKey[diff.name].orEmpty()
                groups.add(
                    LevelGroup(
                        key = diff.name,
                        label = diff.displayName,
                        rankOrder = diff.rankOrder,
                        items = matching,
                        totalCount = allInLevel.size,
                        solvedCount = allInLevel.count { it.status == GameStatus.SOLVED || it.solvedBefore }
                    )
                )
            }
        }
        val unratedMatching = filteredByKey["UNRATED"].orEmpty()
        if (unratedMatching.isNotEmpty()) {
            val allUnrated = allByKey["UNRATED"].orEmpty()
            groups.add(
                LevelGroup(
                    key = "UNRATED",
                    label = unratedLabel,
                    rankOrder = 0,
                    items = unratedMatching,
                    totalCount = allUnrated.size,
                    solvedCount = allUnrated.count { it.status == GameStatus.SOLVED || it.solvedBefore }
                )
            )
        }
        groups
    }

    BackHandler(onBack = onBack)

    // Show Undo snackbar whenever a puzzle is swiped away
    val deletedMsg = undoEvent?.let { stringResource(R.string.my_puzzles_deleted_snackbar, it.entry.name) }
    val undoLabel = stringResource(R.string.action_undo)
    LaunchedEffect(undoEvent?.eventId) {
        if (undoEvent != null && deletedMsg != null) {
            val res = snackbarHostState.showSnackbar(
                message = deletedMsg,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                onUndoDelete()
            } else {
                onClearUndo()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        com.nejma.sudoku.ui.components.MosaicWallBackground(enabled = showMosaicBackground)
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            modifier = Modifier
                .fillMaxSize()
                .safeTopPadding()
                .navigationBarsPadding()
        ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 560.dp)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("my_puzzles_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_courtyard),
                            tint = colors.text
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.my_puzzles_title), style = MaterialTheme.typography.headlineMedium, color = colors.text)
                        Text(
                            text = pluralStringResource(R.plurals.my_puzzles_saved_count, items.size, items.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenImport,
                    modifier = Modifier.testTag("my_puzzles_import_button")
                ) {
                    Text(stringResource(R.string.action_import))
                }
            }

            if (isGradingImports) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("my_puzzles_grading_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (importProgressTotal > 0) {
                                stringResource(R.string.grading_imports_progress, importProgressDone, importProgressTotal)
                            } else {
                                stringResource(R.string.grading_imports_starting)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        if (importProgressTotal > 0) {
                            LinearProgressIndicator(
                                progress = { (importProgressDone.toFloat() / importProgressTotal.toFloat()).coerceIn(0f, 1f) },
                                color = colors.cobalt,
                                trackColor = colors.borderSubtle,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(
                                color = colors.cobalt,
                                trackColor = colors.borderSubtle,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            val chipColors = FilterChipDefaults.filterChipColors(
                containerColor = colors.card,
                labelColor = colors.text,
                selectedContainerColor = colors.accent,
                selectedLabelColor = colors.onAccent
            )
            val chipBorder = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = false,
                borderColor = colors.borderSubtle,
                selectedBorderColor = colors.accent
            )

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = stringResource(R.string.my_puzzles_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.text,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.my_puzzles_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onOpenImport,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                        ) {
                            Text(stringResource(R.string.my_puzzles_import_cta))
                        }
                    }
                }
            } else {
                // Three dropdown filters; choosing an entry applies it at once
                val dateOptions = listOf(
                    MyPuzzlesSort.DATE_NEWEST to stringResource(R.string.chip_newest),
                    MyPuzzlesSort.DATE_OLDEST to stringResource(R.string.chip_oldest)
                )
                val levelOptions: List<Pair<String?, String>> =
                    listOf<Pair<String?, String>>(null to stringResource(R.string.my_puzzles_all_levels)) +
                        LEVEL_GROUP_ORDER.map { it.name to it.displayName } +
                        listOf("UNRATED" to unratedLabel)
                val statusOptions: List<Pair<GameStatus?, String>> = listOf(
                    null to stringResource(R.string.my_puzzles_all_statuses),
                    GameStatus.SOLVED to stringResource(R.string.my_puzzles_filter_solved),
                    GameStatus.UNSOLVED to stringResource(R.string.my_puzzles_filter_unsolved),
                    GameStatus.IN_PROGRESS to stringResource(R.string.my_puzzles_filter_in_progress),
                    GameStatus.FINISHED to stringResource(R.string.my_puzzles_filter_finished)
                )
                // Two rows of three, all visible without scrolling
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterDropdown(
                            options = dateOptions, selected = sortMode, highlighted = false,
                            colors = chipColors, border = chipBorder, tag = "filter_chip_date",
                            modifier = Modifier.weight(1f),
                            chipText = null,
                            onSelect = { sortMode = it }
                        )
                        FilterDropdown(
                            options = levelOptions, selected = levelFilter, highlighted = levelFilter != null,
                            colors = chipColors, border = chipBorder, tag = "filter_chip_level",
                            modifier = Modifier.weight(1f),
                            chipText = if (levelFilter == null) stringResource(R.string.chip_level) else null,
                            onSelect = { chosen ->
                                levelFilter = chosen
                            }
                        )
                        FilterDropdown(
                            options = statusOptions, selected = statusFilter, highlighted = statusFilter != null,
                            colors = chipColors, border = chipBorder, tag = "filter_chip_status",
                            modifier = Modifier.weight(1f),
                            chipText = if (statusFilter == null) stringResource(R.string.chip_status) else null,
                            onSelect = { chosen ->
                                statusFilter = chosen
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Triple(R.string.my_puzzles_filter_with_note, withNoteOnly, "filter_chip_with_note"),
                            Triple(R.string.chip_with_mistakes, withMistakesOnly, "filter_chip_with_mistakes"),
                            Triple(R.string.chip_with_hints, withHintsOnly, "filter_chip_with_hints")
                        ).forEachIndexed { index, (label, on, tag) ->
                            FilterChip(
                                selected = on,
                                onClick = {
                                    when (index) {
                                        0 -> withNoteOnly = !on
                                        1 -> withMistakesOnly = !on
                                        else -> withHintsOnly = !on
                                    }
                                },
                                label = { ChipLabel(stringResource(label)) },
                                colors = chipColors,
                                border = chipBorder,
                                modifier = Modifier.weight(1f).testTag(tag)
                            )
                        }
                    }
                }

                if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            KhatamIcon(
                                modifier = Modifier.size(36.dp),
                                color = colors.accent,
                                secondaryColor = null,
                                filled = false
                            )
                            Text(
                                text = stringResource(R.string.my_puzzles_filter_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.text,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.my_puzzles_filter_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = {
                                    statusFilter = null
                                    levelFilter = null
                                    withNoteOnly = false
                                    withMistakesOnly = false
                                    withHintsOnly = false
                                },
                                modifier = Modifier.testTag("my_puzzles_clear_filter_button")
                            ) {
                                Text(stringResource(R.string.my_puzzles_filter_clear))
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.my_puzzles_swipe_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        levelGroups.forEach { group ->
                            val isExpanded = group.key in expandedGroupKeys
                            item(key = "group_header_${group.key}") {
                                LevelGroupHeaderCard(
                                    group = group,
                                    isExpanded = isExpanded,
                                    onToggle = {
                                        expandedGroupKeys = when {
                                            isExpanded -> expandedGroupKeys - group.key
                                            hasFilter -> expandedGroupKeys + group.key
                                            // Without a filter only one folder is open at a time
                                            else -> listOf(group.key)
                                        }
                                    }
                                )
                            }
                            if (isExpanded) {
                                items(items = group.items, key = { it.item.id }) { resolved ->
                                    val item = resolved.item
                                    val dismissState = rememberSwipeToDismissBoxState(
                                        confirmValueChange = { value ->
                                            if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                                                onDelete(item.id)
                                                true
                                            } else false
                                        }
                                    )

                                    SwipeToDismissBox(
                                        state = dismissState,
                                        modifier = Modifier.padding(start = 8.dp),
                                        backgroundContent = {
                                            val bg by animateColorAsState(
                                                targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.Settled) {
                                                    Color.Transparent
                                                } else {
                                                    colors.errorContainer
                                                },
                                                label = "swipe_bg"
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(bg, RoundedCornerShape(18.dp))
                                                    .padding(horizontal = 20.dp),
                                                contentAlignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                                                    Alignment.CenterStart
                                                } else {
                                                    Alignment.CenterEnd
                                                }
                                            ) {
                                                if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.action_delete), tint = colors.error)
                                                        Text(stringResource(R.string.action_delete), color = colors.error, style = MaterialTheme.typography.labelLarge)
                                                    }
                                                }
                                            }
                                        },
                                        content = {
                                            val copiedMsg = stringResource(R.string.my_puzzles_copied_snackbar, item.name)
                                            LibraryPuzzleCard(
                                                item = item,
                                                status = resolved.status,
                                                bestTimeSeconds = resolved.bestTimeSeconds,
                                                dateLabel = dateFmt.format(Date(resolved.createdAtMillis)),
                                                onRename = { newName -> onRename(item.id, newName) },
                                                onPlay = { onPlay(item) },
                                                onResetClick = { pendingResetItem = item },
                                                onExport = {
                                                    val payload = exportTextProvider(item.puzzle)
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cm.setPrimaryClip(ClipData.newPlainText(item.name, payload))
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            message = copiedMsg,
                                                            duration = SnackbarDuration.Short
                                                        )
                                                    }
                                                    onExported()
                                                }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

        pendingResetItem?.let { target ->
            val resetDoneMsg = stringResource(R.string.my_puzzles_reset_snackbar, target.name)
            AlertDialog(
                onDismissRequest = { pendingResetItem = null },
                containerColor = colors.card,
                titleContentColor = colors.text,
                textContentColor = colors.textSecondary,
                title = { Text(stringResource(R.string.my_puzzles_reset_confirm_title)) },
                text = { Text(stringResource(R.string.my_puzzles_reset_confirm_body, target.name)) },
                confirmButton = {
                    Button(
                        onClick = {
                            onReset(target)
                            pendingResetItem = null
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    message = resetDoneMsg,
                                    duration = SnackbarDuration.Short
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier.testTag("confirm_reset_library_${target.id}")
                    ) {
                        Text(stringResource(R.string.my_puzzles_reset_action))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingResetItem = null }) {
                        Text(stringResource(R.string.action_cancel), color = colors.text)
                    }
                }
            )
        }
    }
}

@Composable
private fun LevelGroupHeaderCard(
    group: LevelGroup,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    val colors = NejmaTheme.colors
    val progress = if (group.totalCount > 0) {
        (group.solvedCount.toFloat() / group.totalCount.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
        border = BorderStroke(
            width = if (isExpanded) 1.5.dp else 1.dp,
            color = if (isExpanded) colors.accent else colors.borderSubtle
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("level_group_${group.key}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = group.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.text
                    )
                    DifficultyDotMeter(
                        rankOrder = group.rankOrder,
                        dotSize = 5.5.dp,
                        spacing = 2.5.dp,
                        filledColor = colors.accent,
                        emptyColor = colors.textSecondary.copy(alpha = 0.45f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.my_puzzles_group_count, group.items.size, group.items.size),
                        style = TabularDigitStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = stringResource(
                            if (isExpanded) R.string.cd_collapse_level_group else R.string.cd_expand_level_group,
                            group.label
                        ),
                        tint = colors.textSecondary
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = colors.accent,
                    trackColor = colors.tileEmpty,
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
                Text(
                    text = stringResource(R.string.my_puzzles_group_solved, group.solvedCount, group.totalCount),
                    style = TabularDigitStyle.copy(fontSize = 11.sp, color = colors.textSecondary)
                )
            }
        }
    }
}

@Composable
private fun LibraryPuzzleCard(
    item: LibraryPuzzle,
    status: GameStatus,
    bestTimeSeconds: Long?,
    dateLabel: String,
    onRename: (String) -> Unit,
    onPlay: () -> Unit,
    onResetClick: () -> Unit,
    onExport: () -> Unit
) {
    val colors = NejmaTheme.colors
    var editing by remember(item.id) { mutableStateOf(false) }
    var draftName by remember(item.id, item.name) { mutableStateOf(item.name) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Inline editable name row
            if (editing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            onRename(draftName)
                            editing = false
                        }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rename_input_${item.id}")
                    )
                    IconButton(
                        onClick = {
                            onRename(draftName)
                            editing = false
                        },
                        modifier = Modifier.testTag("rename_save_${item.id}")
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.cd_save_name), tint = colors.cobalt)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable { editing = true }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KhatamIcon(
                            modifier = Modifier.size(16.dp),
                            color = colors.accent,
                            secondaryColor = null,
                            filled = true
                        )
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.text
                        )
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.cd_rename_puzzle),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Mode chip
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (item.puzzle.mode == GameMode.KILLER) {
                            colors.accent.copy(alpha = 0.18f)
                        } else {
                            colors.cobalt.copy(alpha = 0.15f)
                        }
                    ) {
                        Text(
                            text = stringResource(if (item.puzzle.mode == GameMode.KILLER) R.string.mode_killer else R.string.mode_regular),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.text,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Level + 5-dot meter + date + best time
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.puzzle.levelLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.text
                    )
                    DifficultyDotMeter(
                        rankOrder = item.puzzle.levelRankOrder,
                        dotSize = 5.dp,
                        spacing = 2.5.dp,
                        filledColor = colors.accent,
                        emptyColor = colors.textSecondary.copy(alpha = 0.45f)
                    )
                }
                Text(
                    text = stringResource(
                        R.string.my_puzzles_best_label,
                        dateLabel,
                        bestTimeSeconds?.let { formatClock(it) } ?: stringResource(R.string.my_puzzles_best_none)
                    ),
                    style = TabularDigitStyle.copy(fontSize = 11.sp, color = colors.textSecondary)
                )
            }

            // Actions: Play & Export
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExport,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_library_${item.id}")
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_export))
                }
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("play_library_${item.id}")
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_play))
                }
            }

            if (status == GameStatus.SOLVED) {
                OutlinedButton(
                    onClick = onResetClick,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("reset_library_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        tint = colors.text,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.my_puzzles_reset_action), color = colors.text)
                }
            }
        }
    }
}

/** A filter chip that opens a menu of its choices. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> FilterDropdown(
    options: List<Pair<T, String>>,
    selected: T,
    highlighted: Boolean,
    colors: SelectableChipColors,
    border: BorderStroke,
    tag: String,
    modifier: Modifier,
    chipText: String?,
    onSelect: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        FilterChip(
            selected = highlighted,
            onClick = { open = true },
            label = { ChipLabel((chipText ?: options.firstOrNull { it.first == selected }?.second.orEmpty()) + " \u25BE") },
            colors = colors,
            border = border,
            modifier = Modifier.fillMaxWidth().testTag(tag)
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = {
                        Text(label, fontWeight = if (value == selected) FontWeight.Bold else FontWeight.Normal)
                    },
                    onClick = {
                        open = false
                        onSelect(value)
                    }
                )
            }
        }
    }
}

/** One centred line that shrinks to an ellipsis rather than breaking a chip in two. */
@Composable
private fun ChipLabel(text: String) {
    Text(
        text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}
