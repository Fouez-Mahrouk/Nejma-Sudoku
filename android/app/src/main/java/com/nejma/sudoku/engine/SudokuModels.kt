package com.nejma.sudoku.engine

/** Supported Sudoku game modes. */
enum class GameMode {
    REGULAR,
    KILLER
}

/** Difficulty tiers graded by the hardest human technique required to solve the puzzle. */
enum class Difficulty(
    val displayName: String,
    val basePoints: Int,
    val rankOrder: Int,
    val hardestTechniqueLabel: String
) {
    EASY("Gentle", 100, 1, "singles"),
    MEDIUM("Crafted", 180, 2, "locked candidates & pairs"),
    HARD("Intricate", 280, 3, "triples, quads, X-Wing"),
    EXPERT("Masterful", 420, 4, "wings & advanced fish"),
    LEGENDARY("Legendary", 600, 5, "forcing chains")
}

/** Zero-indexed board coordinate. */
data class CellPos(val row: Int, val col: Int) {
    val index: Int get() = row * 9 + col
    val box: Int get() = (row / 3) * 3 + (col / 3)
    fun toLabel(): String = "R${row + 1}C${col + 1}"

    companion object {
        fun fromIndex(idx: Int): CellPos = CellPos(idx / 9, idx % 9)
    }
}

/** A Killer Sudoku cage with a target sum and orthogonal list of 0..80 cell indices. */
data class KillerCage(
    val id: Int,
    val sum: Int,
    val cells: List<Int>,
    /** Optional pattern index (0..3) so cages never rely on colour alone. */
    val patternIndex: Int = id % 4
) {
    val topLeftCell: Int get() = cells.minOrNull() ?: 0
}

/** Complete immutable puzzle definition generated or imported by the engine. */
data class SudokuPuzzle(
    val id: String,
    val mode: GameMode,
    val difficulty: Difficulty,
    val seed: Long,
    val givens: IntArray,      // length 81, 0 = empty
    val solution: IntArray,    // length 81, 1..9
    val cages: List<KillerCage> = emptyList(),
    val dailyDateKey: String? = null,
    val hardestTechnique: Technique = Technique.NAKED_SINGLE,
    val isLateDaily: Boolean = false,
    val isUnrated: Boolean = false
) {
    val levelLabel: String get() = if (isUnrated) "Unrated" else difficulty.displayName
    val levelRankOrder: Int get() = if (isUnrated) 0 else difficulty.rankOrder

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SudokuPuzzle) return false
        return id == other.id &&
            mode == other.mode &&
            givens.contentEquals(other.givens) &&
            cages == other.cages
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + mode.hashCode()
        result = 31 * result + givens.contentHashCode()
        result = 31 * result + cages.hashCode()
        return result
    }
}

/** Human-solvable Sudoku techniques ordered by difficulty tier (1=Gentle .. 5=Legendary). */
enum class Technique(val title: String, val tier: Int) {
    NAKED_SINGLE("Naked Single", 1),
    HIDDEN_SINGLE("Hidden Single", 1),
    KILLER_SUM("Cage Sum", 1),
    POINTING("Pointing Pair / Triple", 2),
    CLAIMING("Box–Line Claiming", 2),
    NAKED_PAIR("Naked Pair", 2),
    HIDDEN_PAIR("Hidden Pair", 2),
    NAKED_TRIPLE("Naked Triple", 3),
    HIDDEN_TRIPLE("Hidden Triple", 3),
    NAKED_QUAD("Naked Quad", 3),
    HIDDEN_QUAD("Hidden Quad", 3),
    X_WING("X-Wing", 3),
    SKYSCRAPER("Skyscraper", 4),
    TWO_STRING_KITE("2-String Kite", 4),
    XY_WING("XY-Wing", 4),
    SWORDFISH("Swordfish", 4),
    FORCING_CHAIN("Forcing Chain", 5)
}

/** Directional arrow connecting two cells when explaining a technique or hint. */
data class HintArrow(
    val from: Int,
    val to: Int,
    val isElimination: Boolean = false
)

/** Candidate highlight inside a specific cell for visual hint/lesson explanations. */
data class CandidateMark(
    val cell: Int,
    val digit: Int,
    val isElimination: Boolean = false
)

/**
 * Three-level hint returned by [TechniqueDetector]:
 * Level 1: nudge toward the area.
 * Level 2: technique name and cells to inspect.
 * Level 3: full explanation with concrete placement or elimination.
 */
data class HintStep(
    val technique: Technique,
    val level1Nudge: String,
    val level2Guidance: String,
    val level3Explanation: String,
    val primaryCells: List<Int>,
    val secondaryCells: List<Int> = emptyList(),
    val focusHouseCells: List<Int> = emptyList(),
    val arrows: List<HintArrow> = emptyList(),
    val candidateMarks: List<CandidateMark> = emptyList(),
    val placementCell: Int? = null,
    val placementDigit: Int? = null,
    val placements: Map<Int, Int> = if (placementCell != null && placementDigit != null) {
        mapOf(placementCell to placementDigit)
    } else {
        emptyMap()
    },
    val eliminations: Map<Int, List<Int>> = emptyMap(),
    val usesEngineCandidates: Boolean = false
) {
    val techniqueName: String get() = technique.title

    val cellsInvolved: List<Int>
        get() = (primaryCells + secondaryCells + placements.keys + eliminations.keys).distinct()

    val stepKey: String
        get() {
            val cellsPart = cellsInvolved.sorted().joinToString(",")
            val placementsPart = placements.entries
                .sortedBy { it.key }
                .joinToString(",") { "${it.key}=${it.value}" }
            val elimsPart = eliminations.entries
                .sortedBy { it.key }
                .joinToString(",") { (c, ds) -> "$c-${ds.sorted().joinToString("/")}" }
            return "${technique.name}|$cellsPart|$placementsPart|$elimsPart"
        }

    /** True only if at least one placement or candidate removal changes the current board/candidates. */
    fun hasEffect(grid: IntArray, candidates: IntArray): Boolean {
        val placesNewDigit = placements.any { (cell, digit) ->
            cell in 0..80 && digit in 1..9 && grid[cell] != digit
        }
        if (placesNewDigit) return true
        return eliminations.any { (cell, digits) ->
            cell in 0..80 && grid[cell] == 0 && digits.any { d ->
                d in 1..9 && (candidates[cell] and SudokuSolver.digitBit(d)) != 0
            }
        }
    }
}

/** Validation status for a single Killer cage against current board values. */
data class CageValidationResult(
    val cageId: Int,
    val hasDuplicate: Boolean,
    val exceedsSum: Boolean,
    val wrongCompleteSum: Boolean,
    val isSolved: Boolean
) {
    val isValid: Boolean get() = !hasDuplicate && !exceedsSum && !wrongCompleteSum
}

/** Result of grading a puzzle's logical difficulty via human technique simulation. */
data class BoardAnalysis(
    val difficulty: Difficulty,
    val hardestTechnique: Technique,
    val techniqueCounts: Map<Technique, Int>,
    val solvedLogically: Boolean
)

/** Result of validating an imported Regular or Killer puzzle string. */
sealed class ImportValidationResult {
    data class Valid(
        val puzzles: List<SudokuPuzzle>,
        val message: String,
        val skippedCount: Int = 0,
        val suggestedNames: List<String> = emptyList()
    ) : ImportValidationResult()

    data class Invalid(
        val reason: String
    ) : ImportValidationResult()
}
