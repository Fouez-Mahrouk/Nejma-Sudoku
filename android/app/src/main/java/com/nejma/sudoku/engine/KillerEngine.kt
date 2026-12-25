package com.nejma.sudoku.engine

/**
 * Pure Killer Sudoku logic: cage validation, candidate pruning, and combo generation.
 */
object KillerEngine {

    /** Validates every cage on the current board (duplicates, running sum overflow, exact sum). */
    fun validateCages(grid: IntArray, cages: List<KillerCage>): Map<Int, CageValidationResult> {
        val results = HashMap<Int, CageValidationResult>(cages.size)
        for (cage in cages) {
            var seenMask = 0
            var duplicate = false
            var sum = 0
            var filled = 0
            for (idx in cage.cells) {
                val d = grid[idx]
                if (d in 1..9) {
                    filled++
                    sum += d
                    val bit = SudokuSolver.digitBit(d)
                    if ((seenMask and bit) != 0) duplicate = true
                    seenMask = seenMask or bit
                }
            }
            val complete = filled == cage.cells.size
            val exceeds = !complete && sum >= cage.sum
            val wrongComplete = complete && sum != cage.sum
            val solved = complete && !duplicate && !wrongComplete
            results[cage.id] = CageValidationResult(
                cageId = cage.id,
                hasDuplicate = duplicate,
                exceedsSum = exceeds,
                wrongCompleteSum = wrongComplete,
                isSolved = solved
            )
        }
        return results
    }

    /** Returns all indices of cages that currently have an error. */
    fun findInvalidCageCells(grid: IntArray, cages: List<KillerCage>): Set<Int> {
        val invalid = mutableSetOf<Int>()
        val results = validateCages(grid, cages)
        for (cage in cages) {
            val res = results[cage.id] ?: continue
            if (!res.isValid) invalid.addAll(cage.cells)
        }
        return invalid
    }

    /**
     * Generates all sorted distinct digit combinations of length [size] summing to [targetSum],
     * respecting any [alreadyPlaced] digits in the cage and optional [excludedDigits].
     */
    fun getCombos(
        targetSum: Int,
        size: Int,
        alreadyPlaced: Set<Int> = emptySet(),
        excludedDigits: Set<Int> = emptySet()
    ): List<List<Int>> {
        val remainingSize = size - alreadyPlaced.size
        val remainingSum = targetSum - alreadyPlaced.sum()
        if (remainingSize <= 0 || remainingSum <= 0) {
            return if (remainingSize == 0 && remainingSum == 0) {
                listOf(alreadyPlaced.sorted())
            } else {
                emptyList()
            }
        }
        val forbidden = alreadyPlaced + excludedDigits
        val results = mutableListOf<List<Int>>()
        val current = mutableListOf<Int>()

        fun dfs(start: Int, left: Int, sumLeft: Int) {
            if (left == 0) {
                if (sumLeft == 0) {
                    results.add((alreadyPlaced + current).sorted())
                }
                return
            }
            for (d in start..9) {
                if (d in forbidden) continue
                if (d > sumLeft) break
                // Quick pruning using min/max remaining available digits
                val maxPossible = sumLeft - d
                if (left - 1 > 0 && maxPossible < (left - 1) * (d + 1) / 1) {
                    // Check exact minimum
                    var minCheck = 0
                    var cnt = 0
                    for (nd in d + 1..9) {
                        if (nd in forbidden) continue
                        minCheck += nd
                        cnt++
                        if (cnt == left - 1) break
                    }
                    if (cnt < left - 1 || maxPossible < minCheck) continue
                }
                current.add(d)
                dfs(d + 1, left - 1, sumLeft - d)
                current.removeAt(current.lastIndex)
            }
        }
        dfs(1, remainingSize, remainingSum)
        return results
    }

    /** Prunes Sudoku candidates in-place based on valid Killer cage digit combinations. */
    fun pruneCandidatesByCages(grid: IntArray, candidates: IntArray, cages: List<KillerCage>) {
        for (cage in cages) {
            val emptyCells = cage.cells.filter { grid[it] == 0 }
            if (emptyCells.isEmpty()) continue
            val placed = cage.cells.map { grid[it] }.filter { it in 1..9 }.toSet()
            val usedMask = placed.fold(0) { acc, d -> acc or SudokuSolver.digitBit(d) }
            val remSum = cage.sum - placed.sum()

            // First eliminate placed digits from all empty cells inside the cage
            for (idx in emptyCells) {
                candidates[idx] = candidates[idx] and usedMask.inv()
            }

            if (emptyCells.size == 1) {
                val idx = emptyCells[0]
                if (remSum in 1..9) {
                    candidates[idx] = candidates[idx] and SudokuSolver.digitBit(remSum)
                } else {
                    candidates[idx] = 0
                }
                continue
            }

            // For cages up to 5 empty cells, keep only digits that participate in at least one valid combo
            if (emptyCells.size <= 5) {
                var unionMask = 0
                val allCellUnion = emptyCells.fold(0) { acc, idx -> acc or candidates[idx] }
                val excluded = (1..9).filter { (allCellUnion and SudokuSolver.digitBit(it)) == 0 }.toSet()
                val combos = getCombos(cage.sum, cage.cells.size, placed, excluded)
                for (combo in combos) {
                    for (d in combo) {
                        if (d !in placed) unionMask = unionMask or SudokuSolver.digitBit(d)
                    }
                }
                if (unionMask != 0) {
                    for (idx in emptyCells) {
                        candidates[idx] = candidates[idx] and unionMask
                    }
                }
            }
        }
    }

    /** Checks that a Killer puzzle has exactly one valid solution. */
    fun hasUniqueKillerSolution(grid: IntArray, cages: List<KillerCage>): Boolean =
        SudokuSolver.hasUniqueSolution(grid, cages)

    /** Returns the cage containing [cellIndex], or null if none. */
    fun cageAt(cages: List<KillerCage>, cellIndex: Int): KillerCage? =
        cages.firstOrNull { cellIndex in it.cells }

    /** Builds deterministic palette-independent pattern styling id for adjacent cage distinction. */
    fun cageEdgeMask(cage: KillerCage, cellIndex: Int): CageEdges {
        val r = cellIndex / 9
        val c = cellIndex % 9
        val members = cage.cells.toSet()
        return CageEdges(
            top = r == 0 || ((r - 1) * 9 + c) !in members,
            bottom = r == 8 || ((r + 1) * 9 + c) !in members,
            left = c == 0 || (r * 9 + (c - 1)) !in members,
            right = c == 8 || (r * 9 + (c + 1)) !in members
        )
    }
}

/** Which edges of a cell belong to the outer dashed border of its Killer cage. */
data class CageEdges(
    val top: Boolean,
    val bottom: Boolean,
    val left: Boolean,
    val right: Boolean
)
