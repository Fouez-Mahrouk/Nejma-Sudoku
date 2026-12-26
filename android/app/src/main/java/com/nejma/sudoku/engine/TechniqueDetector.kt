package com.nejma.sudoku.engine

/**
 * Pure human-logic technique detector for 3-level hints and difficulty grading.
 * Detects: Naked/Hidden Singles, Locked Candidates (Pointing/Claiming),
 * Naked/Hidden Pairs/Triples/Quads, X-Wing, Skyscraper, 2-String Kite,
 * XY-Wing, Swordfish, Forcing Chains, and Killer Cage Singles.
 */
object TechniqueDetector {

    /**
     * Explicit grading tier table for Regular Sudoku (cumulative: 1..5).
     * Any technique not present in this map (e.g. KILLER_SUM) is excluded from Regular grading.
     */
    val REGULAR_TECHNIQUE_TIER: Map<Technique, Int> = mapOf(
        Technique.NAKED_SINGLE to 1,
        Technique.HIDDEN_SINGLE to 1,
        Technique.POINTING to 2,
        Technique.CLAIMING to 2,
        Technique.NAKED_PAIR to 2,
        Technique.HIDDEN_PAIR to 2,
        Technique.NAKED_TRIPLE to 3,
        Technique.HIDDEN_TRIPLE to 3,
        Technique.NAKED_QUAD to 3,
        Technique.HIDDEN_QUAD to 3,
        Technique.X_WING to 3,
        Technique.XY_WING to 4,
        Technique.SWORDFISH to 4,
        Technique.SKYSCRAPER to 4,
        Technique.TWO_STRING_KITE to 4,
        Technique.FORCING_CHAIN to 5
    )

    /**
     * Minimum amount of real work a newly generated Regular puzzle must ask for, on top of the
     * level's technique rule. "Advanced" means every step that is not a single.
     */
    fun meetsHardness(analysis: BoardAnalysis, target: Difficulty): Boolean {
        fun steps(tier: Int) = analysis.techniqueCounts.entries
            .filter { REGULAR_TECHNIQUE_TIER[it.key] == tier }
            .sumOf { it.value }
        val advanced = steps(2) + steps(3) + steps(4) + steps(5)
        return when (target) {
            Difficulty.EASY -> advanced == 0 // the clue count is set by the generator
            Difficulty.MEDIUM -> steps(2) >= 4
            Difficulty.HARD -> steps(3) >= 1 && advanced >= 5
            Difficulty.EXPERT -> steps(4) >= 2 && advanced >= 8
            Difficulty.LEGENDARY -> steps(5) >= 6
        }
    }

    /** True iff [analysis] solved logically and satisfies the exact cumulative rule for [target]. */
    fun matchesCumulativeRule(analysis: BoardAnalysis, target: Difficulty): Boolean {
        if (!analysis.solvedLogically) return false
        val maxTier = target.rankOrder
        val gradedEntries = analysis.techniqueCounts.entries.filter { (t, c) ->
            c > 0 && t in REGULAR_TECHNIQUE_TIER
        }
        if (gradedEntries.isEmpty()) return false
        val allWithinTier = gradedEntries.all { (t, _) -> (REGULAR_TECHNIQUE_TIER[t] ?: Int.MAX_VALUE) <= maxTier }
        val hasTargetTier = gradedEntries.any { (t, _) -> REGULAR_TECHNIQUE_TIER[t] == maxTier }
        return allWithinTier && hasTargetTier && analysis.difficulty == target
    }

    /** True if the player has filled at least one candidate note on an empty cell. */
    fun hasAnyPlayerNotes(grid: IntArray, notes: Array<Int>): Boolean =
        (0 until 81).any { grid[it] == 0 && notes[it] != 0 }

    /**
     * Resolves the effective candidate masks. Returns `(candidates, usesEngineCandidates)`.
     * With a [solution]: starts from engine candidates and narrows a cell to the player's notes
     * only when those notes still contain its correct digit, so unfinished or wrong notes are ignored.
     * Without a [solution] (boards of unknown answer): uses the notes as written.
     */
    fun resolveCandidates(
        grid: IntArray,
        notes: Array<Int>,
        cages: List<KillerCage> = emptyList(),
        solution: IntArray? = null
    ): Pair<IntArray, Boolean> {
        if (solution == null) {
            return if (hasAnyPlayerNotes(grid, notes)) {
                IntArray(81) { i -> if (grid[i] == 0) notes[i] else 0 } to false
            } else {
                SudokuSolver.computeCandidates(grid, cages) to true
            }
        }
        val cand = SudokuSolver.computeCandidates(grid, cages)
        var usedNotes = false
        for (i in 0 until 81) {
            if (grid[i] != 0 || notes[i] == 0) continue
            val truth = SudokuSolver.digitBit(solution[i])
            val narrowed = cand[i] and notes[i]
            if ((narrowed and truth) != 0) {
                cand[i] = narrowed
                usedNotes = true
            }
        }
        return cand to !usedNotes
    }

