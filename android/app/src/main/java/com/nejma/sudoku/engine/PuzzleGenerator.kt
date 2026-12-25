package com.nejma.sudoku.engine

/**
 * Deterministic seeded puzzle generator for Regular and Killer Sudoku.
 * Always checks uniqueness via [SudokuSolver.hasUniqueSolution].
 */
object PuzzleGenerator {

    /** Generates a full valid 9×9 Latin/Sudoku grid from a seed. */
    fun generateSolvedGrid(rng: SeededRandom): IntArray {
        val board = IntArray(81)
        // Fill the 3 independent diagonal boxes first for fast, well-mixed generation
        val digits = intArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9)
        for (b in 0 until 3) {
            rng.shuffle(digits)
            val br = b * 3
            val bc = b * 3
            for (i in 0 until 9) {
                board[(br + i / 3) * 9 + (bc + i % 3)] = digits[i]
            }
        }
        return SudokuSolver.solveOne(board, random = rng)
            ?: SudokuSolver.solveOne(IntArray(81), random = rng)!!
    }

    /**
     * Attempts to generate a Regular Sudoku puzzle that strictly matches [targetDifficulty]
     * using logical grading only (no clue count grading, no backtracking for grading).
     * Returns null if no exact match is found within [maxAttempts] carvings.
     */
    fun generateRegularOrNull(
        seed: Long,
        targetDifficulty: Difficulty = Difficulty.MEDIUM,
        maxAttempts: Int = 200,
        dailyDateKey: String? = null,
        isLateDaily: Boolean = false
    ): SudokuPuzzle? {
        val masterRng = SeededRandom(seed)
        val useSymmetric = targetDifficulty == Difficulty.EASY || targetDifficulty == Difficulty.MEDIUM

        for (attempt in 0 until maxAttempts) {
            val attemptSeed = (masterRng.nextInt().toLong() shl 32) xor masterRng.nextInt().toLong()
            val rng = SeededRandom(attemptSeed)
            val solution = generateSolvedGrid(rng)
            val candidate = carveMatchingRegular(solution, rng, targetDifficulty, useSymmetric)
                ?: continue
            val (givens, analysis) = candidate
            if (!TechniqueDetector.matchesCumulativeRule(analysis, targetDifficulty)) continue
            if (!SudokuSolver.hasUniqueSolution(givens)) continue

            return SudokuPuzzle(
                id = if (dailyDateKey != null) "daily_$dailyDateKey" else "reg_${targetDifficulty.name}_${attemptSeed.toULong()}",
                mode = GameMode.REGULAR,
                difficulty = analysis.difficulty,
                seed = attemptSeed,
                givens = givens,
                solution = solution,
                dailyDateKey = dailyDateKey,
                hardestTechnique = analysis.hardestTechnique,
                isLateDaily = isLateDaily
            )
        }
        return null
    }

    /**
     * Generates a Regular Sudoku puzzle with strict logical-technique grading and uniqueness verification.
     * Rejects puzzles that miss [targetDifficulty] or fail logical solving.
     */
    fun generateRegular(
        seed: Long,
        targetDifficulty: Difficulty = Difficulty.MEDIUM,
        dailyDateKey: String? = null,
        isLateDaily: Boolean = false
    ): SudokuPuzzle {
        val maxAttempts = when (targetDifficulty) {
            Difficulty.EASY -> 40
            Difficulty.MEDIUM -> 80
            Difficulty.HARD -> 200
            Difficulty.EXPERT -> 400
            Difficulty.LEGENDARY -> 800
        }
        // The first round uses [seed] unchanged, so seeds that already worked give the same puzzle.
        // A failed round moves on to a seed derived from it, so this never throws to the UI.
        var roundSeed = seed
        while (true) {
            val puzzle = generateRegularOrNull(
                seed = roundSeed,
                targetDifficulty = targetDifficulty,
                maxAttempts = maxAttempts,
                dailyDateKey = dailyDateKey,
                isLateDaily = isLateDaily
            )
            if (puzzle != null) return puzzle
            roundSeed += RETRY_SEED_STEP
        }
    }

    private const val RETRY_SEED_STEP = 0x632BE59BD9B4E019L

    private fun gradeGrid(givens: IntArray, solution: IntArray): BoardAnalysis =
        TechniqueDetector.analyzePuzzle(
            SudokuPuzzle(
                id = "grade",
                mode = GameMode.REGULAR,
                difficulty = Difficulty.EASY,
                seed = 0L,
                givens = givens,
                solution = solution
            )
        )

    private fun carveMatchingRegular(
        solution: IntArray,
        rng: SeededRandom,
        target: Difficulty,
        preferSymmetric: Boolean
    ): Pair<IntArray, BoardAnalysis>? {
        val board = solution.clone()
        val removedOrder = mutableListOf<Int>()

        if (preferSymmetric) {
            val pairs = (0 until 41).toMutableList()
            rng.shuffle(pairs)
            for (idx in pairs) {
                val sym = 80 - idx
                val savedA = board[idx]
                val savedB = board[sym]
                if (savedA == 0) continue
                board[idx] = 0
                board[sym] = 0
                if (SudokuSolver.hasUniqueSolution(board)) {
                    removedOrder.add(idx)
                    if (sym != idx) removedOrder.add(sym)
                    // For Gentle, stop as soon as we have a reasonably carved singles-only grid
                    if (target == Difficulty.EASY && removedOrder.size >= 38) {
                        val analysis = gradeGrid(board, solution)
                        if (analysis.solvedLogically && analysis.difficulty == Difficulty.EASY) {
                            return board.clone() to analysis
                        }
                        if (!analysis.solvedLogically || analysis.difficulty.rankOrder > target.rankOrder) {
                            board[idx] = savedA
                            board[sym] = savedB
                            removedOrder.removeAt(removedOrder.lastIndex)
                            if (sym != idx) removedOrder.removeAt(removedOrder.lastIndex)
                            val prevAnalysis = gradeGrid(board, solution)
                            if (prevAnalysis.solvedLogically && prevAnalysis.difficulty == target) {
                                return board.clone() to prevAnalysis
                            }
                            return null
                        }
                    }
                } else {
                    board[idx] = savedA
                    board[sym] = savedB
                }
            }
        } else {
            val cells = (0 until 81).toMutableList()
            rng.shuffle(cells)
            for (idx in cells) {
                val saved = board[idx]
                board[idx] = 0
                if (SudokuSolver.hasUniqueSolution(board)) {
                    removedOrder.add(idx)
                } else {
                    board[idx] = saved
                }
            }
        }

        // Check the carved minimal (or near-minimal) grid first
        val baseAnalysis = gradeGrid(board, solution)
        if (baseAnalysis.solvedLogically && baseAnalysis.difficulty == target) {
            return board.clone() to baseAnalysis
        }

        // If too easy even when minimal, this carving cannot reach the target level
        if (baseAnalysis.solvedLogically && baseAnalysis.difficulty.rankOrder < target.rankOrder) {
            return null
        }

        // Otherwise it's harder than target or unsolved logically: restore removed clues (preserving uniqueness)
        // to see if stepping up produces an exact match.
        val restoreCandidates = removedOrder.toMutableList()
        rng.shuffle(restoreCandidates)
        val probe = board.clone()
        val restoreBudget = if (target == Difficulty.LEGENDARY) 4 else 18
        var restored = 0
        for (idx in restoreCandidates) {
            if (restored >= restoreBudget) break
            probe[idx] = solution[idx]
            restored++
            val analysis = gradeGrid(probe, solution)
            if (analysis.solvedLogically && analysis.difficulty == target) {
                return probe.clone() to analysis
            }
            if (analysis.solvedLogically && analysis.difficulty.rankOrder < target.rankOrder) {
                // Undo this clue restoration and try a different clue
                probe[idx] = 0
            }
        }
        return null
    }

    /**
     * Generates a Killer Sudoku puzzle by partitioning a solved grid into contiguous orthogonal
     * cages with no duplicate digits, then guaranteeing a single unique solution.
     */
    fun generateKiller(
        seed: Long,
        targetDifficulty: Difficulty = Difficulty.MEDIUM,
        dailyDateKey: String? = null,
        isLateDaily: Boolean = false
    ): SudokuPuzzle {
        val rng = SeededRandom(seed xor 0x4B111E8L)
        val solution = generateSolvedGrid(rng)
        val cages = buildCages(solution, rng, targetDifficulty)
        val givens = IntArray(81)

        // Starter givens help keep Easy/Medium approachable and guarantee instant uniqueness
        val starterCount = when (targetDifficulty) {
            Difficulty.EASY -> 18
            Difficulty.MEDIUM -> 10
            Difficulty.HARD -> 4
            Difficulty.EXPERT -> 1
            Difficulty.LEGENDARY -> 0
        }
        val order = (0 until 81).toMutableList()
        rng.shuffle(order)
        for (i in 0 until starterCount.coerceAtMost(81)) {
            val idx = order[i]
            givens[idx] = solution[idx]
        }

        // Keep revealing cells until exactly one solution is PROVEN. A search that runs out of
        // nodes counts as "not proven". Terminates: a fully revealed grid is trivially unique.
        var next = 0
        while (true) {
            val check = SudokuSolver.checkUniqueness(givens, cages, maxNodes = 80_000)
            if (check.isProvenUnique) break
            val other = check.otherThan(solution)
            // Prefer a cell that rules out the alternative solution just found.
            val pick = (if (other != null) {
                order.firstOrNull { givens[it] == 0 && other[it] != solution[it] }
            } else null) ?: run {
                while (next < 81 && givens[order[next]] != 0) next++
                if (next < 81) order[next] else null
            } ?: break
            givens[pick] = solution[pick]
        }

        // The hint engine must be able to finish every Killer, so no player gets stranded.
        for (idx in order) {
            val probe = SudokuPuzzle(
                id = "probe", mode = GameMode.KILLER, difficulty = targetDifficulty,
                seed = seed, givens = givens, solution = solution, cages = cages
            )
            if (TechniqueDetector.analyzePuzzle(probe).solvedLogically) break
            if (givens[idx] == 0) givens[idx] = solution[idx]
        }

        return SudokuPuzzle(
            id = if (dailyDateKey != null) "daily_killer_$dailyDateKey" else "kil_${targetDifficulty.name}_${seed.toULong()}",
            mode = GameMode.KILLER,
            difficulty = targetDifficulty,
            seed = seed,
            givens = givens,
            solution = solution,
            cages = cages,
            dailyDateKey = dailyDateKey,
            isLateDaily = isLateDaily
        )
    }

    /**
     * Weekday schedule for daily puzzles (Monday to Sunday):
     * Mon Gentle, Tue Crafted, Wed Intricate, Thu Masterful, Fri Legendary, Sat Masterful, Sun Intricate.
     */
    fun dailyDifficultyForDate(year: Int, month: Int, day: Int): Difficulty {
        val epochDay = epochDayFromDate(year, month, day)
        val weekday = (((epochDay + 3L) % 7L) + 7L).toInt() % 7 // 0=Mon .. 6=Sun
        return when (weekday) {
            0 -> Difficulty.EASY       // Monday: Gentle
            1 -> Difficulty.MEDIUM     // Tuesday: Crafted
            2 -> Difficulty.HARD       // Wednesday: Intricate
            3 -> Difficulty.EXPERT     // Thursday: Masterful
            4 -> Difficulty.LEGENDARY  // Friday: Legendary
            5 -> Difficulty.EXPERT     // Saturday: Masterful
            else -> Difficulty.HARD    // Sunday: Intricate
        }
    }

    /** Daily puzzles are Regular only, with difficulty set by weekday. */
    fun dailyPairForDate(year: Int, month: Int, day: Int): Pair<GameMode, Difficulty> =
        GameMode.REGULAR to dailyDifficultyForDate(year, month, day)

    /** Pure proleptic Gregorian epoch day (Howard Hinnant's civil-to-days algorithm). */
    fun epochDayFromDate(year: Int, month: Int, day: Int): Long {
        val y = if (month <= 2) year - 1L else year.toLong()
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val m = month.toLong()
        val doy = (153 * (if (m > 2) m - 3 else m + 9) + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    /** Generates the Regular daily puzzle deterministic from the local calendar date. */
    fun generateDaily(year: Int, month: Int, day: Int, isLate: Boolean = false): SudokuPuzzle {
        val dateKey = SeededRandom.dateKey(year, month, day)
        val seed = SeededRandom.seedFromDate(year, month, day)
        val diff = dailyDifficultyForDate(year, month, day)
        return generateRegular(seed, diff, dailyDateKey = dateKey, isLateDaily = isLate)
    }

    private fun buildCages(
        solution: IntArray,
        rng: SeededRandom,
        difficulty: Difficulty
    ): List<KillerCage> {
        val assigned = IntArray(81) { -1 }
        val cages = mutableListOf<KillerCage>()
        val maxCageSize = when (difficulty) {
            Difficulty.EASY -> 3
            Difficulty.MEDIUM -> 4
            Difficulty.HARD -> 4
            Difficulty.EXPERT -> 5
            Difficulty.LEGENDARY -> 5
        }
        val order = (0 until 81).toMutableList()
        rng.shuffle(order)

        for (start in order) {
            if (assigned[start] != -1) continue
            val cageId = cages.size
            val desiredSize = 2 + rng.nextInt(maxCageSize - 1) // 2..maxCageSize
            val members = mutableListOf(start)
            val usedDigits = mutableSetOf(solution[start])
            assigned[start] = cageId

            while (members.size < desiredSize) {
                val frontier = mutableListOf<Int>()
                for (m in members) {
                    val r = m / 9
                    val c = m % 9
                    val dirs = arrayOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
                    for ((nr, nc) in dirs) {
                        if (nr in 0..8 && nc in 0..8) {
                            val nIdx = nr * 9 + nc
                            if (assigned[nIdx] == -1 && solution[nIdx] !in usedDigits && nIdx !in frontier) {
                                frontier.add(nIdx)
                            }
                        }
                    }
                }
                if (frontier.isEmpty()) break
                val pick = frontier[rng.nextInt(frontier.size)]
                assigned[pick] = cageId
                usedDigits.add(solution[pick])
                members.add(pick)
            }

            // Try to merge lone 1-cell orphans into an adjacent compatible cage
            if (members.size == 1 && cages.isNotEmpty() && difficulty != Difficulty.EASY) {
                val r = start / 9
                val c = start % 9
                val d = solution[start]
                val dirs = arrayOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
                var merged = false
                for ((nr, nc) in dirs) {
                    if (nr !in 0..8 || nc !in 0..8) continue
                    val nCageId = assigned[nr * 9 + nc]
                    if (nCageId in cages.indices) {
                        val target = cages[nCageId]
                        if (target.cells.size < 5 && target.cells.none { solution[it] == d }) {
                            val updatedCells = (target.cells + start).sorted()
                            cages[nCageId] = target.copy(
                                cells = updatedCells,
                                sum = target.sum + d
                            )
                            assigned[start] = nCageId
                            merged = true
                            break
                        }
                    }
                }
                if (merged) continue
            }

            val sum = members.sumOf { solution[it] }
            cages.add(
                KillerCage(
                    id = cageId,
                    sum = sum,
                    cells = members.sorted(),
                    patternIndex = cageId % 4
                )
            )
        }
        return cages
    }
}
