package com.nejma.sudoku.data

import com.nejma.sudoku.engine.Difficulty
import com.nejma.sudoku.engine.GameMode
import com.nejma.sudoku.engine.KillerCage
import com.nejma.sudoku.engine.LessonMasteryState
import com.nejma.sudoku.engine.SudokuPuzzle
import com.nejma.sudoku.ui.components.TileStyleId
import com.nejma.sudoku.ui.theme.ThemeMode
import com.nejma.sudoku.ui.theme.ThemePrizeId

/** Four primary bottom-navigation tabs. */
enum class AppTab(val label: String) {
    COURTYARD("Courtyard"),
    ACADEMY("Academy"),
    WALL("Wall"),
    WORKSHOP("Workshop")
}

/** Auto-notes preference in Workshop settings. */
enum class NotesBehavior(val label: String) {
    AUTO_CLEAR("Auto-clear peer notes"),
    MANUAL("Keep notes manually")
}

/** Fill mode used by the "Fill pencil candidates" control. */
enum class FillCandidatesMode {
    POSSIBLE_ONLY,
    ALL_1_TO_9
}

/** Input method preference configured in Workshop. */
enum class InputMethod {
    CELL_FIRST,
    DIGIT_FIRST,
    POPUP
}

/** User preferences persisted locally in SharedPreferences JSON. */
data class NejmaSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val highContrast: Boolean = false,
    val decorativeFrame: Boolean = true,
    val notesBehavior: NotesBehavior = NotesBehavior.AUTO_CLEAR,
    val fillCandidatesMode: FillCandidatesMode = FillCandidatesMode.POSSIBLE_ONLY,
    val inputMethod: InputMethod = InputMethod.CELL_FIRST,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val hideTimer: Boolean = false,
    val limitMistakes: Boolean = true,
    val allowHints: Boolean = true,
    val reducedMotionOverride: Boolean = false,
    val highlightFilledMatches: Boolean = true,
    val fullScreen: Boolean = true,
    val digitStyle: DigitStyle = DigitStyle.LATIN,
    val activePrizeTheme: ThemePrizeId = ThemePrizeId.CLASSIC,
    val activeTileStyle: TileStyleId = TileStyleId.KHATAM,
    val surpriseModes: Set<GameMode> = GameMode.entries.toSet(),
    val surpriseLevels: Set<Difficulty> = Difficulty.entries.toSet()
)

/** Snapshot of an in-progress puzzle saved locally on every move. */
data class SavedGame(
    val puzzle: SudokuPuzzle,
    val values: IntArray,         // 81 ints, 0 = blank
    val notes: Array<Int>,        // 81 bitmasks for pencil candidates 1..9
    val elapsedSeconds: Long,
    val mistakes: Int,
    val hintsUsed: Int,
    val isCompleted: Boolean = false,
    val isNoRewardReplay: Boolean = false
) {
    val filledUserCells: Int
        get() = (0 until 81).count { puzzle.givens[it] == 0 && values[it] != 0 }
    val totalEmptyGivens: Int
        get() = puzzle.givens.count { it == 0 }.coerceAtLeast(1)
    val progressFraction: Float
        get() = if (isCompleted) 1f else (filledUserCells.toFloat() / totalEmptyGivens).coerceIn(0f, 1f)
}

/** Recorded tile on the Wall mosaic panel for a solved daily puzzle. */
data class WallTileEntry(
    val dateKey: String,          // YYYY-MM-DD
    val mode: GameMode,
    val isLate: Boolean,
    val elapsedSeconds: Long,
    val pointsEarned: Int,
    val mistakes: Int
)

/** Undo/Redo entry storing a board value & note change. */
data class MoveSnapshot(
    val values: IntArray,
    val notes: Array<Int>
)