    /** Finds the simplest actionable hint for the player's board. */
    fun findNextHintForPlayer(
        grid: IntArray,
        notes: Array<Int>,
        cages: List<KillerCage> = emptyList(),
        solution: IntArray? = null
    ): HintStep? {
        val (cand, usesEngine) = resolveCandidates(grid, notes, cages, solution)
        return findNextHint(
            grid = grid,
            cages = cages,
            candidatesOverride = cand,
            usesEngineCandidates = usesEngine
        )
    }

    /**
     * Finds the simplest actionable human technique step for the current [grid]
     * (and optional [candidatesOverride] when the player uses manual notes).
     */
    fun findNextHint(
        grid: IntArray,
        cages: List<KillerCage> = emptyList(),
        candidatesOverride: IntArray? = null,
        usesEngineCandidates: Boolean = false
    ): HintStep? {
        val engineFlag = candidatesOverride == null || usesEngineCandidates
        val rawCand = candidatesOverride?.clone() ?: SudokuSolver.computeCandidates(grid, cages)
        val cand = IntArray(81) { i -> if (grid[i] == 0) rawCand[i] else 0 }
        val finders = ArrayList<() -> HintStep?>(18).apply {
            if (cages.isNotEmpty()) add { findKillerSingle(grid, cages) }
            add { findNakedSingle(grid, cand, engineFlag) }
            add { findHiddenSingle(grid, cand, engineFlag) }
            add { findPointing(grid, cand, engineFlag) }
            add { findClaiming(grid, cand, engineFlag) }
            add { findNakedPair(grid, cand, engineFlag) }
            add { findHiddenPair(grid, cand, engineFlag) }
            add { findNakedTriple(grid, cand, engineFlag) }
            add { findHiddenTriple(grid, cand, engineFlag) }
            add { AdvancedTechniqueDetectors.findNakedQuad(grid, cand, engineFlag) }
            add { AdvancedTechniqueDetectors.findHiddenQuad(grid, cand, engineFlag) }
            add { findXWing(grid, cand, engineFlag) }
            add { findXYWing(grid, cand, engineFlag) }
            add { findSwordfish(grid, cand, engineFlag) }
            add { AdvancedTechniqueDetectors.findColumnSwordfish(grid, cand, engineFlag) }
            add { AdvancedTechniqueDetectors.findSkyscraper(grid, cand, engineFlag) }
            add { AdvancedTechniqueDetectors.findTwoStringKite(grid, cand, engineFlag) }
            add { AdvancedTechniqueDetectors.findForcingChain(grid, cand, engineFlag) }
        }
        for (finder in finders) {
            val step = finder() ?: continue
            if (step.hasEffect(grid, cand)) return step
        }
        return null
    }

    /**
     * Grades a puzzle's difficulty strictly by cumulative logical techniques:
     * restarts from the easiest available technique after every step (no clue count, no backtracking).
     * For Regular puzzles, only techniques in [REGULAR_TECHNIQUE_TIER] count toward grading.
     */
    fun analyzePuzzle(puzzle: SudokuPuzzle): BoardAnalysis {
        val board = puzzle.givens.clone()
        val cages = if (puzzle.mode == GameMode.REGULAR) emptyList() else puzzle.cages
        val cand = SudokuSolver.computeCandidates(board, cages)
        val counts = linkedMapOf<Technique, Int>()
        var hardest = Technique.NAKED_SINGLE
        var maxTier = 1

        var progress = true
        var guard = 0
        while (progress && guard < 1000 && board.any { it == 0 }) {
            guard++
            progress = false
            // Always restarts from the easiest technique on every iteration
            val step = findNextHint(board, cages, cand) ?: break
            counts[step.technique] = (counts[step.technique] ?: 0) + 1
            val gradedTier = if (puzzle.mode == GameMode.REGULAR) {
                REGULAR_TECHNIQUE_TIER[step.technique]
            } else {
                step.technique.tier
            }
            if (gradedTier != null) {
                if (gradedTier > maxTier ||
                    (gradedTier == maxTier && step.technique.ordinal > hardest.ordinal)
                ) {
                    maxTier = gradedTier
                    hardest = step.technique
                }
            }
            if (step.placements.isNotEmpty()) {
                for ((cell, digit) in step.placements) {
                    if (cell in 0..80 && digit in 1..9 && board[cell] == 0) {
                        board[cell] = digit
                        cand[cell] = 0
                        val bit = SudokuSolver.digitBit(digit)
                        for (p in SudokuSolver.PEERS[cell]) {
                            cand[p] = cand[p] and bit.inv()
                        }
                        progress = true
                    }
                }
                if (progress && cages.isNotEmpty()) {
                    KillerEngine.pruneCandidatesByCages(board, cand, cages)
                }
            } else if (step.eliminations.isNotEmpty()) {
                var removedAny = false
                for ((cell, digits) in step.eliminations) {
                    for (d in digits) {
                        val bit = SudokuSolver.digitBit(d)
                        if ((cand[cell] and bit) != 0) {
                            cand[cell] = cand[cell] and bit.inv()
                            removedAny = true
                        }
                    }
                }
                progress = removedAny
            }
        }

        val solvedLogically = board.none { it == 0 }
        val difficulty = when (maxTier) {
            1 -> Difficulty.EASY
            2 -> Difficulty.MEDIUM
            3 -> Difficulty.HARD
            4 -> Difficulty.EXPERT
            else -> Difficulty.LEGENDARY
        }
        return BoardAnalysis(difficulty, hardest, counts, solvedLogically)
    }

