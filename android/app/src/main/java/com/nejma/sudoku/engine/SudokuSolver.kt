package com.nejma.sudoku.engine

/**
 * Fast bitmask-backed Sudoku solver, candidate engine, and uniqueness checker.
 * Pure Kotlin with zero UI imports.
 */
object SudokuSolver {
    const val SIZE = 9
    const val CELLS = 81
    const val FULL_MASK = 0x1FF // bits 0..8 represent digits 1..9

    /** Precomputed row indices (0..8) each containing 9 cell indices. */
    val ROWS: Array<IntArray> = Array(9) { r -> IntArray(9) { c -> r * 9 + c } }

    /** Precomputed column indices (0..8) each containing 9 cell indices. */
    val COLS: Array<IntArray> = Array(9) { c -> IntArray(9) { r -> r * 9 + c } }

    /** Precomputed 3×3 box indices (0..8) each containing 9 cell indices. */
    val BOXES: Array<IntArray> = Array(9) { b ->
        val br = (b / 3) * 3
        val bc = (b % 3) * 3
        IntArray(9) { i -> (br + i / 3) * 9 + (bc + i % 3) }
    }

    /** All 27 houses (9 rows, 9 columns, 9 boxes). */
    val ALL_HOUSES: Array<IntArray> = ROWS + COLS + BOXES

    /** Precomputed 20 unique peers for every cell 0..80. */
    val PEERS: Array<IntArray> = Array(81) { idx ->
        val r = idx / 9
        val c = idx % 9
        val b = (r / 3) * 3 + (c / 3)
        val set = LinkedHashSet<Int>(20)
        for (p in ROWS[r]) if (p != idx) set.add(p)
        for (p in COLS[c]) if (p != idx) set.add(p)
        for (p in BOXES[b]) if (p != idx) set.add(p)
        set.toIntArray()
    }

    fun digitBit(digit: Int): Int = 1 shl (digit - 1)

    fun boxOf(cell: Int): Int = (cell / 27) * 3 + ((cell % 9) / 3)

    fun rowOf(cell: Int): Int = cell / 9

    fun colOf(cell: Int): Int = cell % 9

    fun maskToDigits(mask: Int): List<Int> {
        val result = ArrayList<Int>(9)
        for (d in 1..9) {
            if ((mask and digitBit(d)) != 0) result.add(d)
        }
        return result
    }

    fun maskCount(mask: Int): Int = Integer.bitCount(mask)

