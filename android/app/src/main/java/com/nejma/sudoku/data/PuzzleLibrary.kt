package com.nejma.sudoku.data

import com.nejma.sudoku.engine.SudokuPuzzle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One row of My Puzzles with the state of everything that was played on it. */
data class ResolvedLibraryItem(
    val item: LibraryPuzzle,
    val status: GameStatus,
    val createdAtMillis: Long,
    val bestTimeSeconds: Long?,
    val solvedBefore: Boolean,
    /** Made a mistake or used a hint on it, and never solved it cleanly since. */
    val withMistakes: Boolean = false,
    val withHints: Boolean = false
)

/** The list and filters behind My Puzzles, kept free of UI so they can be tested. */
object PuzzleLibrary {
    const val UNRATED_KEY = "UNRATED"

    /** Imported puzzles plus every other puzzle that was played or has a note, minus deleted ones. */
    fun entries(
        imported: List<LibraryPuzzle>,
        history: List<GameHistoryEntry>,
        hidden: Set<String>
    ): List<LibraryPuzzle> {
        val importedIds = imported.mapTo(HashSet()) { it.puzzle.id }
        val played = history
            .filter { it.puzzle.id !in importedIds && it.puzzle.id !in hidden }
            .groupBy { it.puzzle.id }
            .map { (_, games) ->
                val first = games.minByOrNull { it.createdAtMillis }!!
                LibraryPuzzle(
                    id = first.id,
                    name = games.firstNotNullOfOrNull { it.name } ?: defaultName(first.puzzle, first.createdAtMillis),
                    puzzle = first.puzzle,
                    importedAtMillis = first.createdAtMillis,
                    bestTimeSeconds = games.mapNotNull { it.bestTimeSeconds }.minOrNull()
                )
            }
        return imported + played
    }

    private fun defaultName(puzzle: SudokuPuzzle, createdAtMillis: Long): String {
        val daily = puzzle.dailyDateKey
        if (daily != null) return "${puzzle.difficulty.displayName} · $daily"
        val day = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(createdAtMillis))
        return "${puzzle.difficulty.displayName} · $day"
    }

    fun resolve(
        items: List<LibraryPuzzle>,
        history: List<GameHistoryEntry>,
        results: List<GameResult> = emptyList()
    ): List<ResolvedLibraryItem> {
        val byPuzzle = history.groupBy { it.puzzle.id }
        val resultsByPuzzle = results.groupBy { it.puzzleId }
        return items.map { item ->
            val games = byPuzzle[item.puzzle.id].orEmpty()
            val latest = games.maxByOrNull { it.lastPlayedAtMillis }
            val finished = resultsByPuzzle[item.puzzle.id].orEmpty()
            val cleanSolve =
                finished.any { it.outcome == GameOutcome.SOLVED && it.mistakes == 0 && it.hintsUsed == 0 } ||
                    games.any { it.status == GameStatus.SOLVED && it.mistakes == 0 && it.hintsUsed == 0 }
            val solved = item.bestTimeSeconds != null ||
                games.any { it.solvedBefore || it.status == GameStatus.SOLVED }
            // An unfinished game wins over older results of the same puzzle
            val status = when {
                games.any { it.status == GameStatus.IN_PROGRESS } -> GameStatus.IN_PROGRESS
                latest != null -> latest.status
                item.bestTimeSeconds != null -> GameStatus.SOLVED
                else -> GameStatus.UNSOLVED
            }
            ResolvedLibraryItem(
                item = item,
                status = status,
                createdAtMillis = games.minOfOrNull { it.createdAtMillis } ?: item.importedAtMillis,
                bestTimeSeconds = games.mapNotNull { it.bestTimeSeconds }.minOrNull() ?: item.bestTimeSeconds,
                solvedBefore = solved,
                withMistakes = !cleanSolve && (games.any { it.mistakes > 0 } || finished.any { it.mistakes > 0 }),
                withHints = !cleanSolve && (games.any { it.hintsUsed > 0 } || finished.any { it.hintsUsed > 0 })
            )
        }
    }

    /** All filters combine; [level] is a difficulty name or [UNRATED_KEY]. */
    fun filter(
        resolved: List<ResolvedLibraryItem>,
        status: GameStatus?,
        level: String?,
        withNoteOnly: Boolean,
        notedPuzzleIds: Set<String>,
        newestFirst: Boolean,
        withMistakesOnly: Boolean = false,
        withHintsOnly: Boolean = false
    ): List<ResolvedLibraryItem> {
        val matching = resolved.filter { row ->
            val statusOk = when (status) {
                null -> true
                GameStatus.SOLVED -> row.status == GameStatus.SOLVED || row.solvedBefore
                // Revealed with Solve, or lost on mistakes: still not solved by the player
                GameStatus.UNSOLVED -> !row.solvedBefore &&
                    (row.status == GameStatus.UNSOLVED || row.status == GameStatus.FINISHED)
                else -> row.status == status
            }
            val rowLevel = if (row.item.puzzle.isUnrated) UNRATED_KEY else row.item.puzzle.difficulty.name
            statusOk && (level == null || rowLevel == level) &&
                (!withNoteOnly || row.item.puzzle.id in notedPuzzleIds) &&
                (!withMistakesOnly || row.withMistakes) && (!withHintsOnly || row.withHints)
        }
        return if (newestFirst) matching.sortedByDescending { it.createdAtMillis }
        else matching.sortedBy { it.createdAtMillis }
    }
}