    private fun houseName(houseIdx: Int): String = when {
        houseIdx < 9 -> "Row ${houseIdx + 1}"
        houseIdx < 18 -> "Column ${houseIdx - 8}"
        else -> "Box ${houseIdx - 17}"
    }

    private fun cellLabel(idx: Int): String = CellPos.fromIndex(idx).toLabel()

    private fun allEmptiesNoted(grid: IntArray, cand: IntArray, cells: IntArray): Boolean {
        for (cell in cells) {
            if (grid[cell] == 0 && cand[cell] == 0) return false
        }
        return true
    }

    private fun findKillerSingle(grid: IntArray, cages: List<KillerCage>): HintStep? {
        for (cage in cages) {
            val empties = cage.cells.filter { grid[it] == 0 }
            if (empties.size == 1) {
                val cell = empties[0]
                val usedSum = cage.cells.sumOf { grid[it] }
                val digit = cage.sum - usedSum
                if (digit in 1..9) {
                    return HintStep(
                        technique = Technique.KILLER_SUM,
                        level1Nudge = "One cage is almost complete. Look around ${cellLabel(cell)}.",
                        level2Guidance = "Cage Sum: Check the ${cage.sum}-cage containing ${cellLabel(cell)}.",
                        level3Explanation = "Only ${cellLabel(cell)} remains in the ${cage.sum}-cage. Since the other cells sum to $usedSum, ${cellLabel(cell)} must be $digit.",
                        primaryCells = listOf(cell),
                        secondaryCells = cage.cells.filter { it != cell },
                        focusHouseCells = cage.cells,
                        arrows = cage.cells.filter { it != cell }.map { HintArrow(it, cell) },
                        candidateMarks = listOf(CandidateMark(cell, digit)),
                        placementCell = cell,
                        placementDigit = digit,
                        placements = mapOf(cell to digit),
                        usesEngineCandidates = false
                    )
                }
            }
        }
        return null
    }

    private fun findNakedSingle(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for (i in 0 until 81) {
            if (grid[i] != 0) continue
            if (SudokuSolver.maskCount(cand[i]) == 1) {
                val d = SudokuSolver.maskToDigits(cand[i]).first()
                val r = i / 9
                val c = i % 9
                val b = SudokuSolver.boxOf(i)
                return HintStep(
                    technique = Technique.NAKED_SINGLE,
                    level1Nudge = "Look closely at Row ${r + 1}, Column ${c + 1} (Box ${b + 1}).",
                    level2Guidance = "Naked Single: Cell ${cellLabel(i)} has only one legal digit left.",
                    level3Explanation = "Every other digit from 1–9 is already ruled out by ${cellLabel(i)}'s row, column, or box. Place $d in ${cellLabel(i)}.",
                    primaryCells = listOf(i),
                    focusHouseCells = SudokuSolver.ROWS[r].toList() + SudokuSolver.COLS[c].toList(),
                    candidateMarks = listOf(CandidateMark(i, d)),
                    placementCell = i,
                    placementDigit = d,
                    placements = mapOf(i to d),
                    usesEngineCandidates = usesEngineCandidates
                )
            }
        }
        return null
    }

    private fun findHiddenSingle(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for ((hIdx, house) in SudokuSolver.ALL_HOUSES.withIndex()) {
            if (!allEmptiesNoted(grid, cand, house)) continue
            for (d in 1..9) {
                val bit = SudokuSolver.digitBit(d)
                var count = 0
                var target = -1
                for (cell in house) {
                    if (grid[cell] == d) {
                        count = 99
                        break
                    }
                    if (grid[cell] == 0 && (cand[cell] and bit) != 0) {
                        count++
                        target = cell
                    }
                }
                if (count == 1 && target != -1) {
                    val hName = houseName(hIdx)
                    return HintStep(
                        technique = Technique.HIDDEN_SINGLE,
                        level1Nudge = "Scan $hName for a digit that has only one remaining home.",
                        level2Guidance = "Hidden Single: Check where $d can still go in $hName.",
                        level3Explanation = "In $hName, $d is blocked from every other empty cell. So ${cellLabel(target)} must be $d.",
                        primaryCells = listOf(target),
                        focusHouseCells = house.toList(),
                        candidateMarks = listOf(CandidateMark(target, d)),
                        placementCell = target,
                        placementDigit = d,
                        placements = mapOf(target to d),
                        usesEngineCandidates = usesEngineCandidates
                    )
                }
            }
        }
        return null
    }

