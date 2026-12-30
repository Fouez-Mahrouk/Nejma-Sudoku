package com.nejma.sudoku.viewmodel

import com.nejma.sudoku.data.PuzzleLibrary
import com.nejma.sudoku.data.readTextBounded
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nejma.sudoku.data.AchievementDef
import com.nejma.sudoku.data.AppTab
import com.nejma.sudoku.data.FeedbackHelper
import com.nejma.sudoku.data.FillCandidatesMode
import com.nejma.sudoku.data.GameHistoryEntry
import com.nejma.sudoku.data.GameOutcome
import com.nejma.sudoku.data.GameResult
import com.nejma.sudoku.data.GameStatus
import com.nejma.sudoku.data.LibraryPuzzle
import com.nejma.sudoku.data.MoveSnapshot
import com.nejma.sudoku.data.NejmaAchievements
import com.nejma.sudoku.data.NejmaProfile
import com.nejma.sudoku.data.NejmaProgressionConstants
import com.nejma.sudoku.data.NejmaSettings
import com.nejma.sudoku.data.NejmaStore
import com.nejma.sudoku.data.NotesBehavior
import com.nejma.sudoku.data.RippleEvent
import com.nejma.sudoku.data.SavedGame
import com.nejma.sudoku.data.UndoDeleteLibraryEvent
import com.nejma.sudoku.data.WallTileEntry
import com.nejma.sudoku.data.WinSummary
import com.nejma.sudoku.engine.AcademyLesson
import com.nejma.sudoku.engine.AcademyLessons
import com.nejma.sudoku.engine.Difficulty
import com.nejma.sudoku.engine.GameMode
import com.nejma.sudoku.engine.HintStep
import com.nejma.sudoku.engine.ImportValidationResult
import com.nejma.sudoku.engine.KillerCage
import com.nejma.sudoku.engine.KillerEngine
import com.nejma.sudoku.engine.LessonMasteryState
import com.nejma.sudoku.engine.PuzzleCodec
import com.nejma.sudoku.engine.PuzzleGenerator
import com.nejma.sudoku.engine.RegularPuzzleCache
import com.nejma.sudoku.engine.SeededRandom
import com.nejma.sudoku.engine.SudokuPuzzle
import com.nejma.sudoku.engine.SudokuSolver
import com.nejma.sudoku.engine.TechniqueDetector
import com.nejma.sudoku.ui.components.TileStyleId
import com.nejma.sudoku.ui.theme.ThemeMode
import com.nejma.sudoku.ui.theme.ThemePrizeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class ActiveGameState(
    val puzzle: SudokuPuzzle,
    val values: IntArray,
    val notes: Array<Int>,
    val selectedCell: Int = 40, // center cell
    val notesMode: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val mistakes: Int = 0,
    val hintsUsed: Int = 0,
    val conflicts: Set<Int> = emptySet(),
    val invalidCageCells: Set<Int> = emptySet(),
    val gentleMismatchCell: Int? = null,
    val activeHint: HintStep? = null,
    val hintLevel: Int = 0, // 0 = closed, 1 = nudge, 2 = technique, 3 = full step
    val countedHintStepKeys: Set<String> = emptySet(),
    val showCombosSheet: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val rippleEvent: RippleEvent? = null,
    val lastCompletedUnitLabel: String? = null,
    val isPaused: Boolean = false,
    val sessionId: Long = 0L,
    val isFinished: Boolean = false,
    val historyId: String = "",
    val createdAtMillis: Long = 0L,
    val isNoRewardReplay: Boolean = false,
    val solvedBefore: Boolean = false
)

data class NejmaUiState(
    val activeTab: AppTab = AppTab.COURTYARD,
    val settings: NejmaSettings = NejmaSettings(),
    val profile: NejmaProfile = NejmaProfile(),
    val todayDateKey: String = "",
    val todayDailyMode: GameMode = GameMode.REGULAR,
    val todayDailyDifficulty: Difficulty = Difficulty.EASY,
    val todayDailyPuzzle: SudokuPuzzle? = null,
    val todayDailyProgress: Float = 0f,
    val todayDailyCompleted: Boolean = false,
    val todayDailyRevealed: Boolean = false,
    val savedContinueGame: SavedGame? = null,
    val activeGame: ActiveGameState? = null,
    val activeLesson: AcademyLesson? = null,
    val winSummary: WinSummary? = null,
    val isGenerating: Boolean = false,
    val systemReducedMotion: Boolean = false,
    val statusBanner: String? = null,
    val importFeedback: ImportValidationResult? = null,
    val isGradingImports: Boolean = false,
    val importProgressDone: Int = 0,
    val importProgressTotal: Int = 0,
    val lastExportText: String? = null,
    val showImportExportDialog: Boolean = false,
    val showQuickStartDialog: GameMode? = null,
    val showSurpriseDialog: Boolean = false,
    val showMyPuzzles: Boolean = false,
    val showDailyCalendar: Boolean = false,
    val dailyInProgressKeys: Set<String> = emptySet(),
    val myPuzzles: List<LibraryPuzzle> = emptyList(),
    val gameHistory: List<GameHistoryEntry> = emptyList(),
    val undoDeleteEvent: UndoDeleteLibraryEvent? = null,
    val wallDateKeys: List<String> = emptyList(),
    val notes: Map<String, String> = emptyMap(),
    val hiddenPuzzles: Set<String> = emptySet(),
    val gameResults: List<GameResult> = emptyList()
) {
    /** Everything My Puzzles lists: imports plus played puzzles. */
    val libraryEntries: List<LibraryPuzzle>
        get() = PuzzleLibrary.entries(myPuzzles, gameHistory, hiddenPuzzles)

    /** The stored streak only counts while the last daily solved is today's or yesterday's. */
    val displayStreak: Int
        get() {
            val last = profile.lastDailyDateKey ?: return 0
            val parts = todayDateKey.split("-").mapNotNull { it.toIntOrNull() }
            if (parts.size != 3) return profile.currentStreak
            val yesterday = Calendar.getInstance().apply {
                set(parts[0], parts[1] - 1, parts[2], 12, 0, 0)
                add(Calendar.DAY_OF_MONTH, -1)
            }
            val yesterdayKey = SeededRandom.dateKey(
                yesterday.get(Calendar.YEAR),
                yesterday.get(Calendar.MONTH) + 1,
                yesterday.get(Calendar.DAY_OF_MONTH)
            )
            return if (last == todayDateKey || last == yesterdayKey) profile.currentStreak else 0
        }

    val reducedMotion: Boolean get() = systemReducedMotion || settings.reducedMotionOverride
}

class NejmaViewModel(application: Application) : AndroidViewModel(application) {
    private val store = NejmaStore(application)
    private val feedback = FeedbackHelper(application)

    private val _uiState = MutableStateFlow(NejmaUiState())
    val uiState: StateFlow<NejmaUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<MoveSnapshot>()
    private val redoStack = ArrayDeque<MoveSnapshot>()
    private var timerJob: Job? = null
    private var isInBackground = false
    private var cacheFillJob: Job? = null
    private var rippleSeq = 0L
    private var undoDeleteSeq = 0L
    private var nextSessionId = 0L
    private var historySeq = 0L
    private val finishedSessionIds = mutableSetOf<Long>()