/** Persistent aggregate stats & unlocks used for Courtyard, Wall, and Achievements. */
data class NejmaProfile(
    val points: Int = 0,
    val lifetimePoints: Int = 0,
    val unlockedWallTileCount: Int = 0,
    val totalSolved: Int = 0,
    val regularSolved: Int = 0,
    val killerSolved: Int = 0,
    val legendarySolved: Int = 0,
    val legendaryNoHintSolved: Int = 0,
    val perfectSolved: Int = 0,         // zero mistakes
    val noHintSolved: Int = 0,
    val fastSolvedCount: Int = 0,       // under 5 minutes
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastDailyDateKey: String? = null,
    val wallTiles: Map<String, WallTileEntry> = emptyMap(),
    val completedLessonIds: Set<String> = emptySet(),
    val lessonStates: Map<String, LessonMasteryState> = emptyMap(),
    val rewardedLessonIds: Set<String> = emptySet(),
    val unlockedThemeIds: Set<ThemePrizeId> = setOf(ThemePrizeId.CLASSIC),
    val unlockedTileStyleIds: Set<TileStyleId> = setOf(TileStyleId.KHATAM),
    val unlockedAchievementIds: Set<String> = emptySet(),
    val importedCount: Int = 0,
    val exportedCount: Int = 0,
    val hintsUsedTotal: Int = 0,
    val killerCombosOpened: Int = 0,
    val bestRegularSeconds: Long? = null,
    val bestKillerSeconds: Long? = null,
    val savedHistory: List<String> = emptyList(), // recent solved puzzle ids
    val revealedDailyDateKeys: Set<String> = emptySet()
)

/** Achievement tier for tiered milestones. */
enum class AchievementTier(val label: String) {
    BRONZE("Bronze"),
    SILVER("Silver"),
    GOLD("Gold"),
    PLATINUM("Platinum")
}

/** Lightweight badge definition displayed on the Wall screen. */
data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val rewardPoints: Int,
    val hidden: Boolean = false,
    val tier: AchievementTier? = null,
    val progressOf: (NejmaProfile) -> Int
)

/** Represents a completed unit animation trigger for the outer mosaic ripple effect. */
data class RippleEvent(
    val id: Long,
    val cells: Set<Int>
)

/** Result summary passed to the celebratory win overlay. */
data class WinSummary(
    val puzzle: SudokuPuzzle,
    val elapsedSeconds: Long,
    val mistakes: Int,
    val hintsUsed: Int,
    val pointsEarned: Int,
    val isDaily: Boolean,
    val isLateDaily: Boolean,
    val newAchievements: List<AchievementDef>,
    val outcome: GameOutcome = GameOutcome.SOLVED
)

/** Outcome passed to the single finishGame(game, outcome) entry point. */
enum class GameOutcome {
    SOLVED,
    REVEALED
}

/** Persisted result record written when any game finishes via finishGame. */
data class GameResult(
    val puzzleId: String,
    val mode: GameMode,
    val outcome: GameOutcome,
    val elapsedSeconds: Long,
    val mistakes: Int,
    val hintsUsed: Int,
    val pointsEarned: Int,
    val finishedAtMillis: Long
)

/** An imported puzzle stored in the user's "My Puzzles" library. */
data class LibraryPuzzle(
    val id: String,
    val name: String,
    val puzzle: SudokuPuzzle,
    val importedAtMillis: Long,
    val bestTimeSeconds: Long? = null
)

/** Transient undo payload emitted when deleting a puzzle from "My Puzzles". */
data class UndoDeleteLibraryEvent(
    val eventId: Long,
    val entry: LibraryPuzzle,
    val originalIndex: Int
)

/** Lifecycle status of a persistent game history record. */
enum class GameStatus {
    UNSOLVED,     // saved, never played
    IN_PROGRESS,  // started and not yet ended
    SOLVED,       // completed by the player
    FINISHED      // ended by Solve or by reaching the mistake limit
}

/** Persistent history record stored for every started or saved puzzle. */
data class GameHistoryEntry(
    val id: String,
    val puzzle: SudokuPuzzle,     // givens, solution, mode, cages, level (difficulty)
    val values: IntArray,         // 81 ints, 0 = blank
    val notes: Array<Int>,        // 81 bitmasks for pencil candidates 1..9
    val createdAtMillis: Long,
    val lastPlayedAtMillis: Long,
    val elapsedSeconds: Long,
    val mistakes: Int,
    val hintsUsed: Int,
    val status: GameStatus,
    val name: String? = null,
    val bestTimeSeconds: Long? = null,
    val solvedBefore: Boolean = false,
    val isNoRewardReplay: Boolean = false
)