    private fun findNakedPair(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for ((hIdx, house) in SudokuSolver.ALL_HOUSES.withIndex()) {
            val pairCells = house.filter { grid[it] == 0 && SudokuSolver.maskCount(cand[it]) == 2 }
            for (i in pairCells.indices) {
                for (j in i + 1 until pairCells.size) {
                    val a = pairCells[i]
                    val b = pairCells[j]
                    if (cand[a] == cand[b]) {
                        val pairMask = cand[a]
                        val elims = linkedMapOf<Int, List<Int>>()
                        for (cell in house) {
                            if (cell == a || cell == b || grid[cell] != 0) continue
                            val overlap = cand[cell] and pairMask
                            if (overlap != 0) elims[cell] = SudokuSolver.maskToDigits(overlap)
                        }
                        if (elims.isNotEmpty()) {
                            val digits = SudokuSolver.maskToDigits(pairMask)
                            val hName = houseName(hIdx)
                            return HintStep(
                                technique = Technique.NAKED_PAIR,
                                level1Nudge = "Two cells in $hName share the exact same pair of options.",
                                level2Guidance = "Naked Pair: Look at ${cellLabel(a)} and ${cellLabel(b)} in $hName.",
                                level3Explanation = "${cellLabel(a)} and ${cellLabel(b)} can only be ${digits.joinToString("/")}. That locks those two digits in place, removing them from ${elims.keys.joinToString(", ") { cellLabel(it) }}.",
                                primaryCells = listOf(a, b),
                                secondaryCells = elims.keys.toList(),
                                focusHouseCells = house.toList(),
                                arrows = elims.keys.map { HintArrow(a, it, isElimination = true) },
                                candidateMarks = digits.flatMap { d -> listOf(CandidateMark(a, d), CandidateMark(b, d)) } +
                                    elims.flatMap { (c, ds) -> ds.map { CandidateMark(c, it, isElimination = true) } },
                                eliminations = elims,
                                usesEngineCandidates = usesEngineCandidates
                            )
                        }
                    }
                }
            }
        }
        return null
    }

    private fun findHiddenPair(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for ((hIdx, house) in SudokuSolver.ALL_HOUSES.withIndex()) {
            if (!allEmptiesNoted(grid, cand, house)) continue
            val digitCells = Array(10) { mutableListOf<Int>() }
            for (cell in house) {
                if (grid[cell] != 0 || cand[cell] == 0) continue
                for (d in 1..9) {
                    if ((cand[cell] and SudokuSolver.digitBit(d)) != 0) digitCells[d].add(cell)
                }
            }
            val twoSpotDigits = (1..9).filter { digitCells[it].size == 2 }
            for (i in twoSpotDigits.indices) {
                for (j in i + 1 until twoSpotDigits.size) {
                    val d1 = twoSpotDigits[i]
                    val d2 = twoSpotDigits[j]
                    if (digitCells[d1] == digitCells[d2]) {
                        val a = digitCells[d1][0]
                        val b = digitCells[d1][1]
                        val keepMask = SudokuSolver.digitBit(d1) or SudokuSolver.digitBit(d2)
                        val elims = linkedMapOf<Int, List<Int>>()
                        if (grid[a] == 0 && (cand[a] and keepMask.inv()) != 0) {
                            elims[a] = SudokuSolver.maskToDigits(cand[a] and keepMask.inv())
                        }
                        if (grid[b] == 0 && (cand[b] and keepMask.inv()) != 0) {
                            elims[b] = SudokuSolver.maskToDigits(cand[b] and keepMask.inv())
                        }
                        if (elims.isNotEmpty()) {
                            val hName = houseName(hIdx)
                            return HintStep(
                                technique = Technique.HIDDEN_PAIR,
                                level1Nudge = "In $hName, two digits only fit inside the same two cells.",
                                level2Guidance = "Hidden Pair: Trace $d1 and $d2 in $hName.",
                                level3Explanation = "$d1 and $d2 can only appear in ${cellLabel(a)} and ${cellLabel(b)} inside $hName, so all other candidates can be cleared from those two cells.",
                                primaryCells = listOf(a, b),
                                focusHouseCells = house.toList(),
                                candidateMarks = listOf(
                                    CandidateMark(a, d1), CandidateMark(a, d2),
                                    CandidateMark(b, d1), CandidateMark(b, d2)
                                ) + elims.flatMap { (c, ds) -> ds.map { CandidateMark(c, it, isElimination = true) } },
                                eliminations = elims,
                                usesEngineCandidates = usesEngineCandidates
                            )
                        }
                    }
                }
            }
        }
        return null
    }