    init {
        val settings = store.loadSettings()
        val profile = store.loadProfile()
        val savedActive = store.loadActiveGame()
        val library = store.loadLibrary()
        val migratedHistory = store.migrateGameHistoryIfNeeded(
            library = library,
            savedActive = savedActive,
            limitMistakes = settings.limitMistakes
        )
        val unfinishedActive = savedActive?.takeIf { g ->
            !g.isCompleted && !SudokuSolver.isSolved(g.values, g.puzzle.cages)
        }
        if (savedActive != null && unfinishedActive == null) {
            store.saveActiveGame(null)
        }
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val todayKey = SeededRandom.dateKey(y, m, d)
        val (todayMode, todayDiff) = PuzzleGenerator.dailyPairForDate(y, m, d)
        val wallDays = buildRecentWallDates(30)

        _uiState.update {
            it.copy(
                settings = settings,
                profile = profile,
                todayDateKey = todayKey,
                todayDailyMode = todayMode,
                todayDailyDifficulty = todayDiff,
                todayDailyRevealed = todayKey in profile.revealedDailyDateKeys && todayKey !in profile.wallTiles,
                savedContinueGame = unfinishedActive,
                systemReducedMotion = feedback.isSystemReducedMotion(),
                myPuzzles = library,
                gameHistory = migratedHistory,
                wallDateKeys = wallDays
            )
        }

        loadTodayDaily(y, m, d, todayKey)
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                if (!isInBackground) refreshToday()
            }
        }
        _uiState.update {
            it.copy(
                notes = store.loadNotes(),
                hiddenPuzzles = store.loadHiddenPuzzles(),
                gameResults = store.loadGameResults()
            )
        }
        store.loadReadyPuzzles().forEach { RegularPuzzleCache.putIfNeeded(it) }
        warmRegularPuzzleCache()
        regradeExistingImportsOnce()
    }

    private fun regradeExistingImportsOnce() {
        if (store.areImportsRegradedV1()) return
        viewModelScope.launch {
            val librarySnapshot = store.loadLibrary()
            val historySnapshot = store.loadGameHistory()
            val libraryIds = librarySnapshot.map { it.id }.toSet()
            val candidates = linkedMapOf<String, SudokuPuzzle>()
            librarySnapshot.forEach { item ->
                val key = "${item.puzzle.mode.name}|${PuzzleCodec.canonicalGivensKey(item.puzzle.givens)}|${item.puzzle.cages.hashCode()}"
                candidates.putIfAbsent(key, item.puzzle)
            }
            historySnapshot.forEach { entry ->
                if (entry.puzzle.id.startsWith("imp_") || entry.puzzle.id in libraryIds) {
                    val key = "${entry.puzzle.mode.name}|${PuzzleCodec.canonicalGivensKey(entry.puzzle.givens)}|${entry.puzzle.cages.hashCode()}"
                    candidates.putIfAbsent(key, entry.puzzle)
                }
            }
            if (candidates.isEmpty()) {
                store.markImportsRegradedV1()
                return@launch
            }

            val total = candidates.size
            _uiState.update {
                it.copy(
                    isGradingImports = true,
                    importProgressDone = 0,
                    importProgressTotal = total
                )
            }
            try {
                val gradedByKey = withContext(Dispatchers.Default) {
                    val map = HashMap<String, SudokuPuzzle>(total)
                    var done = 0
                    for ((key, puzzle) in candidates) {
                        val graded = PuzzleCodec.gradeImportedPuzzle(puzzle)
                        map[key] = graded
                        done++
                        val currentDone = done
                        _uiState.update {
                            it.copy(importProgressDone = currentDone, importProgressTotal = total)
                        }
                    }
                    map
                }

                fun applyGrade(p: SudokuPuzzle): SudokuPuzzle {
                    val key = "${p.mode.name}|${PuzzleCodec.canonicalGivensKey(p.givens)}|${p.cages.hashCode()}"
                    val g = gradedByKey[key] ?: return p
                    return p.copy(
                        difficulty = g.difficulty,
                        hardestTechnique = g.hardestTechnique,
                        isUnrated = g.isUnrated
                    )
                }

                val updatedLib = store.loadLibrary().map { item ->
                    item.copy(puzzle = applyGrade(item.puzzle))
                }
                store.saveLibrary(updatedLib)

                val updatedHistory = store.loadGameHistory().map { entry ->
                    if (entry.puzzle.id.startsWith("imp_") || entry.puzzle.id in libraryIds) {
                        entry.copy(puzzle = applyGrade(entry.puzzle))
                    } else entry
                }
                store.saveGameHistory(updatedHistory, flush = false)

                val updatedSaved = _uiState.value.savedContinueGame?.let { sg ->
                    if (sg.puzzle.id.startsWith("imp_") || sg.puzzle.id in libraryIds) {
                        sg.copy(puzzle = applyGrade(sg.puzzle)).also { store.saveActiveGame(it) }
                    } else sg
                }
                val updatedActive = _uiState.value.activeGame?.let { ag ->
                    if (ag.puzzle.id.startsWith("imp_") || ag.puzzle.id in libraryIds) {
                        ag.copy(puzzle = applyGrade(ag.puzzle))
                    } else ag
                }
                store.markImportsRegradedV1()

                _uiState.update {
                    it.copy(
                        myPuzzles = updatedLib,
                        gameHistory = updatedHistory,
                        savedContinueGame = updatedSaved,
                        activeGame = updatedActive,
                        isGradingImports = false,
                        importProgressDone = 0,
                        importProgressTotal = 0
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isGradingImports = false,
                        importProgressDone = 0,
                        importProgressTotal = 0
                    )
                }
            }
        }
    }

    private fun saveReadyPuzzles() = store.saveReadyPuzzles(RegularPuzzleCache.snapshot())

    private fun warmRegularPuzzleCache(priority: Difficulty? = null) {
        cacheFillJob?.cancel()
        cacheFillJob = viewModelScope.launch(Dispatchers.Default) {
            if (priority != null) {
                RegularPuzzleCache.fillLevel(priority, ::saveReadyPuzzles)
            }
            RegularPuzzleCache.fillAllLevels(::saveReadyPuzzles)
        }
    }

    private fun buildRecentWallDates(count: Int): List<String> {
        val list = mutableListOf<String>()
        val cal = Calendar.getInstance()
        repeat(count) {
            list.add(
                SeededRandom.dateKey(
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH)
                )
            )
            cal.add(Calendar.DAY_OF_MONTH, -1)
        }
        return list
    }

    private fun loadOrGenerateDailyPuzzle(
        year: Int,
        month: Int,
        day: Int,
        isLate: Boolean
    ): SudokuPuzzle {
        val dateKey = SeededRandom.dateKey(year, month, day)
        store.loadDailyPuzzle(dateKey)
            ?.takeIf { it.mode == GameMode.REGULAR }
            ?.let { saved ->
                return saved.copy(isLateDaily = isLate)
            }
        store.loadDailyGame(dateKey)?.puzzle
            ?.takeIf { it.mode == GameMode.REGULAR }
            ?.let { fromGame ->
                store.saveDailyPuzzle(dateKey, fromGame)
                return fromGame.copy(isLateDaily = isLate)
            }
        val generated = PuzzleGenerator.generateDaily(year, month, day, isLate = isLate)
        store.saveDailyPuzzle(dateKey, generated)
        return generated
    }

    private fun loadTodayDaily(year: Int, month: Int, day: Int, dateKey: String) {
        val cached = store.loadDailyGame(dateKey)?.takeIf { it.puzzle.mode == GameMode.REGULAR }
        if (cached != null) {
            store.saveDailyPuzzle(dateKey, cached.puzzle)
            _uiState.update {
                val solved = dateKey in it.profile.wallTiles
                val revealed = !solved && dateKey in it.profile.revealedDailyDateKeys
                it.copy(
                    todayDailyPuzzle = cached.puzzle,
                    todayDailyProgress = if (revealed && !cached.isCompleted) 0f else cached.progressFraction,
                    todayDailyCompleted = !revealed && (cached.isCompleted || solved),
                    todayDailyRevealed = revealed
                )
            }
            return
        }
        viewModelScope.launch {
            val puzzle = withContext(Dispatchers.Default) {
                loadOrGenerateDailyPuzzle(year, month, day, isLate = false)
            }
            _uiState.update {
                if (it.todayDateKey != dateKey) return@update it
                val solved = dateKey in it.profile.wallTiles
                val revealed = !solved && dateKey in it.profile.revealedDailyDateKeys
                it.copy(
                    todayDailyPuzzle = puzzle,
                    todayDailyProgress = if (solved) 1f else 0f,
                    todayDailyCompleted = solved,
                    todayDailyRevealed = revealed
                )
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab, activeLesson = null) }
    }

    fun openQuickStartDialog(mode: GameMode?) {
        _uiState.update { it.copy(showQuickStartDialog = mode) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun openSurpriseDialog(open: Boolean) {
        _uiState.update {
            it.copy(
                showSurpriseDialog = open,
                gameHistory = if (open) store.loadGameHistory() else it.gameHistory
            )
        }
    }

    private fun surpriseCandidateKey(p: SudokuPuzzle): String =
        "${p.mode.name}|${PuzzleCodec.canonicalGivensKey(p.givens)}|${p.cages.hashCode()}"

    fun startSurpriseForMode(mode: GameMode) {
        val history = store.loadGameHistory()
        val library = store.loadLibrary()
        val rng = java.util.Random()
        val lastKey = store.loadLastSurpriseKey()
        _uiState.update { it.copy(showSurpriseDialog = false, gameHistory = history, myPuzzles = library) }

        // Deduplicated existing pool: saved history + imported library for chosen mode, any level.
        val existingByKey = linkedMapOf<String, Any>()
        val hidden = store.loadHiddenPuzzles()
        history
            .filter { it.puzzle.mode == mode && it.puzzle.id !in hidden }
            .sortedByDescending { it.lastPlayedAtMillis }
            .forEach { entry ->
                existingByKey.putIfAbsent(surpriseCandidateKey(entry.puzzle), entry)
            }
        library
            .filter { it.puzzle.mode == mode }
            .forEach { item ->
                existingByKey.putIfAbsent(surpriseCandidateKey(item.puzzle), item)
            }

        val eligibleKeys = existingByKey.keys.filter { it != lastKey }
        val shouldPickExisting = eligibleKeys.isNotEmpty() &&
            rng.nextInt(if (eligibleKeys.size == 1) 2 else 3) != 0

        if (shouldPickExisting) {
            val chosenKey = eligibleKeys[rng.nextInt(eligibleKeys.size)]
            store.saveLastSurpriseKey(chosenKey)
            when (val chosen = existingByKey[chosenKey]) {
                is GameHistoryEntry -> {
                    when (chosen.status) {
                        GameStatus.SOLVED, GameStatus.FINISHED -> openReplayFromSurprise(chosen)
                        GameStatus.IN_PROGRESS, GameStatus.UNSOLVED -> openHistoryEntry(chosen)
                    }
                }
                is LibraryPuzzle -> {
                    if (chosen.bestTimeSeconds != null) {
                        val now = System.currentTimeMillis()
                        val synthetic = GameHistoryEntry(
                            id = chosen.id,
                            puzzle = chosen.puzzle,
                            values = chosen.puzzle.givens.clone(),
                            notes = Array(81) { 0 },
                            createdAtMillis = chosen.importedAtMillis,
                            lastPlayedAtMillis = now,
                            elapsedSeconds = 0L,
                            mistakes = 0,
                            hintsUsed = 0,
                            status = GameStatus.SOLVED,
                            name = chosen.name,
                            bestTimeSeconds = chosen.bestTimeSeconds,
                            solvedBefore = true,
                            isNoRewardReplay = true
                        )
                        openReplayFromSurprise(synthetic)
                    } else {
                        openNewPuzzle(chosen.puzzle)
                    }
                }
            }
            return
        }

        val difficulty = Difficulty.entries[rng.nextInt(Difficulty.entries.size)]
        if (mode == GameMode.REGULAR) {
            val cached = RegularPuzzleCache.takeOrNull(difficulty)?.also { saveReadyPuzzles() }
            if (cached != null && surpriseCandidateKey(cached) != lastKey) {
                store.saveLastSurpriseKey(surpriseCandidateKey(cached))
                warmRegularPuzzleCache(priority = difficulty)
                openNewPuzzle(cached)
                return
            }
        }
        _uiState.update { it.copy(isGenerating = true) }
        viewModelScope.launch {
            var puzzle: SudokuPuzzle
            var attempts = 0
            do {
                val seed = System.currentTimeMillis() xor rng.nextLong() xor (attempts * 31337L)
                puzzle = withContext(Dispatchers.Default) {
                    if (mode == GameMode.KILLER) {
                        PuzzleGenerator.generateKiller(seed, difficulty)
                    } else {
                        PuzzleGenerator.generateRegular(seed, difficulty)
                    }
                }
                attempts++
            } while (surpriseCandidateKey(puzzle) == lastKey && attempts < 3)
            store.saveLastSurpriseKey(surpriseCandidateKey(puzzle))
            if (mode == GameMode.REGULAR) {
                warmRegularPuzzleCache(priority = difficulty)
            }
            _uiState.update { it.copy(isGenerating = false) }
            openNewPuzzle(puzzle)
        }
    }

    private fun openReplayFromSurprise(entry: GameHistoryEntry) {
        val firstEmpty = (0 until 81).firstOrNull { entry.puzzle.givens[it] == 0 } ?: 40
        undoStack.clear()
        redoStack.clear()
        val puzzle = if (entry.puzzle.dailyDateKey != null) {
            entry.puzzle.copy(isLateDaily = true)
        } else {
            entry.puzzle
        }
        val wasSolved = entry.solvedBefore || entry.status == GameStatus.SOLVED
        val state = ActiveGameState(
            puzzle = puzzle,
            values = puzzle.givens.clone(),
            notes = Array(81) { 0 },
            selectedCell = firstEmpty,
            elapsedSeconds = 0L,
            mistakes = 0,
            hintsUsed = 0,
            conflicts = emptySet(),
            invalidCageCells = emptySet(),
            sessionId = ++nextSessionId,
            isFinished = false,
            isPaused = false,
            historyId = entry.id,
            createdAtMillis = entry.createdAtMillis,
            isNoRewardReplay = true,
            solvedBefore = wasSolved
        )
        _uiState.update { it.copy(activeGame = state, winSummary = null, activeLesson = null) }
        persistGameSnapshot(state, completed = false, historyStatus = GameStatus.IN_PROGRESS)
        startTimer()
    }

    private fun openHistoryEntry(entry: GameHistoryEntry) {
        undoStack.clear()
        redoStack.clear()
        val firstEmpty = (0 until 81).firstOrNull { entry.values[it] == 0 } ?: 40
        val conflicts = SudokuSolver.findConflicts(entry.values)
        val invalidCages = if (entry.puzzle.cages.isNotEmpty()) {
            KillerEngine.findInvalidCageCells(entry.values, entry.puzzle.cages)
        } else emptySet()
        val isTerminalSolvedOrRevealed = entry.status == GameStatus.SOLVED ||
            (entry.status == GameStatus.FINISHED && SudokuSolver.isSolved(entry.values, entry.puzzle.cages))
        val state = ActiveGameState(
            puzzle = entry.puzzle,
            values = entry.values.clone(),
            notes = entry.notes.clone(),
            selectedCell = firstEmpty,
            elapsedSeconds = entry.elapsedSeconds,
            mistakes = entry.mistakes,
            hintsUsed = entry.hintsUsed,
            conflicts = conflicts,
            invalidCageCells = invalidCages,
            sessionId = ++nextSessionId,
            isFinished = isTerminalSolvedOrRevealed,
            historyId = entry.id,
            createdAtMillis = entry.createdAtMillis,
            isNoRewardReplay = entry.isNoRewardReplay,
            solvedBefore = entry.solvedBefore || entry.status == GameStatus.SOLVED
        )
        _uiState.update { it.copy(activeGame = state, winSummary = null, activeLesson = null) }
        if (!isTerminalSolvedOrRevealed) {
            val nextStatus = if (entry.status == GameStatus.UNSOLVED) {
                GameStatus.IN_PROGRESS
            } else if (isOutOfMistakes(_uiState.value, state)) {
                GameStatus.FINISHED
            } else {
                entry.status
            }
            persistGameSnapshot(state, completed = false, historyStatus = nextStatus)
            startTimer()
        }
    }

    fun startSurpriseGame() {
        openSurpriseDialog(true)
    }

    fun openMyPuzzles(open: Boolean) {
        _uiState.update {
            it.copy(
                showMyPuzzles = open,
                gameHistory = if (open) store.loadGameHistory() else it.gameHistory
            )
        }
    }

    fun playLibraryPuzzle(item: LibraryPuzzle) {
        // A daily keeps its own saved state, so it is opened the way the calendar opens it
        val dailyKey = item.puzzle.dailyDateKey
        if (dailyKey != null && _uiState.value.myPuzzles.none { it.id == item.id }) {
            openDailyCalendarDate(dailyKey)
            return
        }
        val unfinished = store.loadGameHistory()
            .filter { it.puzzle.id == item.puzzle.id && it.status == GameStatus.IN_PROGRESS }
            .maxByOrNull { it.lastPlayedAtMillis }
        if (unfinished != null) openHistoryEntry(unfinished) else openNewPuzzle(item.puzzle)
    }

    fun resetLibraryPuzzle(item: LibraryPuzzle) {
        val now = System.currentTimeMillis()
        val history = store.loadGameHistory()
        val match = history.firstOrNull { it.id == item.id }
            ?: history.firstOrNull { it.puzzle.id == item.puzzle.id && it.status == GameStatus.SOLVED }
            ?: history.firstOrNull { it.puzzle.id == item.puzzle.id }
        val resetEntry = GameHistoryEntry(
            id = match?.id ?: item.id,
            puzzle = item.puzzle,
            values = item.puzzle.givens.clone(),
            notes = Array(81) { 0 },
            createdAtMillis = match?.createdAtMillis ?: item.importedAtMillis,
            lastPlayedAtMillis = now,
            elapsedSeconds = 0L,
            mistakes = 0,
            hintsUsed = 0,
            status = GameStatus.UNSOLVED,
            name = match?.name ?: item.name,
            bestTimeSeconds = null
        )
        val nextHistory = history.toMutableList().apply {
            removeAll { it.id == resetEntry.id || it.puzzle.id == item.puzzle.id }
            add(0, resetEntry)
        }
        store.saveGameHistory(nextHistory)

        val activeSaved = store.loadActiveGame()
        val clearSaved = activeSaved?.puzzle?.id == item.puzzle.id
        if (clearSaved) {
            store.saveActiveGame(null)
        }
        if (item.puzzle.dailyDateKey != null) {
            store.clearDailyGame(item.puzzle.dailyDateKey)
        }

        val updatedLib = _uiState.value.myPuzzles.map {
            if (it.id == item.id) it.copy(bestTimeSeconds = null) else it
        }
        store.saveLibrary(updatedLib)

        _uiState.update {
            it.copy(
                myPuzzles = updatedLib,
                gameHistory = store.loadGameHistory(),
                savedContinueGame = if (clearSaved) null else it.savedContinueGame
            )
        }
    }

    fun renameLibraryPuzzle(id: String, newName: String) {
        val trimmed = newName.trim().ifBlank { return }
        val updated = _uiState.value.myPuzzles.map {
            if (it.id == id) it.copy(name = trimmed) else it
        }
        store.saveLibrary(updated)
        val history = store.loadGameHistory()
        val match = history.firstOrNull { it.id == id || (it.puzzle.id == id && it.name != null) }
        if (match != null) {
            store.upsertGameHistory(match.copy(name = trimmed))
        }
        _uiState.update { it.copy(myPuzzles = updated, gameHistory = store.loadGameHistory()) }
    }

    fun deleteLibraryPuzzle(id: String) {
        val entry = _uiState.value.libraryEntries.firstOrNull { it.id == id } ?: return
        val list = _uiState.value.myPuzzles
        val idx = list.indexOfFirst { it.id == id }
        val next = list.filterNot { it.id == id }
        if (idx != -1) store.saveLibrary(next)
        val hidden = store.loadHiddenPuzzles() + entry.puzzle.id
        store.saveHiddenPuzzles(hidden)
        val continued = store.loadActiveGame()?.puzzle?.id == entry.puzzle.id
        if (continued) store.saveActiveGame(null)
        _uiState.update {
            it.copy(
                myPuzzles = next,
                hiddenPuzzles = hidden,
                savedContinueGame = if (continued) null else it.savedContinueGame,
                undoDeleteEvent = UndoDeleteLibraryEvent(++undoDeleteSeq, entry, idx)
            )
        }
    }

    fun undoDeleteLibraryPuzzle() {
        val evt = _uiState.value.undoDeleteEvent ?: return
        val next = _uiState.value.myPuzzles.toMutableList()
        // An index of -1 marks a played puzzle that was never an import
        if (evt.originalIndex >= 0 && next.none { it.id == evt.entry.id }) {
            next.add(evt.originalIndex.coerceIn(0, next.size), evt.entry)
            store.saveLibrary(next)
        }
        val hidden = store.loadHiddenPuzzles() - evt.entry.puzzle.id
        store.saveHiddenPuzzles(hidden)
        _uiState.update { it.copy(myPuzzles = next, hiddenPuzzles = hidden, undoDeleteEvent = null) }
    }

    fun clearUndoDeleteEvent() {
        _uiState.update { it.copy(undoDeleteEvent = null) }
    }

    fun exportPuzzleText(puzzle: SudokuPuzzle): String =
        if (puzzle.mode == GameMode.KILLER) {
            PuzzleCodec.exportKiller(puzzle)
        } else {
            PuzzleCodec.exportRegular(puzzle.givens)
        }

    fun openDailyCalendar(open: Boolean) {
        _uiState.update {
            it.copy(
                showDailyCalendar = open,
                dailyInProgressKeys = if (open) store.loadInProgressDailyKeys() else it.dailyInProgressKeys
            )
        }
    }

    fun openDailyCalendarDate(dateKey: String) {
        val st = _uiState.value
        if (dateKey < "2026-12-01" || dateKey > st.todayDateKey) return
        val parts = dateKey.split("-")
        if (parts.size != 3) return
        val y = parts[0].toIntOrNull() ?: return
        val m = parts[1].toIntOrNull() ?: return
        val d = parts[2].toIntOrNull() ?: return

        val wallEntry = st.profile.wallTiles[dateKey]
        if (wallEntry != null) {
            viewModelScope.launch {
                _uiState.update { it.copy(isGenerating = true) }
                val puzzle = withContext(Dispatchers.Default) {
                    loadOrGenerateDailyPuzzle(y, m, d, isLate = true)
                }
                timerJob?.cancel()
                undoStack.clear()
                redoStack.clear()
                val finishedState = ActiveGameState(
                    puzzle = puzzle,
                    values = puzzle.solution.clone(),
                    notes = Array(81) { 0 },
                    selectedCell = 40,
                    elapsedSeconds = wallEntry.elapsedSeconds,
                    mistakes = wallEntry.mistakes,
                    hintsUsed = 0,
                    isPaused = true,
                    isFinished = true,
                    sessionId = ++nextSessionId
                )
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        activeGame = finishedState,
                        winSummary = null,
                        activeLesson = null
                    )
                }
            }
            return
        }

        val saved = store.loadDailyGame(dateKey)
        if (saved != null && !saved.isCompleted && saved.puzzle.mode == GameMode.REGULAR) {
            openSavedGame(saved)
            return
        }
        val wasRevealed = dateKey in st.profile.revealedDailyDateKeys
        val isLate = dateKey != st.todayDateKey || wasRevealed
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true) }
            val puzzle = withContext(Dispatchers.Default) {
                loadOrGenerateDailyPuzzle(y, m, d, isLate = isLate)
            }
            _uiState.update { it.copy(isGenerating = false) }
            openNewPuzzle(puzzle)
        }
    }

    fun startDailyToday() {
        val st = _uiState.value
        val key = st.todayDateKey
        val saved = store.loadDailyGame(key)
        if (saved != null && !saved.isCompleted && saved.puzzle.mode == GameMode.REGULAR) {
            openSavedGame(saved)
            return
        }
        val wasRevealed = key in st.profile.revealedDailyDateKeys && key !in st.profile.wallTiles
        val existingPuzzle = st.todayDailyPuzzle?.takeIf { it.mode == GameMode.REGULAR }
        if (existingPuzzle != null) {
            openNewPuzzle(if (wasRevealed) existingPuzzle.copy(isLateDaily = true) else existingPuzzle)
            return
        }
        val cal = Calendar.getInstance()
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true) }
            val p = withContext(Dispatchers.Default) {
                loadOrGenerateDailyPuzzle(
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH),
                    isLate = wasRevealed
                )
            }
            _uiState.update { it.copy(todayDailyPuzzle = p, isGenerating = false) }
            openNewPuzzle(p)
        }
    }

    fun startMissedDaily(dateKey: String) {
        openDailyCalendarDate(dateKey)
    }

    fun startQuickGame(mode: GameMode, difficulty: Difficulty) {
        if (mode == GameMode.REGULAR) {
            val cached = RegularPuzzleCache.takeOrNull(difficulty)?.also { saveReadyPuzzles() }
            if (cached != null) {
                _uiState.update { it.copy(showQuickStartDialog = null) }
                warmRegularPuzzleCache(priority = difficulty)
                openNewPuzzle(cached)
                return
            }
        }
        _uiState.update { it.copy(showQuickStartDialog = null, isGenerating = true) }
        viewModelScope.launch {
            val seed = System.currentTimeMillis() xor (difficulty.ordinal * 7919L)
            val puzzle = withContext(Dispatchers.Default) {
                if (mode == GameMode.KILLER) {
                    PuzzleGenerator.generateKiller(seed, difficulty)
                } else {
                    PuzzleGenerator.generateRegular(seed, difficulty)
                }
            }
            if (mode == GameMode.REGULAR) {
                warmRegularPuzzleCache(priority = difficulty)
            }
            _uiState.update { it.copy(isGenerating = false) }
            openNewPuzzle(puzzle)
        }
    }

    fun continueSavedGame() {
        val saved = (_uiState.value.savedContinueGame ?: store.loadActiveGame())
            ?.takeIf { !it.isCompleted && !SudokuSolver.isSolved(it.values, it.puzzle.cages) }
        if (saved != null) {
            openSavedGame(saved)
        } else if (_uiState.value.todayDailyCompleted) {
            openDailyCalendarDate(_uiState.value.todayDateKey)
        } else {
            startDailyToday()
        }
    }

    fun exitGameScreen() {
        timerJob?.cancel()
        val st = _uiState.value
        val active = st.activeGame
        if (active != null && !active.isFinished && st.winSummary == null) {
            persistGameSnapshot(active, completed = false)
        }
        _uiState.update {
            it.copy(
                activeGame = null,
                winSummary = null,
                dailyInProgressKeys = if (it.showDailyCalendar) store.loadInProgressDailyKeys() else it.dailyInProgressKeys
            )
        }
    }

    fun onAppBackgrounded() {
        isInBackground = true
        val st = _uiState.value
        val active = st.activeGame ?: return
        if (active.isFinished || st.winSummary != null) return
        val status = if (isOutOfMistakes(st, active)) GameStatus.FINISHED else GameStatus.IN_PROGRESS
        persistGameSnapshot(active, completed = false, historyStatus = status, flush = true)
    }

    fun openSettingsFromGame() {
        exitGameScreen()
        _uiState.update { it.copy(activeTab = AppTab.WORKSHOP) }
    }

    fun onAppForegrounded(now: Calendar = Calendar.getInstance()) {
        isInBackground = false
        refreshToday(now)
    }

    /** Moves the home screen to the new day when the date changes while the app stays in memory. */
    fun refreshToday(now: Calendar = Calendar.getInstance()) {
        val y = now.get(Calendar.YEAR)
        val m = now.get(Calendar.MONTH) + 1
        val d = now.get(Calendar.DAY_OF_MONTH)
        val key = SeededRandom.dateKey(y, m, d)
        if (key == _uiState.value.todayDateKey) return
        val (mode, difficulty) = PuzzleGenerator.dailyPairForDate(y, m, d)
        _uiState.update {
            it.copy(
                todayDateKey = key,
                todayDailyMode = mode,
                todayDailyDifficulty = difficulty,
                todayDailyPuzzle = null,
                todayDailyProgress = 0f,
                todayDailyCompleted = false,
                todayDailyRevealed = key in it.profile.revealedDailyDateKeys && key !in it.profile.wallTiles,
                wallDateKeys = buildRecentWallDates(30)
            )
        }
        loadTodayDaily(y, m, d, key)
    }

    /** Saves or, when blank, removes the note of a puzzle. */
    fun saveNote(puzzleId: String, text: String) {
        store.saveNote(puzzleId, text)
        _uiState.update { it.copy(notes = store.loadNotes()) }
    }

    fun togglePause() {
        _uiState.update { st ->
            val g = st.activeGame ?: return@update st
            if (g.isFinished) return@update st
            st.copy(activeGame = g.copy(isPaused = !g.isPaused))
        }
    }

    fun restartCurrentGame() {
        val st = _uiState.value
        val g = st.activeGame ?: return
        val dateKey = g.puzzle.dailyDateKey
        if (g.isNoRewardReplay) {
            val replayEntry = GameHistoryEntry(
                id = g.historyId,
                puzzle = g.puzzle,
                values = g.puzzle.givens.clone(),
                notes = Array(81) { 0 },
                createdAtMillis = g.createdAtMillis,
                lastPlayedAtMillis = System.currentTimeMillis(),
                elapsedSeconds = 0L,
                mistakes = 0,
                hintsUsed = 0,
                status = GameStatus.IN_PROGRESS,
                solvedBefore = g.solvedBefore,
                isNoRewardReplay = true
            )
            openReplayFromSurprise(replayEntry)
            return
        }
        if (dateKey != null) {
            store.clearDailyGame(dateKey)
        }
        store.saveActiveGame(null)
        _uiState.update { it.copy(savedContinueGame = null) }
        val restartPuzzle = if (dateKey != null && dateKey in st.profile.wallTiles) {
            g.puzzle.copy(isLateDaily = true)
        } else {
            g.puzzle
        }
        val hintsAlreadyTaken = if (g.isFinished) 0 else g.hintsUsed
        openNewPuzzle(restartPuzzle)
        if (hintsAlreadyTaken > 0) {
            val fresh = _uiState.value.activeGame ?: return
            val carried = fresh.copy(hintsUsed = hintsAlreadyTaken)
            _uiState.update { it.copy(activeGame = carried) }
            persistGameSnapshot(carried, completed = false, historyStatus = GameStatus.IN_PROGRESS)
        }
    }

    private fun allocateHistoryId(puzzleId: String, nowMillis: Long): String {
        val existingIds = store.loadGameHistory().map { it.id }.toSet()
        return if (puzzleId !in existingIds) {
            puzzleId
        } else {
            "${puzzleId}_${nowMillis}_${++historySeq}"
        }
    }

    private fun openNewPuzzle(puzzle: SudokuPuzzle) {
        val firstEmpty = (0 until 81).firstOrNull { puzzle.givens[it] == 0 } ?: 40
        undoStack.clear()
        redoStack.clear()
        val now = System.currentTimeMillis()
        val existingUnsolved = store.loadGameHistory()
            .firstOrNull { it.puzzle.id == puzzle.id && it.status == GameStatus.UNSOLVED }
        val historyId = existingUnsolved?.id ?: allocateHistoryId(puzzle.id, now)
        val createdAt = existingUnsolved?.createdAtMillis ?: now
        val state = ActiveGameState(
            puzzle = puzzle,
            values = puzzle.givens.clone(),
            notes = Array(81) { 0 },
            selectedCell = firstEmpty,
            sessionId = ++nextSessionId,
            isFinished = false,
            historyId = historyId,
            createdAtMillis = createdAt
        )
        _uiState.update { it.copy(activeGame = state, winSummary = null, activeLesson = null) }
        persistGameSnapshot(state, completed = false, historyStatus = GameStatus.IN_PROGRESS)
        startTimer()
    }

    private fun openSavedGame(saved: SavedGame) {
        undoStack.clear()
        redoStack.clear()
        val now = System.currentTimeMillis()
        val history = store.loadGameHistory()
        val existing = history.firstOrNull {
            it.puzzle.id == saved.puzzle.id && it.status == GameStatus.IN_PROGRESS
        } ?: history.firstOrNull {
            it.puzzle.id == saved.puzzle.id && it.status == GameStatus.FINISHED
        }
        val historyId = existing?.id ?: allocateHistoryId(saved.puzzle.id, now)
        val createdAt = existing?.createdAtMillis ?: now
        val firstEmpty = (0 until 81).firstOrNull { saved.values[it] == 0 } ?: 40
        val conflicts = SudokuSolver.findConflicts(saved.values)
        val invalidCages = if (saved.puzzle.cages.isNotEmpty()) {
            KillerEngine.findInvalidCageCells(saved.values, saved.puzzle.cages)
        } else emptySet()
        val state = ActiveGameState(
            puzzle = saved.puzzle,
            values = saved.values.clone(),
            notes = saved.notes.clone(),
            selectedCell = firstEmpty,
            elapsedSeconds = saved.elapsedSeconds,
            mistakes = saved.mistakes,
            hintsUsed = saved.hintsUsed,
            conflicts = conflicts,
            invalidCageCells = invalidCages,
            sessionId = ++nextSessionId,
            isFinished = false,
            historyId = historyId,
            createdAtMillis = createdAt,
            isNoRewardReplay = saved.isNoRewardReplay || (existing?.isNoRewardReplay == true),
            solvedBefore = existing?.solvedBefore == true || existing?.status == GameStatus.SOLVED
        )
        _uiState.update { it.copy(activeGame = state, winSummary = null, activeLesson = null) }
        val status = if (isOutOfMistakes(_uiState.value, state)) GameStatus.FINISHED else GameStatus.IN_PROGRESS
        persistHistoryEntry(state, status = status)
        startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { st ->
                    val g = st.activeGame ?: return@update st
                    if (isInBackground || st.winSummary != null || g.isPaused || g.isFinished || isOutOfMistakes(st, g)) return@update st
                    val updated = g.copy(elapsedSeconds = g.elapsedSeconds + 1L)
                    st.copy(activeGame = updated)
                }
            }
        }
    }

    private fun isOutOfMistakes(st: NejmaUiState, g: ActiveGameState): Boolean =
        st.settings.limitMistakes && g.mistakes >= 3

    fun selectCell(index: Int) {
        val st = _uiState.value
        val cur = st.activeGame ?: return
        if (cur.isFinished || st.winSummary != null || isOutOfMistakes(st, cur)) return
        val s = st.settings
        feedback.lightTap(s.hapticsEnabled, sound = false)
        _uiState.update { state ->
            val g = state.activeGame ?: return@update state
            state.copy(activeGame = g.copy(selectedCell = index.coerceIn(0, 80)))
        }
    }

    fun toggleNotesMode() {
        val st = _uiState.value
        val cur = st.activeGame ?: return
        if (cur.isFinished || st.winSummary != null || isOutOfMistakes(st, cur)) return
        val s = st.settings
        feedback.lightTap(s.hapticsEnabled, s.soundEnabled)
        _uiState.update { state ->
            val g = state.activeGame ?: return@update state
            state.copy(activeGame = g.copy(notesMode = !g.notesMode))
        }
    }

    fun enterDigit(digit: Int) {
        val st = _uiState.value
        val g = st.activeGame ?: return
        if (g.isFinished || st.winSummary != null || isOutOfMistakes(st, g)) return
        val cell = g.selectedCell
        if (g.puzzle.givens[cell] != 0) return

        val s = st.settings
        if (g.notesMode) {
            pushUndo(g)
            val newNotes = g.notes.clone()
            val bit = SudokuSolver.digitBit(digit)
            newNotes[cell] = newNotes[cell] xor bit
            val (nextHint, nextHintLevel) = retainValidHint(g, g.values, newNotes)
            val updated = g.copy(
                notes = newNotes,
                activeHint = nextHint,
                hintLevel = nextHintLevel,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
            feedback.lightTap(s.hapticsEnabled, s.soundEnabled)
            _uiState.update { it.copy(activeGame = updated) }
            persistGameSnapshot(updated, completed = false)
            return
        }

        // Toggle off if tapping the exact same placed digit
        val nextVal = if (g.values[cell] == digit) 0 else digit
        pushUndo(g)
        val newValues = g.values.clone()
        val newNotes = g.notes.clone()
        val prevRowDone = isRowComplete(g.values, cell / 9)
        val prevColDone = isColComplete(g.values, cell % 9)
        val prevBoxDone = isBoxComplete(g.values, SudokuSolver.boxOf(cell))

        newValues[cell] = nextVal
        if (nextVal != 0) {
            newNotes[cell] = 0
            if (s.notesBehavior == NotesBehavior.AUTO_CLEAR) {
                val bit = SudokuSolver.digitBit(nextVal)
                for (peer in SudokuSolver.PEERS[cell]) {
                    newNotes[peer] = newNotes[peer] and bit.inv()
                }
            }
        }

        val conflicts = SudokuSolver.findConflicts(newValues)
        val invalidCages = if (g.puzzle.cages.isNotEmpty()) {
            KillerEngine.findInvalidCageCells(newValues, g.puzzle.cages)
        } else emptySet()

        val isMismatch = nextVal != 0 && nextVal != g.puzzle.solution[cell]
        val mistakes = if (isMismatch) {
            if (s.limitMistakes) (g.mistakes + 1).coerceAtMost(3) else g.mistakes + 1
        } else {
            g.mistakes
        }
        val hitMistakeLimit = s.limitMistakes && mistakes >= 3

        // Detect newly completed row, column, or box for the mosaic ripple
        val rippleCells = mutableSetOf<Int>()
        var unitLabel: String? = null
        if (!isMismatch && nextVal != 0) {
            val r = cell / 9
            val c = cell % 9
            val b = SudokuSolver.boxOf(cell)
            if (!prevRowDone && isRowComplete(newValues, r)) {
                rippleCells.addAll(SudokuSolver.ROWS[r].toList())
                unitLabel = "Row ${r + 1} complete"
            }
            if (!prevColDone && isColComplete(newValues, c)) {
                rippleCells.addAll(SudokuSolver.COLS[c].toList())
                unitLabel = if (unitLabel == null) "Column ${c + 1} complete" else "Lines complete"
            }
            if (!prevBoxDone && isBoxComplete(newValues, b)) {
                rippleCells.addAll(SudokuSolver.BOXES[b].toList())
                unitLabel = if (unitLabel == null) "Box ${b + 1} complete" else "Pattern aligned"
            }
        }

        if (isMismatch) {
            feedback.gentleError(s.hapticsEnabled, s.soundEnabled)
        } else if (rippleCells.isNotEmpty()) {
            feedback.houseComplete(s.hapticsEnabled, s.soundEnabled)
        } else {
            feedback.placeDigit(s.hapticsEnabled, s.soundEnabled)
        }

        val (nextHint, nextHintLevel) = if (hitMistakeLimit) {
            null to 0
        } else {
            retainValidHint(g, newValues, newNotes)
        }
        val updated = g.copy(
            values = newValues,
            notes = newNotes,
            mistakes = mistakes,
            conflicts = conflicts,
            invalidCageCells = invalidCages,
            gentleMismatchCell = if (isMismatch) cell else null,
            activeHint = nextHint,
            hintLevel = nextHintLevel,
            showCombosSheet = if (hitMistakeLimit) false else g.showCombosSheet,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            rippleEvent = if (rippleCells.isNotEmpty()) RippleEvent(++rippleSeq, rippleCells) else g.rippleEvent,
            lastCompletedUnitLabel = unitLabel
        )

        if (SudokuSolver.isSolved(newValues, g.puzzle.cages)) {
            finishGame(updated, GameOutcome.SOLVED)
            return
        }

        _uiState.update { it.copy(activeGame = updated) }
        persistGameSnapshot(updated, completed = false)
    }

    fun eraseSelected() {
        val st = _uiState.value
        val g = st.activeGame ?: return
        if (g.isFinished || st.winSummary != null || isOutOfMistakes(st, g)) return
        val cell = g.selectedCell
        if (g.puzzle.givens[cell] != 0) return
        if (g.values[cell] == 0 && g.notes[cell] == 0) return
        pushUndo(g)
        val newValues = g.values.clone()
        val newNotes = g.notes.clone()
        newValues[cell] = 0
        newNotes[cell] = 0
        val conflicts = SudokuSolver.findConflicts(newValues)
        val invalidCages = if (g.puzzle.cages.isNotEmpty()) {
            KillerEngine.findInvalidCageCells(newValues, g.puzzle.cages)
        } else emptySet()
        val (nextHint, nextHintLevel) = retainValidHint(g, newValues, newNotes)
        val updated = g.copy(
            values = newValues,
            notes = newNotes,
            conflicts = conflicts,
            invalidCageCells = invalidCages,
            gentleMismatchCell = null,
            activeHint = nextHint,
            hintLevel = nextHintLevel,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty()
        )
        feedback.lightTap(_uiState.value.settings.hapticsEnabled, _uiState.value.settings.soundEnabled)
        _uiState.update { it.copy(activeGame = updated) }
        persistGameSnapshot(updated, completed = false)
    }

    fun undo() {
        val st = _uiState.value
        val g = st.activeGame ?: return
        if (g.isFinished || st.winSummary != null || isOutOfMistakes(st, g)) return
        if (undoStack.isEmpty()) return
        redoStack.addLast(MoveSnapshot(g.values.clone(), g.notes.clone()))
        val prev = undoStack.removeLast()
        applySnapshot(g, prev)
    }

    fun redo() {
        val st = _uiState.value
        val g = st.activeGame ?: return
        if (g.isFinished || st.winSummary != null || isOutOfMistakes(st, g)) return
        if (redoStack.isEmpty()) return
        undoStack.addLast(MoveSnapshot(g.values.clone(), g.notes.clone()))
        val next = redoStack.removeLast()
        applySnapshot(g, next)
    }

    private fun applySnapshot(g: ActiveGameState, snap: MoveSnapshot) {
        val conflicts = SudokuSolver.findConflicts(snap.values)
        val invalidCages = if (g.puzzle.cages.isNotEmpty()) {
            KillerEngine.findInvalidCageCells(snap.values, g.puzzle.cages)
        } else emptySet()
        val (nextHint, nextHintLevel) = retainValidHint(g, snap.values, snap.notes)
        val updated = g.copy(
            values = snap.values,
            notes = snap.notes,
            conflicts = conflicts,
            invalidCageCells = invalidCages,
            gentleMismatchCell = null,
            activeHint = nextHint,
            hintLevel = nextHintLevel,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty()
        )
        feedback.lightTap(_uiState.value.settings.hapticsEnabled, _uiState.value.settings.soundEnabled)
        _uiState.update { it.copy(activeGame = updated) }
        persistGameSnapshot(updated, completed = false)
    }

    private fun pushUndo(g: ActiveGameState) {
        undoStack.addLast(MoveSnapshot(g.values.clone(), g.notes.clone()))
        if (undoStack.size > 60) undoStack.removeFirst()
        redoStack.clear()
    }

    private fun retainValidHint(
        g: ActiveGameState,
        values: IntArray,
        notes: Array<Int>
    ): Pair<HintStep?, Int> {
        val hint = g.activeHint ?: return null to 0
        val (cand, usesEngine) = TechniqueDetector.resolveCandidates(values, notes, g.puzzle.cages, g.puzzle.solution)
        val stillValid = hint.usesEngineCandidates == usesEngine && hint.hasEffect(values, cand)
        return if (stillValid) hint to g.hintLevel else null to 0
    }

    fun requestHint() {
        val st = _uiState.value
        val g = st.activeGame ?: return
        if (g.isFinished || st.winSummary != null || isOutOfMistakes(st, g) || !st.settings.allowHints) return
        val (currentCand, usesEngine) = TechniqueDetector.resolveCandidates(g.values, g.notes, g.puzzle.cages, g.puzzle.solution)
        val hasWrongEntry = (0 until 81).any { g.values[it] != 0 && g.values[it] != g.puzzle.solution[it] }
        val reusableHint = g.activeHint?.takeIf {
            !hasWrongEntry && it.usesEngineCandidates == usesEngine && it.hasEffect(g.values, currentCand)
        }
        val hint = reusableHint ?: (if (hasWrongEntry) null else TechniqueDetector.findNextHint(
            grid = g.values,
            cages = g.puzzle.cages,
            candidatesOverride = currentCand,
            usesEngineCandidates = usesEngine
        )) ?: run {
            // Point out a mistaken entry using the solution
            val wrongIdx = (0 until 81).firstOrNull { g.values[it] != 0 && g.values[it] != g.puzzle.solution[it] }
                ?: return
            val solDigit = g.puzzle.solution[wrongIdx]
            HintStep(
                technique = com.nejma.sudoku.engine.Technique.NAKED_SINGLE,
                level1Nudge = "One placed tile doesn't quite match the pattern.",
                level2Guidance = "Gentle check: Revisit Row ${wrongIdx / 9 + 1}, Column ${wrongIdx % 9 + 1}.",
                level3Explanation = "Cell R${wrongIdx / 9 + 1}C${wrongIdx % 9 + 1} should be $solDigit.",
                primaryCells = listOf(wrongIdx),
                placementCell = wrongIdx,
                placementDigit = solDigit,
                placements = mapOf(wrongIdx to solDigit),
                usesEngineCandidates = usesEngine
            ).takeIf { it.hasEffect(g.values, currentCand) } ?: return
        }

        val nextLevel = if (reusableHint != null && g.hintLevel in 1..2) g.hintLevel + 1 else 1
        val isNewStep = hint.stepKey !in g.countedHintStepKeys
        val nextCounted = if (isNewStep) g.countedHintStepKeys + hint.stepKey else g.countedHintStepKeys
        val usedInc = if (isNewStep) 1 else 0
        val newProfile = if (usedInc > 0) st.profile.copy(hintsUsedTotal = st.profile.hintsUsedTotal + 1) else st.profile
        if (usedInc > 0) store.saveProfile(newProfile)
        val updatedGame = g.copy(
            activeHint = hint,
            hintLevel = nextLevel,
            countedHintStepKeys = nextCounted,
            hintsUsed = g.hintsUsed + usedInc,
            selectedCell = hint.primaryCells.firstOrNull() ?: g.selectedCell
        )
        _uiState.update {
            it.copy(
                profile = newProfile,
                activeGame = updatedGame
            )
        }
        if (usedInc > 0) {
            persistGameSnapshot(updatedGame, completed = false)
        }
    }

    fun setHintLevel(level: Int) {
        _uiState.update { st ->
            val g = st.activeGame ?: return@update st
            if (g.activeHint == null || isOutOfMistakes(st, g) || !st.settings.allowHints) return@update st
            st.copy(activeGame = g.copy(hintLevel = level))
        }
    }

    fun dismissHint() {
        _uiState.update { st ->
            val g = st.activeGame ?: return@update st
            st.copy(activeGame = g.copy(hintLevel = 0))
        }
    }

    fun applyHintMove() {
        val st = _uiState.value
        val g = st.activeGame ?: return
        if (g.isFinished || st.winSummary != null || isOutOfMistakes(st, g) || !st.settings.allowHints) return
        val hint = g.activeHint ?: return
        val s = st.settings

        val newValues = g.values.clone()
        val newNotes = g.notes.clone()
        val hadPlayerNotes = TechniqueDetector.hasAnyPlayerNotes(newValues, newNotes)

        // Check whether this step still changes the grid/candidates
        val (checkCand, _) = TechniqueDetector.resolveCandidates(newValues, newNotes, g.puzzle.cages, g.puzzle.solution)
        if (!hint.hasEffect(newValues, checkCand)) {
            _uiState.update { it.copy(activeGame = g.copy(hintLevel = 0, activeHint = null)) }
            return
        }

        pushUndo(g)

        // If player has not filled any notes and step needs candidates for removals, fill them first.
        if (!hadPlayerNotes && hint.usesEngineCandidates && hint.eliminations.isNotEmpty()) {
            val engineCandidates = SudokuSolver.computeCandidates(newValues, g.puzzle.cages)
            for (i in 0 until 81) {
                if (newValues[i] == 0) {
                    newNotes[i] = engineCandidates[i]
                }
            }
        }

        // A removal needs a usable note to act on: rebuild notes that are empty or miss the answer.
        if (hint.eliminations.isNotEmpty()) {
            val engine = SudokuSolver.computeCandidates(newValues, g.puzzle.cages)
            for (cell in hint.eliminations.keys) {
                if (cell in 0..80 && newValues[cell] == 0 &&
                    (newNotes[cell] and SudokuSolver.digitBit(g.puzzle.solution[cell])) == 0
                ) {
                    newNotes[cell] = engine[cell]
                }
            }
        }

        // Apply all candidate removals
        hint.eliminations.forEach { (cell, digits) ->
            if (cell in 0..80 && newValues[cell] == 0) {
                digits.forEach { d ->
                    if (d in 1..9) {
                        newNotes[cell] = newNotes[cell] and SudokuSolver.digitBit(d).inv()
                    }
                }
            }
        }

        // Apply all placements
        val rippleCells = mutableSetOf<Int>()
        var unitLabel: String? = null
        var lastPlacedCell: Int? = null
        hint.placements.forEach { (cell, digit) ->
            if (cell in 0..80 && digit in 1..9 && g.puzzle.givens[cell] == 0) {
                val r = cell / 9
                val c = cell % 9
                val b = SudokuSolver.boxOf(cell)
                val prevRowDone = isRowComplete(newValues, r)
                val prevColDone = isColComplete(newValues, c)
                val prevBoxDone = isBoxComplete(newValues, b)

                newValues[cell] = digit
                newNotes[cell] = 0
                lastPlacedCell = cell
                if (s.notesBehavior == NotesBehavior.AUTO_CLEAR) {
                    val bit = SudokuSolver.digitBit(digit)
                    for (peer in SudokuSolver.PEERS[cell]) {
                        newNotes[peer] = newNotes[peer] and bit.inv()
                    }
                }
                if (digit == g.puzzle.solution[cell]) {
                    if (!prevRowDone && isRowComplete(newValues, r)) {
                        rippleCells.addAll(SudokuSolver.ROWS[r].toList())
                        unitLabel = "Row ${r + 1} complete"
                    }
                    if (!prevColDone && isColComplete(newValues, c)) {
                        rippleCells.addAll(SudokuSolver.COLS[c].toList())
                        unitLabel = if (unitLabel == null) "Column ${c + 1} complete" else "Lines complete"
                    }
                    if (!prevBoxDone && isBoxComplete(newValues, b)) {
                        rippleCells.addAll(SudokuSolver.BOXES[b].toList())
                        unitLabel = if (unitLabel == null) "Box ${b + 1} complete" else "Pattern aligned"
                    }
                }
            }
        }

        val conflicts = SudokuSolver.findConflicts(newValues)
        val invalidCages = if (g.puzzle.cages.isNotEmpty()) {
            KillerEngine.findInvalidCageCells(newValues, g.puzzle.cages)
        } else emptySet()

        if (rippleCells.isNotEmpty()) {
            feedback.houseComplete(s.hapticsEnabled, s.soundEnabled)
        } else if (lastPlacedCell != null) {
            feedback.placeDigit(s.hapticsEnabled, s.soundEnabled)
        } else {
            feedback.lightTap(s.hapticsEnabled, s.soundEnabled)
        }

        val updated = g.copy(
            values = newValues,
            notes = newNotes,
            selectedCell = lastPlacedCell ?: hint.primaryCells.firstOrNull() ?: g.selectedCell,
            notesMode = if (hint.placements.isNotEmpty()) false else g.notesMode,
            conflicts = conflicts,
            invalidCageCells = invalidCages,
            gentleMismatchCell = null,
            activeHint = null,
            hintLevel = 0,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            rippleEvent = if (rippleCells.isNotEmpty()) RippleEvent(++rippleSeq, rippleCells) else g.rippleEvent,
            lastCompletedUnitLabel = unitLabel
        )

        if (SudokuSolver.isSolved(newValues, g.puzzle.cages)) {
            finishGame(updated, GameOutcome.SOLVED)
            return
        }

        _uiState.update { it.copy(activeGame = updated) }
        persistGameSnapshot(updated, completed = false)
    }

    fun toggleCombosSheet(open: Boolean) {
        val st = _uiState.value
        val g = st.activeGame ?: return
        var profile = st.profile
        if (open) {
            profile = profile.copy(killerCombosOpened = profile.killerCombosOpened + 1)
            val newly = NejmaAchievements.evaluateNewUnlocks(profile)
            if (newly.isNotEmpty()) {
                val bonus = newly.sumOf { it.rewardPoints }
                profile = profile.copy(
                    points = profile.points + bonus,
                    lifetimePoints = profile.lifetimePoints + bonus,
                    unlockedAchievementIds = profile.unlockedAchievementIds + newly.map { it.id }
                )
            }
            profile = withUpdatedWallTileCount(profile)
            store.saveProfile(profile)
        }
        _uiState.update { it.copy(profile = profile, activeGame = g.copy(showCombosSheet = open)) }
    }

    fun selectedCage(): KillerCage? {
        val g = _uiState.value.activeGame ?: return null
        return KillerEngine.cageAt(g.puzzle.cages, g.selectedCell)
    }

    fun autoFillAllNotes() {
        val st = _uiState.value
        val g = st.activeGame ?: return
        if (g.isFinished || st.winSummary != null || isOutOfMistakes(st, g)) return
        pushUndo(g)
        val newNotes = when (_uiState.value.settings.fillCandidatesMode) {
            FillCandidatesMode.POSSIBLE_ONLY -> {
                val cands = SudokuSolver.computeCandidates(g.values, g.puzzle.cages)
                Array(81) { if (g.values[it] == 0) cands[it] else 0 }
            }
            FillCandidatesMode.ALL_1_TO_9 -> {
                Array(81) { if (g.values[it] == 0) SudokuSolver.FULL_MASK else 0 }
            }
        }
        val (nextHint, nextHintLevel) = retainValidHint(g, g.values, newNotes)
        val updated = g.copy(
            notes = newNotes,
            activeHint = nextHint,
            hintLevel = nextHintLevel,
            canUndo = true,
            canRedo = false
        )
        feedback.lightTap(_uiState.value.settings.hapticsEnabled, _uiState.value.settings.soundEnabled)
        _uiState.update { it.copy(activeGame = updated) }
        persistGameSnapshot(updated, completed = false)
    }

    fun revealCurrentGame() {
        val st = _uiState.value
        val g = st.activeGame ?: return
        if (g.isFinished || st.winSummary != null || isOutOfMistakes(st, g)) return
        val updated = g.copy(
            values = g.puzzle.solution.clone(),
            notes = Array(81) { 0 },
            conflicts = emptySet(),
            invalidCageCells = emptySet(),
            gentleMismatchCell = null,
            activeHint = null,
            hintLevel = 0,
            showCombosSheet = false
        )
        finishGame(updated, GameOutcome.REVEALED)
    }

    /**
     * The difference between a clean solve's value and what this puzzle has paid so far.
     * Zero unless this solve is clean, an earlier one was not, and the solution was never revealed.
     * Once paid, the total equals the clean value, so it can't be collected twice.
     */
    private fun cleanRedemptionPoints(game: ActiveGameState): Int {
        if (game.mistakes > 0 || game.hintsUsed > 0) return 0
        val p = game.puzzle
        val samePuzzleIds = store.loadGameHistory()
            .filter { it.puzzle.mode == p.mode && it.puzzle.givens.contentEquals(p.givens) }
            .mapTo(HashSet()) { it.puzzle.id }
        samePuzzleIds.add(p.id)
        val earlier = store.loadGameResults().filter { it.puzzleId in samePuzzleIds }
        if (earlier.none { it.outcome == GameOutcome.SOLVED }) return 0
        if (earlier.any { it.outcome == GameOutcome.REVEALED }) return 0
        val cleanValue = NejmaProgressionConstants.calculateSolvePoints(
            difficulty = if (p.isUnrated) Difficulty.EASY else p.difficulty,
            hintsUsed = 0,
            mistakes = 0,
            isDaily = false,
            isReplayOrPastDaily = false,
            outcome = GameOutcome.SOLVED
        )
        return (cleanValue - earlier.sumOf { it.pointsEarned }).coerceAtLeast(0)
    }

    fun finishGame(game: ActiveGameState, outcome: GameOutcome) {
        val st = _uiState.value
        if (game.isFinished || game.sessionId in finishedSessionIds || st.winSummary != null) {
            return
        }
        finishedSessionIds.add(game.sessionId)
        timerJob?.cancel()

        val finishedGame = game.copy(isFinished = true, isPaused = true)
        val p = finishedGame.puzzle
        val isDaily = p.dailyDateKey != null
        val wasRevealed = isDaily && p.dailyDateKey != null && p.dailyDateKey in st.profile.revealedDailyDateKeys
        val isLate = p.isLateDaily || wasRevealed
        var earned = 0
        var prof = st.profile
        var newlyUnlocked: List<AchievementDef> = emptyList()
        var updatedLib = st.myPuzzles

        val noRewardReplay = finishedGame.isNoRewardReplay

        if (outcome == GameOutcome.SOLVED) {
            feedback.winChime(st.settings.hapticsEnabled, st.settings.soundEnabled)

            if (!noRewardReplay) {
                val newWall = prof.wallTiles.toMutableMap()
                var newRevealed = prof.revealedDailyDateKeys
                var streak = prof.currentStreak
                var bestStreak = prof.bestStreak
                var lastDaily = prof.lastDailyDateKey
                val alreadyInWall = isDaily && p.dailyDateKey != null && p.dailyDateKey in newWall
                val isReplayOrPastDaily = p.isLateDaily || wasRevealed || alreadyInWall

                val alreadySolvedBefore = alreadyInWall ||
                    finishedGame.solvedBefore ||
                    store.loadGameResults().any { it.puzzleId == p.id } ||
                    store.loadGameHistory().any {
                        it.id != finishedGame.historyId &&
                            (it.status == GameStatus.SOLVED || it.solvedBefore ||
                                // FINISHED with a full correct board means Solve revealed it
                                (it.status == GameStatus.FINISHED && SudokuSolver.isSolved(it.values, it.puzzle.cages))) &&
                            it.puzzle.mode == p.mode &&
                            it.puzzle.givens.contentEquals(p.givens)
                    }

                earned = if (alreadySolvedBefore) {
                    0
                } else {
                    NejmaProgressionConstants.calculateSolvePoints(
                        difficulty = if (p.isUnrated) Difficulty.EASY else p.difficulty,
                        hintsUsed = finishedGame.hintsUsed,
                        mistakes = finishedGame.mistakes,
                        isDaily = isDaily,
                        isReplayOrPastDaily = isReplayOrPastDaily,
                        outcome = outcome
                    ).let {
                        // Only possible with the mistake limit off, where guessing is free
                        if (finishedGame.mistakes > NejmaProgressionConstants.MAX_UNPENALISED_MISTAKES) it / 2 else it
                    }
                }

                if (isDaily && p.dailyDateKey != null) {
                    newRevealed = newRevealed - p.dailyDateKey
                    if (!alreadyInWall) {
                        newWall[p.dailyDateKey] = WallTileEntry(
                            dateKey = p.dailyDateKey,
                            mode = p.mode,
                            isLate = isLate,
                            elapsedSeconds = finishedGame.elapsedSeconds,
                            pointsEarned = earned,
                            mistakes = finishedGame.mistakes
                        )
                        if (!isLate) {
                            streak = if (lastDaily == null) 1 else if (isYesterday(lastDaily, p.dailyDateKey)) streak + 1 else 1
                            bestStreak = maxOf(bestStreak, streak)
                            lastDaily = p.dailyDateKey
                        }
                    }
                }

                val isLegendary = !p.isUnrated && p.difficulty == Difficulty.LEGENDARY
                prof = prof.copy(
                    points = prof.points + earned,
                    lifetimePoints = prof.lifetimePoints + earned,
                    totalSolved = prof.totalSolved + 1,
                    regularSolved = prof.regularSolved + if (p.mode == GameMode.REGULAR) 1 else 0,
                    killerSolved = prof.killerSolved + if (p.mode == GameMode.KILLER) 1 else 0,
                    legendarySolved = prof.legendarySolved + if (isLegendary) 1 else 0,
                    legendaryNoHintSolved = prof.legendaryNoHintSolved + if (isLegendary && finishedGame.hintsUsed == 0) 1 else 0,
                    perfectSolved = prof.perfectSolved + if (finishedGame.mistakes == 0) 1 else 0,
                    noHintSolved = prof.noHintSolved + if (finishedGame.hintsUsed == 0) 1 else 0,
                    fastSolvedCount = prof.fastSolvedCount + if (finishedGame.elapsedSeconds <= NejmaProgressionConstants.FAST_SOLVE_MAX_SECONDS) 1 else 0,
                    currentStreak = streak,
                    bestStreak = bestStreak,
                    lastDailyDateKey = lastDaily,
                    wallTiles = newWall,
                    revealedDailyDateKeys = newRevealed,
                    bestRegularSeconds = if (p.mode == GameMode.REGULAR) minOrNull(prof.bestRegularSeconds, finishedGame.elapsedSeconds) else prof.bestRegularSeconds,
                    bestKillerSeconds = if (p.mode == GameMode.KILLER) minOrNull(prof.bestKillerSeconds, finishedGame.elapsedSeconds) else prof.bestKillerSeconds
                )

                newlyUnlocked = NejmaAchievements.evaluateNewUnlocks(prof)
                if (newlyUnlocked.isNotEmpty()) {
                    val bonus = newlyUnlocked.sumOf { it.rewardPoints }
                    prof = prof.copy(
                        points = prof.points + bonus,
                        lifetimePoints = prof.lifetimePoints + bonus,
                        unlockedAchievementIds = prof.unlockedAchievementIds + newlyUnlocked.map { it.id }
                    )
                }
                prof = withUpdatedWallTileCount(prof)
                store.saveProfile(prof)
            } else {
                earned = 0
            }

            // A first clean solve (no hint, no mistake) of an already solved puzzle pays the rest, once
            val redeemed = cleanRedemptionPoints(finishedGame)
            if (redeemed > 0) {
                earned = redeemed
                prof = withUpdatedWallTileCount(
                    prof.copy(points = prof.points + redeemed, lifetimePoints = prof.lifetimePoints + redeemed)
                )
                store.saveProfile(prof)
            }

            // Update best time if this puzzle belongs to My Puzzles library
            val libMatchIdx = updatedLib.indexOfFirst { it.puzzle.id == p.id }
            if (libMatchIdx != -1) {
                val cur = updatedLib[libMatchIdx]
                val best = minOrNull(cur.bestTimeSeconds, finishedGame.elapsedSeconds)
                updatedLib = updatedLib.toMutableList().apply { set(libMatchIdx, cur.copy(bestTimeSeconds = best)) }
                store.saveLibrary(updatedLib)
            }
        } else if (!noRewardReplay && isDaily && p.dailyDateKey != null && p.dailyDateKey !in prof.wallTiles) {
            prof = prof.copy(revealedDailyDateKeys = prof.revealedDailyDateKeys + p.dailyDateKey)
            store.saveProfile(prof)
        }

        // Save result (time, mistakes, hints, points)
        store.saveGameResult(
            GameResult(
                puzzleId = p.id,
                mode = p.mode,
                outcome = outcome,
                elapsedSeconds = finishedGame.elapsedSeconds,
                mistakes = finishedGame.mistakes,
                hintsUsed = finishedGame.hintsUsed,
                pointsEarned = earned,
                finishedAtMillis = System.currentTimeMillis()
            )
        )
        _uiState.update { it.copy(gameResults = store.loadGameResults()) }

        // Persist terminal status in game history (SOLVED by player, FINISHED via Solve)
        val terminalStatus = if (outcome == GameOutcome.SOLVED) GameStatus.SOLVED else GameStatus.FINISHED
        val matchedBestTime = updatedLib.firstOrNull { it.puzzle.id == p.id }?.bestTimeSeconds
        persistHistoryEntry(
            g = finishedGame,
            status = terminalStatus,
            bestTimeSeconds = matchedBestTime
        )

        // Remove game from "in progress"; a revealed Daily stays not completed
        if (outcome == GameOutcome.REVEALED && isDaily && p.dailyDateKey != null) {
            if (p.dailyDateKey !in prof.wallTiles) {
                store.clearDailyGame(p.dailyDateKey)
            }
            persistHistoryEntry(finishedGame, status = GameStatus.FINISHED, flush = false)
            store.saveActiveGame(null)
        } else {
            persistGameSnapshot(finishedGame, completed = true, historyStatus = terminalStatus)
            store.saveActiveGame(null)
        }

        val history = store.loadGameHistory()
        val remaining = history.filterNot {
            it.id != finishedGame.historyId && it.puzzle.id == p.id && it.status == GameStatus.IN_PROGRESS
        }
        if (remaining.size != history.size) store.saveGameHistory(remaining)
        _uiState.update { it.copy(gameHistory = remaining) }

        val summary = WinSummary(
            puzzle = p,
            elapsedSeconds = finishedGame.elapsedSeconds,
            mistakes = finishedGame.mistakes,
            hintsUsed = finishedGame.hintsUsed,
            pointsEarned = earned,
            isDaily = isDaily,
            isLateDaily = isLate,
            newAchievements = newlyUnlocked,
            outcome = outcome
        )
        val isToday = p.dailyDateKey == st.todayDateKey
        _uiState.update {
            it.copy(
                activeGame = finishedGame,
                profile = prof,
                myPuzzles = updatedLib,
                winSummary = summary,
                savedContinueGame = null,
                todayDailyCompleted = it.todayDailyCompleted || (outcome == GameOutcome.SOLVED && isToday),
                todayDailyRevealed = if (isToday) {
                    outcome == GameOutcome.REVEALED && p.dailyDateKey !in prof.wallTiles
                } else {
                    it.todayDailyRevealed
                },
                todayDailyProgress = if (isToday) {
                    if (outcome == GameOutcome.SOLVED) 1f else 0f
                } else {
                    it.todayDailyProgress
                },
                dailyInProgressKeys = if (it.showDailyCalendar) store.loadInProgressDailyKeys() else it.dailyInProgressKeys
            )
        }
    }

    private fun persistHistoryEntry(
        g: ActiveGameState,
        status: GameStatus,
        bestTimeSeconds: Long? = null,
        flush: Boolean = false
    ) {
        if (g.historyId.isEmpty()) return
        val now = System.currentTimeMillis()
        val created = if (g.createdAtMillis > 0L) g.createdAtMillis else now
        store.upsertGameHistory(
            GameHistoryEntry(
                id = g.historyId,
                puzzle = g.puzzle,
                values = g.values.clone(),
                notes = g.notes.clone(),
                createdAtMillis = created,
                lastPlayedAtMillis = now,
                elapsedSeconds = g.elapsedSeconds,
                mistakes = g.mistakes,
                hintsUsed = g.hintsUsed,
                status = status,
                bestTimeSeconds = bestTimeSeconds,
                solvedBefore = g.solvedBefore || status == GameStatus.SOLVED,
                isNoRewardReplay = g.isNoRewardReplay
            ),
            flush = flush
        )
    }

    private fun persistGameSnapshot(
        g: ActiveGameState,
        completed: Boolean,
        historyStatus: GameStatus? = null,
        flush: Boolean = false
    ) {
        val snap = SavedGame(
            puzzle = g.puzzle,
            values = g.values.clone(),
            notes = g.notes.clone(),
            elapsedSeconds = g.elapsedSeconds,
            mistakes = g.mistakes,
            hintsUsed = g.hintsUsed,
            isCompleted = completed,
            isNoRewardReplay = g.isNoRewardReplay
        )
        if (g.puzzle.dailyDateKey != null && !g.isNoRewardReplay) {
            store.saveDailyGame(g.puzzle.dailyDateKey, snap)
        }
        val lost = isOutOfMistakes(_uiState.value, g)
        if (!completed && !lost) {
            store.saveActiveGame(snap)
        } else {
            store.saveActiveGame(null)
        }
        val resolvedStatus = historyStatus ?: when {
            completed -> GameStatus.SOLVED
            isOutOfMistakes(_uiState.value, g) -> GameStatus.FINISHED
            else -> GameStatus.IN_PROGRESS
        }
        persistHistoryEntry(g, status = resolvedStatus, flush = flush)
        // Playing a deleted puzzle again (a daily from the calendar) brings it back to the list
        if (g.puzzle.id in _uiState.value.hiddenPuzzles) {
            val hidden = store.loadHiddenPuzzles() - g.puzzle.id
            store.saveHiddenPuzzles(hidden)
            _uiState.update { it.copy(hiddenPuzzles = hidden) }
        }
        val updatedHistory = store.loadGameHistory()
        _uiState.update { st ->
            st.copy(
                savedContinueGame = if (completed || lost) null else snap,
                gameHistory = updatedHistory,
                todayDailyProgress = if (g.puzzle.dailyDateKey == st.todayDateKey) snap.progressFraction else st.todayDailyProgress
            )
        }
    }

    // Academy actions
    fun openLesson(lesson: AcademyLesson?) {
        _uiState.update { it.copy(activeLesson = lesson) }
    }

    fun updateLessonState(lesson: AcademyLesson, targetState: LessonMasteryState) {
        val st = _uiState.value
        var prof = st.profile
        val current = prof.lessonStates[lesson.id] ?: LessonMasteryState.NONE
        if (targetState.rank <= current.rank) return

        val nextStates = prof.lessonStates.toMutableMap().apply { put(lesson.id, targetState) }
        val newlyMastered = targetState == LessonMasteryState.MASTERED
        val alreadyRewarded = lesson.id in prof.rewardedLessonIds
        val awardPts = if (newlyMastered && !alreadyRewarded) lesson.rewardPoints else 0

        prof = prof.copy(
            points = prof.points + awardPts,
            lifetimePoints = prof.lifetimePoints + awardPts,
            lessonStates = nextStates,
            completedLessonIds = if (newlyMastered) prof.completedLessonIds + lesson.id else prof.completedLessonIds,
            rewardedLessonIds = if (newlyMastered) prof.rewardedLessonIds + lesson.id else prof.rewardedLessonIds
        )
        if (newlyMastered) {
            val newly = NejmaAchievements.evaluateNewUnlocks(prof)
            if (newly.isNotEmpty()) {
                val bonus = newly.sumOf { it.rewardPoints }
                prof = prof.copy(
                    points = prof.points + bonus,
                    lifetimePoints = prof.lifetimePoints + bonus,
                    unlockedAchievementIds = prof.unlockedAchievementIds + newly.map { it.id }
                )
            }
            feedback.houseComplete(st.settings.hapticsEnabled, st.settings.soundEnabled)
        } else {
            feedback.placeDigit(st.settings.hapticsEnabled, st.settings.soundEnabled)
        }
        prof = withUpdatedWallTileCount(prof)
        store.saveProfile(prof)
        val banner = if (awardPts > 0) {
            "Mastered ${lesson.title} (+$awardPts pts)"
        } else if (newlyMastered) {
            "Mastered ${lesson.title}"
        } else null
        _uiState.update { it.copy(profile = prof, statusBanner = banner ?: it.statusBanner) }
    }

    fun retakeLesson(lesson: AcademyLesson) {
        val st = _uiState.value
        val nextStates = st.profile.lessonStates.toMutableMap().apply { remove(lesson.id) }
        val prof = st.profile.copy(
            lessonStates = nextStates,
            completedLessonIds = st.profile.completedLessonIds - lesson.id
        )
        store.saveProfile(prof)
        _uiState.update { it.copy(profile = prof, statusBanner = "Reset ${lesson.title}") }
    }

    fun resetWholeAcademyRoute() {
        val st = _uiState.value
        // Regular lessons only: the Killer track has its own reset.
        val killerIds = AcademyLessons.KILLER_TRACK.map { it.id }.toSet()
        val prof = st.profile.copy(
            lessonStates = st.profile.lessonStates.filterKeys { it in killerIds },
            completedLessonIds = st.profile.completedLessonIds.intersect(killerIds)
        )
        store.saveProfile(prof)
        _uiState.update {
            it.copy(
                profile = prof,
                activeLesson = null,
                statusBanner = "Regular route reset"
            )
        }
    }

    fun resetKillerTrack() {
        val st = _uiState.value
        val killerIds = AcademyLessons.KILLER_TRACK.map { it.id }.toSet()
        val nextStates = st.profile.lessonStates.filterKeys { it !in killerIds }
        val nextCompleted = st.profile.completedLessonIds - killerIds
        val nextActive = st.activeLesson?.takeIf { it.id !in killerIds }
        val prof = st.profile.copy(
            lessonStates = nextStates,
            completedLessonIds = nextCompleted
        )
        store.saveProfile(prof)
        _uiState.update {
            it.copy(
                profile = prof,
                activeLesson = nextActive,
                statusBanner = "Killer path reset"
            )
        }
    }

    fun completeLesson(lesson: AcademyLesson) {
        updateLessonState(lesson, LessonMasteryState.MASTERED)
        _uiState.update { it.copy(activeLesson = null) }
    }

    // Prize unlocks on Wall
    fun selectOrBuyThemePrize(prize: ThemePrizeId) {
        val st = _uiState.value
        var prof = st.profile
        if (prize !in prof.unlockedThemeIds) {
            if (prof.points < prize.cost) {
                _uiState.update { it.copy(statusBanner = "Need ${prize.cost - prof.points} more points to unlock ${prize.title}.") }
                return
            }
            prof = prof.copy(
                points = prof.points - prize.cost,
                unlockedThemeIds = prof.unlockedThemeIds + prize
            )
            store.saveProfile(prof)
        }
        val nextSettings = st.settings.copy(activePrizeTheme = prize)
        store.saveSettings(nextSettings)
        _uiState.update { it.copy(profile = prof, settings = nextSettings, statusBanner = "Theme set to ${prize.title}") }
    }

    fun selectOrBuyTileStyle(style: TileStyleId) {
        val st = _uiState.value
        var prof = st.profile
        if (style !in prof.unlockedTileStyleIds) {
            if (prof.points < style.cost) {
                _uiState.update { it.copy(statusBanner = "Need ${style.cost - prof.points} more points to unlock ${style.title}.") }
                return
            }
            prof = prof.copy(
                points = prof.points - style.cost,
                unlockedTileStyleIds = prof.unlockedTileStyleIds + style
            )
            store.saveProfile(prof)
        }
        val nextSettings = st.settings.copy(activeTileStyle = style)
        store.saveSettings(nextSettings)
        _uiState.update { it.copy(profile = prof, settings = nextSettings, statusBanner = "Tile style set to ${style.title}") }
    }

    // Settings toggles
    fun updateSettings(transform: (NejmaSettings) -> NejmaSettings) {
        val next = transform(_uiState.value.settings)
        store.saveSettings(next)
        _uiState.update { st ->
            val g = st.activeGame
            val updatedGame = when {
                g == null -> null
                next.limitMistakes && g.mistakes >= 3 -> g.copy(activeHint = null, hintLevel = 0, showCombosSheet = false)
                !next.allowHints && (g.activeHint != null || g.hintLevel > 0) -> g.copy(activeHint = null, hintLevel = 0)
                else -> g
            }
            st.copy(settings = next, activeGame = updatedGame)
        }
    }

    // Data backup, restore, and full reset
    fun buildBackupJson(): String = store.exportBackupJson()

    fun onBackupSaved() {
        _uiState.update { it.copy(statusBanner = "Backup saved") }
    }

    fun onBackupFailed() {
        _uiState.update { it.copy(statusBanner = "Backup failed") }
    }

    fun restoreBackupJson(raw: String) {
        val ok = store.restoreBackupJson(raw)
        if (!ok) {
            _uiState.update { it.copy(statusBanner = "Invalid backup file") }
            return
        }
        timerJob?.cancel()
        undoStack.clear()
        redoStack.clear()
        finishedSessionIds.clear()
        val settings = store.loadSettings()
        val profile = store.loadProfile()
        val library = store.loadLibrary()
        val migratedHistory = store.migrateGameHistoryIfNeeded(
            library = library,
            savedActive = null,
            limitMistakes = settings.limitMistakes
        )
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val todayKey = SeededRandom.dateKey(y, m, d)
        val (todayMode, todayDiff) = PuzzleGenerator.dailyPairForDate(y, m, d)
        _uiState.update {
            it.copy(
                settings = settings,
                profile = profile,
                notes = store.loadNotes(),
                hiddenPuzzles = store.loadHiddenPuzzles(),
                gameResults = store.loadGameResults(),
                myPuzzles = library,
                gameHistory = migratedHistory,
                todayDateKey = todayKey,
                todayDailyMode = todayMode,
                todayDailyDifficulty = todayDiff,
                todayDailyRevealed = todayKey in profile.revealedDailyDateKeys && todayKey !in profile.wallTiles,
                todayDailyCompleted = todayKey in profile.wallTiles,
                todayDailyProgress = if (todayKey in profile.wallTiles) 1f else 0f,
                savedContinueGame = null,
                activeGame = null,
                activeLesson = null,
                winSummary = null,
                statusBanner = "Backup restored"
            )
        }
        loadTodayDaily(y, m, d, todayKey)
    }

    fun resetEverything() {
        timerJob?.cancel()
        undoStack.clear()
        redoStack.clear()
        finishedSessionIds.clear()
        store.resetAll()
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val todayKey = SeededRandom.dateKey(y, m, d)
        val (todayMode, todayDiff) = PuzzleGenerator.dailyPairForDate(y, m, d)
        val wallDays = buildRecentWallDates(30)
        _uiState.value = NejmaUiState(
            activeTab = AppTab.COURTYARD,
            settings = NejmaSettings(),
            profile = NejmaProfile(),
            todayDateKey = todayKey,
            todayDailyMode = todayMode,
            todayDailyDifficulty = todayDiff,
            systemReducedMotion = feedback.isSystemReducedMotion(),
            wallDateKeys = wallDays
        )
        loadTodayDaily(y, m, d, todayKey)
    }

    // Import / Export
    fun openImportExport(open: Boolean) {
        _uiState.update {
            it.copy(
                showImportExportDialog = open,
                importFeedback = if (!open) null else it.importFeedback,
                lastExportText = if (open) buildExportText() else it.lastExportText
            )
        }
    }

    fun importFromUri(uri: android.net.Uri) {
        viewModelScope.launch {
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    val cr = getApplication<Application>().contentResolver
                    val stream = cr.openInputStream(uri)
                        ?: throw IllegalStateException("Could not open the selected file.")
                    stream.use { input ->
                        input.readTextBounded()
                    }
                }
            }
            readResult.onSuccess { text ->
                validateAndImport(text, launchFirst = false)
            }.onFailure { err ->
                val reason = err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: err::class.java.simpleName
                _uiState.update {
                    it.copy(
                        importFeedback = ImportValidationResult.Invalid("Could not read file: $reason")
                    )
                }
            }
        }
    }

    fun playImportedPuzzle(puzzle: SudokuPuzzle) {
        _uiState.update { it.copy(showImportExportDialog = false) }
        openNewPuzzle(puzzle)
    }

    fun validateAndImport(raw: String, launchFirst: Boolean) {
        viewModelScope.launch {
            val existingLibSnapshot = _uiState.value.myPuzzles
            _uiState.update {
                it.copy(
                    isGradingImports = true,
                    importProgressDone = 0,
                    importProgressTotal = 0,
                    importFeedback = null
                )
            }
            val result = try {
                withContext(Dispatchers.Default) {
                    // Only what is still in My Puzzles counts, so a deleted puzzle can be imported again.
                    val existingKeys = buildSet {
                        existingLibSnapshot.forEach { item ->
                            if (item.puzzle.mode == GameMode.REGULAR) {
                                add(PuzzleCodec.canonicalGivensKey(item.puzzle.givens))
                            }
                        }
                    }
                    PuzzleCodec.importText(
                        rawText = raw,
                        existingGivensKeys = existingKeys
                    ) { done, total ->
                        _uiState.update {
                            it.copy(
                                isGradingImports = true,
                                importProgressDone = done,
                                importProgressTotal = total
                            )
                        }
                    }
                }
            } finally {
                _uiState.update {
                    it.copy(
                        isGradingImports = false,
                        importProgressDone = 0,
                        importProgressTotal = 0
                    )
                }
            }
            if (result is ImportValidationResult.Valid) {
                var prof = _uiState.value.profile.copy(importedCount = _uiState.value.profile.importedCount + result.puzzles.size)
                val newly = NejmaAchievements.evaluateNewUnlocks(prof)
                if (newly.isNotEmpty()) {
                    val bonus = newly.sumOf { it.rewardPoints }
                    prof = prof.copy(
                        points = prof.points + bonus,
                        lifetimePoints = prof.lifetimePoints + bonus,
                        unlockedAchievementIds = prof.unlockedAchievementIds + newly.map { it.id }
                    )
                }
                prof = withUpdatedWallTileCount(prof)
                store.saveProfile(prof)

                // Save every imported puzzle to "My Puzzles" using OpenSudoku <name> or sequential "Imported N"
                val currentLib = _uiState.value.myPuzzles.toMutableList()
                val existingNumbers = currentLib.mapNotNull { item ->
                    Regex("^Imported (\\d+)$").matchEntire(item.name)?.groupValues?.get(1)?.toIntOrNull()
                }.toSet()
                var nextNum = 1
                val now = System.currentTimeMillis()
                val importedEntries = ArrayList<GameHistoryEntry>(result.puzzles.size)
                val usedHistoryIds = store.loadGameHistory().mapTo(HashSet()) { it.id }
                val usedNames = currentLib.mapTo(HashSet()) { it.name }
                result.puzzles.forEachIndexed { idx, puzzle ->
                    val suggested = result.suggestedNames.getOrNull(idx)?.trim().orEmpty()
                    val importedName = if (suggested.isNotEmpty()) {
                        suggested
                    } else {
                        while (nextNum in existingNumbers || "Imported $nextNum" in usedNames) nextNum++
                        "Imported $nextNum".also { nextNum++ }
                    }
                    currentLib.add(
                        0,
                        LibraryPuzzle(
                            id = puzzle.id,
                            name = importedName,
                            puzzle = puzzle,
                            importedAtMillis = now
                        )
                    )
                    usedNames.add(importedName)
                    val historyId = if (usedHistoryIds.add(puzzle.id)) puzzle.id else "${puzzle.id}_${now}_${++historySeq}"
                    importedEntries.add(
                        GameHistoryEntry(
                            id = historyId,
                            puzzle = puzzle,
                            values = puzzle.givens.clone(),
                            notes = Array(81) { 0 },
                            createdAtMillis = now,
                            lastPlayedAtMillis = now,
                            elapsedSeconds = 0L,
                            mistakes = 0,
                            hintsUsed = 0,
                            status = GameStatus.UNSOLVED,
                            name = importedName
                        )
                    )
                }
                store.saveLibrary(currentLib)
                // Newest first, matching the order single inserts would have produced.
                store.saveGameHistory(importedEntries.asReversed() + store.loadGameHistory())

                _uiState.update {
                    it.copy(
                        profile = prof,
                        myPuzzles = currentLib,
                        gameHistory = store.loadGameHistory(),
                        importFeedback = result
                    )
                }
                if (launchFirst && result.puzzles.isNotEmpty()) {
                    _uiState.update { it.copy(showImportExportDialog = false) }
                    openNewPuzzle(result.puzzles.first())
                }
            } else {
                _uiState.update { it.copy(importFeedback = result) }
            }
        }
    }

    fun markExported() {
        var prof = _uiState.value.profile.copy(exportedCount = _uiState.value.profile.exportedCount + 1)
        val newly = NejmaAchievements.evaluateNewUnlocks(prof)
        if (newly.isNotEmpty()) {
            val bonus = newly.sumOf { it.rewardPoints }
            prof = prof.copy(
                points = prof.points + bonus,
                lifetimePoints = prof.lifetimePoints + bonus,
                unlockedAchievementIds = prof.unlockedAchievementIds + newly.map { it.id }
            )
        }
        prof = withUpdatedWallTileCount(prof)
        store.saveProfile(prof)
        _uiState.update { it.copy(profile = prof, statusBanner = "Puzzle copied in Nejma Sudoku format") }
    }

    private fun withUpdatedWallTileCount(profile: NejmaProfile): NejmaProfile {
        val nextCount = maxOf(
            profile.unlockedWallTileCount,
            NejmaProgressionConstants.unlockedWallTileCount(profile.lifetimePoints)
        ).coerceIn(0, NejmaProgressionConstants.WALL_TILE_COUNT)
        return if (nextCount != profile.unlockedWallTileCount) {
            profile.copy(unlockedWallTileCount = nextCount)
        } else {
            profile
        }
    }

    fun buildExportText(): String {
        val puzzle = _uiState.value.activeGame?.puzzle
            ?: _uiState.value.savedContinueGame?.puzzle
            ?: _uiState.value.todayDailyPuzzle
            ?: return ""
        return if (puzzle.mode == GameMode.KILLER) {
            PuzzleCodec.exportKiller(puzzle)
        } else {
            PuzzleCodec.exportRegular(puzzle.givens)
        }
    }

    private fun isRowComplete(values: IntArray, row: Int): Boolean {
        var mask = 0
        for (c in 0..8) {
            val d = values[row * 9 + c]
            if (d !in 1..9) return false
            mask = mask or SudokuSolver.digitBit(d)
        }
        return mask == SudokuSolver.FULL_MASK
    }

    private fun isColComplete(values: IntArray, col: Int): Boolean {
        var mask = 0
        for (r in 0..8) {
            val d = values[r * 9 + col]
            if (d !in 1..9) return false
            mask = mask or SudokuSolver.digitBit(d)
        }
        return mask == SudokuSolver.FULL_MASK
    }

    private fun isBoxComplete(values: IntArray, box: Int): Boolean {
        var mask = 0
        for (idx in SudokuSolver.BOXES[box]) {
            val d = values[idx]
            if (d !in 1..9) return false
            mask = mask or SudokuSolver.digitBit(d)
        }
        return mask == SudokuSolver.FULL_MASK
    }

    private fun isYesterday(prevKey: String, curKey: String): Boolean {
        val p = prevKey.split("-").mapNotNull { it.toIntOrNull() }
        val c = curKey.split("-").mapNotNull { it.toIntOrNull() }
        if (p.size != 3 || c.size != 3) return false
        val cal = Calendar.getInstance()
        cal.set(c[0], c[1] - 1, c[2], 12, 0, 0)
        cal.add(Calendar.DAY_OF_MONTH, -1)
        val expected = SeededRandom.dateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        return prevKey == expected
    }

    private fun minOrNull(current: Long?, candidate: Long): Long =
        if (current == null) candidate else minOf(current, candidate)

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        feedback.release()
    }
}