    /** Returns true if no two placed non-zero digits conflict in any row, col, box, or Killer cage. */
    fun isConsistent(grid: IntArray, cages: List<KillerCage> = emptyList()): Boolean {
        val rowMask = IntArray(9)
        val colMask = IntArray(9)
        val boxMask = IntArray(9)
        for (i in 0 until 81) {
            val d = grid[i]
            if (d == 0) continue
            if (d !in 1..9) return false
            val bit = digitBit(d)
            val r = i / 9
            val c = i % 9
            val b = (r / 3) * 3 + (c / 3)
            if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0 || (boxMask[b] and bit) != 0) {
                return false
            }
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[b] = boxMask[b] or bit
        }
        if (cages.isNotEmpty()) {
            for (cage in cages) {
                var used = 0
                var sum = 0
                var empty = 0
                for (idx in cage.cells) {
                    val d = grid[idx]
                    if (d == 0) {
                        empty++
                    } else {
                        val bit = digitBit(d)
                        if ((used and bit) != 0) return false
                        used = used or bit
                        sum += d
                    }
                }
                if (sum > cage.sum) return false
                if (empty == 0 && sum != cage.sum) return false
                if (empty > 0) {
                    val remaining = cage.sum - sum
                    val minRem = minPossibleSum(empty, used)
                    val maxRem = maxPossibleSum(empty, used)
                    if (remaining < minRem || remaining > maxRem) return false
                }
            }
        }
        return true
    }

    /** Computes candidate bitmasks (bits 0..8) for every cell, respecting optional Killer cages. */
    fun computeCandidates(grid: IntArray, cages: List<KillerCage> = emptyList()): IntArray {
        val rowMask = IntArray(9)
        val colMask = IntArray(9)
        val boxMask = IntArray(9)
        for (i in 0 until 81) {
            val d = grid[i]
            if (d in 1..9) {
                val bit = digitBit(d)
                rowMask[i / 9] = rowMask[i / 9] or bit
                colMask[i % 9] = colMask[i % 9] or bit
                boxMask[boxOf(i)] = boxMask[boxOf(i)] or bit
            }
        }
        val candidates = IntArray(81)
        for (i in 0 until 81) {
            if (grid[i] != 0) {
                candidates[i] = 0
            } else {
                val used = rowMask[i / 9] or colMask[i % 9] or boxMask[boxOf(i)]
                candidates[i] = FULL_MASK and used.inv()
            }
        }
        if (cages.isNotEmpty()) {
            KillerEngine.pruneCandidatesByCages(grid, candidates, cages)
        }
        return candidates
    }

    /** Returns the set of conflicting cell indices (duplicates in row/col/box) on the current board. */
    fun findConflicts(grid: IntArray): Set<Int> {
        val conflicts = mutableSetOf<Int>()
        for (house in ALL_HOUSES) {
            val seen = HashMap<Int, Int>(9)
            for (idx in house) {
                val d = grid[idx]
                if (d == 0) continue
                val prev = seen.put(d, idx)
                if (prev != null) {
                    conflicts.add(prev)
                    conflicts.add(idx)
                }
            }
        }
        return conflicts
    }

    /** Solves a puzzle and returns the solved 81-int array, or null if unsolvable. */
    fun solveOne(
        grid: IntArray,
        cages: List<KillerCage> = emptyList(),
        random: SeededRandom? = null
    ): IntArray? {
        if (!isConsistent(grid, cages)) return null
        val board = grid.clone()
        val cageMap = buildCageMap(cages)
        return if (backtrackSolve(board, cageMap, random)) board else null
    }

    /**
     * Counts solutions up to [limit] (typically 2 for uniqueness verification).
     * Includes an optional node budget to stay responsive on pathological user inputs.
     */
    fun countSolutions(
        grid: IntArray,
        cages: List<KillerCage> = emptyList(),
        limit: Int = 2,
        maxNodes: Int = 350_000
    ): Int {
        if (!isConsistent(grid, cages)) return 0
        val board = grid.clone()
        val cageMap = buildCageMap(cages)
        val counter = intArrayOf(0, 0) // [solutions, nodes]
        backtrackCount(board, cageMap, limit, maxNodes, counter)
        return counter[0]
    }

    fun hasUniqueSolution(grid: IntArray, cages: List<KillerCage> = emptyList()): Boolean =
        countSolutions(grid, cages, limit = 2) == 1

    /** Outcome of a bounded uniqueness search. */
    class UniquenessCheck(
        val solutions: List<IntArray>,
        val exhaustedBudget: Boolean
    ) {
        val isProvenUnique: Boolean get() = solutions.size == 1 && !exhaustedBudget
        fun otherThan(solution: IntArray): IntArray? = solutions.firstOrNull { !it.contentEquals(solution) }
    }

    /** Like [countSolutions], but reports when the node budget ran out before the search finished. */
    fun checkUniqueness(
        grid: IntArray,
        cages: List<KillerCage> = emptyList(),
        maxNodes: Int = 350_000
    ): UniquenessCheck {
        if (!isConsistent(grid, cages)) return UniquenessCheck(emptyList(), false)
        val found = ArrayList<IntArray>(2)
        val counter = intArrayOf(0, 0)
        backtrackCount(grid.clone(), buildCageMap(cages), 2, maxNodes, counter, found)
        return UniquenessCheck(found, counter[0] < 2 && counter[1] >= maxNodes)
    }

    /** Returns true if every cell is 1..9 and consistent with rows, cols, boxes, and cages. */
    fun isSolved(grid: IntArray, cages: List<KillerCage> = emptyList()): Boolean {
        if (grid.any { it !in 1..9 }) return false
        return isConsistent(grid, cages)
    }

    private fun buildCageMap(cages: List<KillerCage>): Array<KillerCage?> {
        val map = arrayOfNulls<KillerCage>(81)
        for (cage in cages) {
            for (idx in cage.cells) {
                if (idx in 0..80) map[idx] = cage
            }
        }
        return map
    }

    private fun computeCellMask(board: IntArray, idx: Int, cageMap: Array<KillerCage?>): Int {
        var used = 0
        for (p in PEERS[idx]) {
            val d = board[p]
            if (d != 0) used = used or digitBit(d)
        }
        var allowed = FULL_MASK and used.inv()
        val cage = cageMap[idx]
        if (cage != null) {
            var cageUsed = 0
            var cageSum = 0
            var emptyCount = 0
            for (cIdx in cage.cells) {
                val d = board[cIdx]
                if (d == 0) emptyCount++ else {
                    cageUsed = cageUsed or digitBit(d)
                    cageSum += d
                }
            }
            allowed = allowed and cageUsed.inv()
            val remAfterOther = emptyCount - 1
            val remainingSum = cage.sum - cageSum
            if (remAfterOther == 0) {
                if (remainingSum in 1..9) {
                    allowed = allowed and digitBit(remainingSum)
                } else {
                    return 0
                }
            } else {
                var filtered = 0
                var m = allowed
                while (m != 0) {
                    val bit = m and -m
                    val d = Integer.numberOfTrailingZeros(bit) + 1
                    val afterSum = remainingSum - d
                    val afterUsed = cageUsed or bit
                    if (afterSum >= minPossibleSum(remAfterOther, afterUsed) &&
                        afterSum <= maxPossibleSum(remAfterOther, afterUsed)
                    ) {
                        filtered = filtered or bit
                    }
                    m = m xor bit
                }
                allowed = filtered
            }
        }
        return allowed
    }

    private fun findBestEmptyCell(board: IntArray, cageMap: Array<KillerCage?>): Pair<Int, Int> {
        var bestIdx = -1
        var bestMask = 0
        var bestCount = 10
        for (i in 0 until 81) {
            if (board[i] != 0) continue
            val mask = computeCellMask(board, i, cageMap)
            val count = maskCount(mask)
            if (count == 0) return Pair(i, 0)
            if (count < bestCount) {
                bestCount = count
                bestIdx = i
                bestMask = mask
                if (count == 1) break
            }
        }
        return Pair(bestIdx, bestMask)
    }

    private fun backtrackSolve(
        board: IntArray,
        cageMap: Array<KillerCage?>,
        random: SeededRandom?
    ): Boolean {
        val (idx, mask) = findBestEmptyCell(board, cageMap)
        if (idx == -1) return true
        if (mask == 0) return false
        val digits = maskToDigits(mask).toMutableList()
        random?.shuffle(digits)
        for (d in digits) {
            board[idx] = d
            if (backtrackSolve(board, cageMap, random)) return true
            board[idx] = 0
        }
        return false
    }

    private fun backtrackCount(
        board: IntArray,
        cageMap: Array<KillerCage?>,
        limit: Int,
        maxNodes: Int,
        counter: IntArray,
        found: MutableList<IntArray>? = null
    ) {
        if (counter[0] >= limit || counter[1] >= maxNodes) return
        counter[1]++
        val (idx, mask) = findBestEmptyCell(board, cageMap)
        if (idx == -1) {
            counter[0]++
            found?.add(board.clone())
            return
        }
        if (mask == 0) return
        var m = mask
        while (m != 0 && counter[0] < limit && counter[1] < maxNodes) {
            val bit = m and -m
            val d = Integer.numberOfTrailingZeros(bit) + 1
            board[idx] = d
            backtrackCount(board, cageMap, limit, maxNodes, counter, found)
            board[idx] = 0
            m = m xor bit
        }
    }

    fun minPossibleSum(count: Int, usedMask: Int): Int {
        if (count == 0) return 0
        var sum = 0
        var picked = 0
        for (d in 1..9) {
            if ((usedMask and digitBit(d)) == 0) {
                sum += d
                picked++
                if (picked == count) return sum
            }
        }
        return 999
    }

    fun maxPossibleSum(count: Int, usedMask: Int): Int {
        if (count == 0) return 0
        var sum = 0
        var picked = 0
        for (d in 9 downTo 1) {
            if ((usedMask and digitBit(d)) == 0) {
                sum += d
                picked++
                if (picked == count) return sum
            }
        }
        return -1
    }
}