    private fun findPointing(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for (b in 0 until 9) {
            val box = SudokuSolver.BOXES[b]
            if (!allEmptiesNoted(grid, cand, box)) continue
            for (d in 1..9) {
                val bit = SudokuSolver.digitBit(d)
                val cells = box.filter { grid[it] == 0 && (cand[it] and bit) != 0 }
                if (cells.size !in 2..3) continue
                val rows = cells.map { it / 9 }.toSet()
                if (rows.size == 1) {
                    val r = rows.first()
                    val elims = SudokuSolver.ROWS[r]
                        .filter { it !in cells && grid[it] == 0 && (cand[it] and bit) != 0 }
                        .associateWith { listOf(d) }
                    if (elims.isNotEmpty()) {
                        return HintStep(
                            technique = Technique.POINTING,
                            level1Nudge = "Check how digit $d lines up inside Box ${b + 1}.",
                            level2Guidance = "Pointing Pair/Triple: In Box ${b + 1}, $d is confined to Row ${r + 1}.",
                            level3Explanation = "Because $d in Box ${b + 1} must sit in Row ${r + 1} (${cells.joinToString(", ") { cellLabel(it) }}), you can eliminate $d from the rest of Row ${r + 1}.",
                            primaryCells = cells,
                            secondaryCells = elims.keys.toList(),
                            focusHouseCells = box.toList(),
                            arrows = elims.keys.map { HintArrow(cells.first(), it, isElimination = true) },
                            candidateMarks = cells.map { CandidateMark(it, d) } +
                                elims.keys.map { CandidateMark(it, d, isElimination = true) },
                            eliminations = elims,
                            usesEngineCandidates = usesEngineCandidates
                        )
                    }
                }
                val cols = cells.map { it % 9 }.toSet()
                if (cols.size == 1) {
                    val c = cols.first()
                    val elims = SudokuSolver.COLS[c]
                        .filter { it !in cells && grid[it] == 0 && (cand[it] and bit) != 0 }
                        .associateWith { listOf(d) }
                    if (elims.isNotEmpty()) {
                        return HintStep(
                            technique = Technique.POINTING,
                            level1Nudge = "Check how digit $d aligns inside Box ${b + 1}.",
                            level2Guidance = "Pointing Pair/Triple: In Box ${b + 1}, $d is confined to Column ${c + 1}.",
                            level3Explanation = "Because $d in Box ${b + 1} must sit in Column ${c + 1} (${cells.joinToString(", ") { cellLabel(it) }}), you can eliminate $d from the rest of Column ${c + 1}.",
                            primaryCells = cells,
                            secondaryCells = elims.keys.toList(),
                            focusHouseCells = box.toList(),
                            arrows = elims.keys.map { HintArrow(cells.first(), it, isElimination = true) },
                            candidateMarks = cells.map { CandidateMark(it, d) } +
                                elims.keys.map { CandidateMark(it, d, isElimination = true) },
                            eliminations = elims,
                            usesEngineCandidates = usesEngineCandidates
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findClaiming(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for (hIdx in 0 until 18) {
            val house = SudokuSolver.ALL_HOUSES[hIdx]
            if (!allEmptiesNoted(grid, cand, house)) continue
            for (d in 1..9) {
                val bit = SudokuSolver.digitBit(d)
                val cells = house.filter { grid[it] == 0 && (cand[it] and bit) != 0 }
                if (cells.size !in 2..3) continue
                val boxes = cells.map { SudokuSolver.boxOf(it) }.toSet()
                if (boxes.size == 1) {
                    val b = boxes.first()
                    val elims = SudokuSolver.BOXES[b]
                        .filter { it !in cells && grid[it] == 0 && (cand[it] and bit) != 0 }
                        .associateWith { listOf(d) }
                    if (elims.isNotEmpty()) {
                        val hName = houseName(hIdx)
                        return HintStep(
                            technique = Technique.CLAIMING,
                            level1Nudge = "In $hName, a digit only fits inside one 3×3 box.",
                            level2Guidance = "Box–Line Claiming: $d in $hName claims Box ${b + 1}.",
                            level3Explanation = "Every candidate for $d in $hName lies inside Box ${b + 1}, so $d can be removed from all other cells in Box ${b + 1}.",
                            primaryCells = cells,
                            secondaryCells = elims.keys.toList(),
                            focusHouseCells = house.toList(),
                            arrows = elims.keys.map { HintArrow(cells.first(), it, isElimination = true) },
                            candidateMarks = cells.map { CandidateMark(it, d) } +
                                elims.keys.map { CandidateMark(it, d, isElimination = true) },
                            eliminations = elims,
                            usesEngineCandidates = usesEngineCandidates
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findNakedTriple(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for ((hIdx, house) in SudokuSolver.ALL_HOUSES.withIndex()) {
            val opts = house.filter { grid[it] == 0 && SudokuSolver.maskCount(cand[it]) in 2..3 }
            if (opts.size < 3) continue
            for (i in 0 until opts.size - 2) {
                for (j in i + 1 until opts.size - 1) {
                    for (k in j + 1 until opts.size) {
                        val a = opts[i]; val b = opts[j]; val c = opts[k]
                        val union = cand[a] or cand[b] or cand[c]
                        if (SudokuSolver.maskCount(union) == 3) {
                            val tripleSet = setOf(a, b, c)
                            val elims = linkedMapOf<Int, List<Int>>()
                            for (cell in house) {
                                if (cell in tripleSet || grid[cell] != 0) continue
                                val ov = cand[cell] and union
                                if (ov != 0) elims[cell] = SudokuSolver.maskToDigits(ov)
                            }
                            if (elims.isNotEmpty()) {
                                val digits = SudokuSolver.maskToDigits(union)
                                val hName = houseName(hIdx)
                                return HintStep(
                                    technique = Technique.NAKED_TRIPLE,
                                    level1Nudge = "Look for three cells in $hName that together hold only three digits.",
                                    level2Guidance = "Naked Triple: Check ${cellLabel(a)}, ${cellLabel(b)}, and ${cellLabel(c)}.",
                                    level3Explanation = "Those three cells collectively contain only {${digits.joinToString(", ")}}, so those digits cannot appear elsewhere in $hName.",
                                    primaryCells = listOf(a, b, c),
                                    secondaryCells = elims.keys.toList(),
                                    focusHouseCells = house.toList(),
                                    candidateMarks = elims.flatMap { (cell, ds) -> ds.map { CandidateMark(cell, it, isElimination = true) } },
                                    eliminations = elims,
                                    usesEngineCandidates = usesEngineCandidates
                                )
                            }
                        }
                    }
                }
            }
        }
        return null
    }

    private fun findHiddenTriple(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for ((hIdx, house) in SudokuSolver.ALL_HOUSES.withIndex()) {
            if (!allEmptiesNoted(grid, cand, house)) continue
            val digitMask = IntArray(10)
            for (cell in house) {
                if (grid[cell] != 0 || cand[cell] == 0) continue
                for (d in 1..9) {
                    if ((cand[cell] and SudokuSolver.digitBit(d)) != 0) {
                        digitMask[d] = digitMask[d] or (1 shl house.indexOf(cell))
                    }
                }
            }
            val viable = (1..9).filter { Integer.bitCount(digitMask[it]) in 2..3 }
            if (viable.size < 3) continue
            for (i in 0 until viable.size - 2) {
                for (j in i + 1 until viable.size - 1) {
                    for (k in j + 1 until viable.size) {
                        val d1 = viable[i]; val d2 = viable[j]; val d3 = viable[k]
                        val posUnion = digitMask[d1] or digitMask[d2] or digitMask[d3]
                        if (Integer.bitCount(posUnion) == 3) {
                            val keep = SudokuSolver.digitBit(d1) or SudokuSolver.digitBit(d2) or SudokuSolver.digitBit(d3)
                            val primary = mutableListOf<Int>()
                            val elims = linkedMapOf<Int, List<Int>>()
                            for (pos in 0 until 9) {
                                if ((posUnion and (1 shl pos)) != 0) {
                                    val cell = house[pos]
                                    primary.add(cell)
                                    val rem = if (grid[cell] == 0) cand[cell] and keep.inv() else 0
                                    if (rem != 0) elims[cell] = SudokuSolver.maskToDigits(rem)
                                }
                            }
                            if (elims.isNotEmpty()) {
                                val hName = houseName(hIdx)
                                return HintStep(
                                    technique = Technique.HIDDEN_TRIPLE,
                                    level1Nudge = "Three digits inside $hName are squeezed into only three cells.",
                                    level2Guidance = "Hidden Triple: Trace $d1, $d2, and $d3 in $hName.",
                                    level3Explanation = "Digits $d1, $d2, and $d3 only appear in ${primary.joinToString(", ") { cellLabel(it) }}, so remove all other candidates from those three cells.",
                                    primaryCells = primary,
                                    focusHouseCells = house.toList(),
                                    candidateMarks = elims.flatMap { (cell, ds) -> ds.map { CandidateMark(cell, it, isElimination = true) } },
                                    eliminations = elims,
                                    usesEngineCandidates = usesEngineCandidates
                                )
                            }
                        }
                    }
                }
            }
        }
        return null
    }

    private fun findXWing(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for (d in 1..9) {
            val bit = SudokuSolver.digitBit(d)
            // Row-based X-Wing
            val rowCols = Array(9) { r ->
                if (!allEmptiesNoted(grid, cand, SudokuSolver.ROWS[r])) emptyList()
                else (0..8).filter { c -> grid[r * 9 + c] == 0 && (cand[r * 9 + c] and bit) != 0 }
            }
            val twoRows = (0..8).filter { rowCols[it].size == 2 }
            for (i in twoRows.indices) {
                for (j in i + 1 until twoRows.size) {
                    val r1 = twoRows[i]; val r2 = twoRows[j]
                    if (rowCols[r1] == rowCols[r2]) {
                        val c1 = rowCols[r1][0]; val c2 = rowCols[r1][1]
                        val corners = listOf(r1 * 9 + c1, r1 * 9 + c2, r2 * 9 + c1, r2 * 9 + c2)
                        val elims = linkedMapOf<Int, List<Int>>()
                        for (c in listOf(c1, c2)) {
                            for (r in 0..8) {
                                if (r == r1 || r == r2) continue
                                val cell = r * 9 + c
                                if (grid[cell] == 0 && (cand[cell] and bit) != 0) elims[cell] = listOf(d)
                            }
                        }
                        if (elims.isNotEmpty()) {
                            return HintStep(
                                technique = Technique.X_WING,
                                level1Nudge = "Notice a rectangle pattern for digit $d across two rows.",
                                level2Guidance = "X-Wing: Look at Rows ${r1 + 1} and ${r2 + 1} for digit $d.",
                                level3Explanation = "In Rows ${r1 + 1} and ${r2 + 1}, $d only lives in Columns ${c1 + 1} and ${c2 + 1}. So $d must occupy those columns there and can be eliminated from every other row in Columns ${c1 + 1} and ${c2 + 1}.",
                                primaryCells = corners,
                                secondaryCells = elims.keys.toList(),
                                arrows = listOf(
                                    HintArrow(corners[0], corners[3]),
                                    HintArrow(corners[1], corners[2])
                                ),
                                candidateMarks = corners.map { CandidateMark(it, d) } +
                                    elims.keys.map { CandidateMark(it, d, isElimination = true) },
                                eliminations = elims,
                                usesEngineCandidates = usesEngineCandidates
                            )
                        }
                    }
                }
            }
            // Column-based X-Wing
            val colRows = Array(9) { c ->
                if (!allEmptiesNoted(grid, cand, SudokuSolver.COLS[c])) emptyList()
                else (0..8).filter { r -> grid[r * 9 + c] == 0 && (cand[r * 9 + c] and bit) != 0 }
            }
            val twoCols = (0..8).filter { colRows[it].size == 2 }
            for (i in twoCols.indices) {
                for (j in i + 1 until twoCols.size) {
                    val c1 = twoCols[i]; val c2 = twoCols[j]
                    if (colRows[c1] == colRows[c2]) {
                        val r1 = colRows[c1][0]; val r2 = colRows[c1][1]
                        val corners = listOf(r1 * 9 + c1, r1 * 9 + c2, r2 * 9 + c1, r2 * 9 + c2)
                        val elims = linkedMapOf<Int, List<Int>>()
                        for (r in listOf(r1, r2)) {
                            for (c in 0..8) {
                                if (c == c1 || c == c2) continue
                                val cell = r * 9 + c
                                if (grid[cell] == 0 && (cand[cell] and bit) != 0) elims[cell] = listOf(d)
                            }
                        }
                        if (elims.isNotEmpty()) {
                            return HintStep(
                                technique = Technique.X_WING,
                                level1Nudge = "Notice a rectangle pattern for digit $d across two columns.",
                                level2Guidance = "X-Wing: Look at Columns ${c1 + 1} and ${c2 + 1} for digit $d.",
                                level3Explanation = "In Columns ${c1 + 1} and ${c2 + 1}, $d only appears in Rows ${r1 + 1} and ${r2 + 1}, eliminating $d from the rest of Rows ${r1 + 1} and ${r2 + 1}.",
                                primaryCells = corners,
                                secondaryCells = elims.keys.toList(),
                                arrows = listOf(
                                    HintArrow(corners[0], corners[3]),
                                    HintArrow(corners[1], corners[2])
                                ),
                                candidateMarks = corners.map { CandidateMark(it, d) } +
                                    elims.keys.map { CandidateMark(it, d, isElimination = true) },
                                eliminations = elims,
                                usesEngineCandidates = usesEngineCandidates
                            )
                        }
                    }
                }
            }
        }
        return null
    }

    private fun findXYWing(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        val biValues = (0 until 81).filter { grid[it] == 0 && SudokuSolver.maskCount(cand[it]) == 2 }
        for (pivot in biValues) {
            val pivotDigits = SudokuSolver.maskToDigits(cand[pivot])
            val x = pivotDigits[0]
            val y = pivotDigits[1]
            val peers = SudokuSolver.PEERS[pivot].filter { grid[it] == 0 && SudokuSolver.maskCount(cand[it]) == 2 }
            for (i in peers.indices) {
                for (j in i + 1 until peers.size) {
                    val w1 = peers[i]; val w2 = peers[j]
                    val m1 = cand[w1]; val m2 = cand[w2]
                    val hasX1 = (m1 and SudokuSolver.digitBit(x)) != 0
                    val hasY1 = (m1 and SudokuSolver.digitBit(y)) != 0
                    val hasX2 = (m2 and SudokuSolver.digitBit(x)) != 0
                    val hasY2 = (m2 and SudokuSolver.digitBit(y)) != 0
                    val wing1Ok = hasX1 xor hasY1
                    val wing2Ok = hasX2 xor hasY2
                    if (!wing1Ok || !wing2Ok || hasX1 == hasX2) continue
                    val z1 = m1 and cand[pivot].inv()
                    val z2 = m2 and cand[pivot].inv()
                    if (z1 == 0 || z1 != z2 || SudokuSolver.maskCount(z1) != 1) continue
                    val z = SudokuSolver.maskToDigits(z1).first()
                    val w1Peers = SudokuSolver.PEERS[w1].toSet()
                    val elims = linkedMapOf<Int, List<Int>>()
                    for (p in SudokuSolver.PEERS[w2]) {
                        if (p == pivot || p == w1 || grid[p] != 0) continue
                        if (p in w1Peers && (cand[p] and z1) != 0) {
                            elims[p] = listOf(z)
                        }
                    }
                    if (elims.isNotEmpty()) {
                        return HintStep(
                            technique = Technique.XY_WING,
                            level1Nudge = "A three-cell hinge of bi-value candidates forms a chain.",
                            level2Guidance = "XY-Wing: Pivot ${cellLabel(pivot)} with wings ${cellLabel(w1)} and ${cellLabel(w2)}.",
                            level3Explanation = "Whichever digit sits in pivot ${cellLabel(pivot)} ($x or $y), one of the wings must be $z. Any cell seeing both ${cellLabel(w1)} and ${cellLabel(w2)} cannot be $z.",
                            primaryCells = listOf(pivot, w1, w2),
                            secondaryCells = elims.keys.toList(),
                            arrows = listOf(HintArrow(pivot, w1), HintArrow(pivot, w2)) +
                                elims.keys.map { HintArrow(w1, it, isElimination = true) },
                            candidateMarks = listOf(
                                CandidateMark(pivot, x), CandidateMark(pivot, y),
                                CandidateMark(w1, z), CandidateMark(w2, z)
                            ) + elims.keys.map { CandidateMark(it, z, isElimination = true) },
                            eliminations = elims,
                            usesEngineCandidates = usesEngineCandidates
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findSwordfish(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for (d in 1..9) {
            val bit = SudokuSolver.digitBit(d)
            val rowCols = Array(9) { r ->
                if (!allEmptiesNoted(grid, cand, SudokuSolver.ROWS[r])) emptyList()
                else (0..8).filter { c -> grid[r * 9 + c] == 0 && (cand[r * 9 + c] and bit) != 0 }
            }
            val viableRows = (0..8).filter { rowCols[it].size in 2..3 }
            if (viableRows.size < 3) continue
            for (i in 0 until viableRows.size - 2) {
                for (j in i + 1 until viableRows.size - 1) {
                    for (k in j + 1 until viableRows.size) {
                        val r1 = viableRows[i]; val r2 = viableRows[j]; val r3 = viableRows[k]
                        val colUnion = (rowCols[r1] + rowCols[r2] + rowCols[r3]).toSet()
                        if (colUnion.size == 3) {
                            val rowSet = setOf(r1, r2, r3)
                            val elims = linkedMapOf<Int, List<Int>>()
                            for (c in colUnion) {
                                for (r in 0..8) {
                                    if (r in rowSet) continue
                                    val cell = r * 9 + c
                                    if (grid[cell] == 0 && (cand[cell] and bit) != 0) elims[cell] = listOf(d)
                                }
                            }
                            if (elims.isNotEmpty()) {
                                val primary = rowSet.flatMap { r -> rowCols[r].map { c -> r * 9 + c } }
                                return HintStep(
                                    technique = Technique.SWORDFISH,
                                    level1Nudge = "Track digit $d across three rows that share only three columns.",
                                    level2Guidance = "Swordfish: Inspect Rows ${r1 + 1}, ${r2 + 1}, and ${r3 + 1} for $d.",
                                    level3Explanation = "In Rows ${r1 + 1}, ${r2 + 1}, and ${r3 + 1}, $d is limited to Columns ${colUnion.sorted().joinToString(", ") { "${it + 1}" }}. Eliminate $d from those columns in all other rows.",
                                    primaryCells = primary,
                                    secondaryCells = elims.keys.toList(),
                                    candidateMarks = primary.map { CandidateMark(it, d) } +
                                        elims.keys.map { CandidateMark(it, d, isElimination = true) },
                                    eliminations = elims,
                                    usesEngineCandidates = usesEngineCandidates
                                )
                            }
                        }
                    }
                }
            }
        }
        return null
    }
}
