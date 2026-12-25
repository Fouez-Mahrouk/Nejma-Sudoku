package com.nejma.sudoku.engine

/**
 * Pure logical detectors for advanced Regular Sudoku techniques:
 * Naked Quad, Hidden Quad, Skyscraper, 2-String Kite, Column Swordfish,
 * and single-propagation Forcing Chains (no backtracking/guessing).
 */
internal object AdvancedTechniqueDetectors {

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

    fun findNakedQuad(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for ((hIdx, house) in SudokuSolver.ALL_HOUSES.withIndex()) {
            val opts = house.filter { grid[it] == 0 && SudokuSolver.maskCount(cand[it]) in 2..4 }
            if (opts.size < 4) continue
            for (i in 0 until opts.size - 3) {
                for (j in i + 1 until opts.size - 2) {
                    val u2 = cand[opts[i]] or cand[opts[j]]
                    if (SudokuSolver.maskCount(u2) > 4) continue
                    for (k in j + 1 until opts.size - 1) {
                        val u3 = u2 or cand[opts[k]]
                        if (SudokuSolver.maskCount(u3) > 4) continue
                        for (l in k + 1 until opts.size) {
                            val union = u3 or cand[opts[l]]
                            if (SudokuSolver.maskCount(union) != 4) continue
                            val a = opts[i]; val b = opts[j]; val c = opts[k]; val d = opts[l]
                            val quadSet = setOf(a, b, c, d)
                            val elims = linkedMapOf<Int, List<Int>>()
                            for (cell in house) {
                                if (cell in quadSet || grid[cell] != 0) continue
                                val ov = cand[cell] and union
                                if (ov != 0) elims[cell] = SudokuSolver.maskToDigits(ov)
                            }
                            if (elims.isNotEmpty()) {
                                val digits = SudokuSolver.maskToDigits(union)
                                val hName = houseName(hIdx)
                                return HintStep(
                                    technique = Technique.NAKED_QUAD,
                                    level1Nudge = "Four cells in $hName share only four candidate digits.",
                                    level2Guidance = "Naked Quad: Check ${cellLabel(a)}, ${cellLabel(b)}, ${cellLabel(c)}, and ${cellLabel(d)}.",
                                    level3Explanation = "Those four cells together contain only {${digits.joinToString(", ")}}, so those digits can be removed from every other cell in $hName.",
                                    primaryCells = listOf(a, b, c, d),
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

    fun findHiddenQuad(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for ((hIdx, house) in SudokuSolver.ALL_HOUSES.withIndex()) {
            if (!allEmptiesNoted(grid, cand, house)) continue
            val digitMask = IntArray(10)
            for ((pos, cell) in house.withIndex()) {
                if (grid[cell] != 0 || cand[cell] == 0) continue
                for (d in 1..9) {
                    if ((cand[cell] and SudokuSolver.digitBit(d)) != 0) {
                        digitMask[d] = digitMask[d] or (1 shl pos)
                    }
                }
            }
            val viable = (1..9).filter { Integer.bitCount(digitMask[it]) in 2..4 }
            if (viable.size < 4) continue
            for (i in 0 until viable.size - 3) {
                for (j in i + 1 until viable.size - 2) {
                    val p2 = digitMask[viable[i]] or digitMask[viable[j]]
                    if (Integer.bitCount(p2) > 4) continue
                    for (k in j + 1 until viable.size - 1) {
                        val p3 = p2 or digitMask[viable[k]]
                        if (Integer.bitCount(p3) > 4) continue
                        for (l in k + 1 until viable.size) {
                            val posUnion = p3 or digitMask[viable[l]]
                            if (Integer.bitCount(posUnion) != 4) continue
                            val d1 = viable[i]; val d2 = viable[j]; val d3 = viable[k]; val d4 = viable[l]
                            val keep = SudokuSolver.digitBit(d1) or SudokuSolver.digitBit(d2) or
                                SudokuSolver.digitBit(d3) or SudokuSolver.digitBit(d4)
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
                                    technique = Technique.HIDDEN_QUAD,
                                    level1Nudge = "Four digits in $hName fit into only four cells.",
                                    level2Guidance = "Hidden Quad: Trace $d1, $d2, $d3, and $d4 in $hName.",
                                    level3Explanation = "Digits $d1, $d2, $d3, and $d4 only appear in ${primary.joinToString(", ") { cellLabel(it) }}, so remove all other candidates from those four cells.",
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

    fun findSkyscraper(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for (d in 1..9) {
            val bit = SudokuSolver.digitBit(d)
            // Row-based Skyscraper
            val rowCols = Array(9) { r ->
                if (!allEmptiesNoted(grid, cand, SudokuSolver.ROWS[r])) emptyList()
                else (0..8).filter { c -> grid[r * 9 + c] == 0 && (cand[r * 9 + c] and bit) != 0 }
            }
            val twoRows = (0..8).filter { rowCols[it].size == 2 }
            for (i in twoRows.indices) {
                for (j in i + 1 until twoRows.size) {
                    val r1 = twoRows[i]; val r2 = twoRows[j]
                    val a = rowCols[r1]; val b = rowCols[r2]
                    val sharedCols = a.intersect(b.toSet())
                    if (sharedCols.size != 1) continue
                    val baseCol = sharedCols.first()
                    val roofCol1 = a.first { it != baseCol }
                    val roofCol2 = b.first { it != baseCol }
                    val p1 = r1 * 9 + roofCol1
                    val p2 = r2 * 9 + roofCol2
                    val b1 = r1 * 9 + baseCol
                    val b2 = r2 * 9 + baseCol
                    val step = buildCommonPeerElimStep(
                        grid, cand, d, bit, Technique.SKYSCRAPER,
                        end1 = p1, end2 = p2,
                        primary = listOf(b1, b2, p1, p2),
                        usesEngineCandidates = usesEngineCandidates,
                        level1 = "Two rows share one column base for digit $d.",
                        level2 = "Skyscraper: Rows ${r1 + 1} and ${r2 + 1} for digit $d (base Column ${baseCol + 1}).",
                        level3 = "One of the roof cells ${cellLabel(p1)} or ${cellLabel(p2)} must be $d, so any cell seeing both cannot contain $d."
                    )
                    if (step != null) return step
                }
            }
            // Column-based Skyscraper
            val colRows = Array(9) { c ->
                if (!allEmptiesNoted(grid, cand, SudokuSolver.COLS[c])) emptyList()
                else (0..8).filter { r -> grid[r * 9 + c] == 0 && (cand[r * 9 + c] and bit) != 0 }
            }
            val twoCols = (0..8).filter { colRows[it].size == 2 }
            for (i in twoCols.indices) {
                for (j in i + 1 until twoCols.size) {
                    val c1 = twoCols[i]; val c2 = twoCols[j]
                    val a = colRows[c1]; val b = colRows[c2]
                    val sharedRows = a.intersect(b.toSet())
                    if (sharedRows.size != 1) continue
                    val baseRow = sharedRows.first()
                    val roofRow1 = a.first { it != baseRow }
                    val roofRow2 = b.first { it != baseRow }
                    val p1 = roofRow1 * 9 + c1
                    val p2 = roofRow2 * 9 + c2
                    val b1 = baseRow * 9 + c1
                    val b2 = baseRow * 9 + c2
                    val step = buildCommonPeerElimStep(
                        grid, cand, d, bit, Technique.SKYSCRAPER,
                        end1 = p1, end2 = p2,
                        primary = listOf(b1, b2, p1, p2),
                        usesEngineCandidates = usesEngineCandidates,
                        level1 = "Two columns share one row base for digit $d.",
                        level2 = "Skyscraper: Columns ${c1 + 1} and ${c2 + 1} for digit $d (base Row ${baseRow + 1}).",
                        level3 = "One of the roof cells ${cellLabel(p1)} or ${cellLabel(p2)} must be $d, so any cell seeing both cannot contain $d."
                    )
                    if (step != null) return step
                }
            }
        }
        return null
    }

    fun findTwoStringKite(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for (d in 1..9) {
            val bit = SudokuSolver.digitBit(d)
            val rowPairs = mutableListOf<Pair<Int, Int>>()
            for (r in 0..8) {
                if (!allEmptiesNoted(grid, cand, SudokuSolver.ROWS[r])) continue
                val cells = SudokuSolver.ROWS[r].filter { grid[it] == 0 && (cand[it] and bit) != 0 }
                if (cells.size == 2) rowPairs.add(cells[0] to cells[1])
            }
            val colPairs = mutableListOf<Pair<Int, Int>>()
            for (c in 0..8) {
                if (!allEmptiesNoted(grid, cand, SudokuSolver.COLS[c])) continue
                val cells = SudokuSolver.COLS[c].filter { grid[it] == 0 && (cand[it] and bit) != 0 }
                if (cells.size == 2) colPairs.add(cells[0] to cells[1])
            }
            for ((rA, rB) in rowPairs) {
                for ((cA, cB) in colPairs) {
                    if (rA == cA || rA == cB || rB == cA || rB == cB) continue
                    val combos = arrayOf(
                        Triple(rA, rB, cA to cB),
                        Triple(rA, rB, cB to cA),
                        Triple(rB, rA, cA to cB),
                        Triple(rB, rA, cB to cA)
                    )
                    for ((rBox, rEnd, cPair) in combos) {
                        val cBox = cPair.first
                        val cEnd = cPair.second
                        if (SudokuSolver.boxOf(rBox) != SudokuSolver.boxOf(cBox)) continue
                        val step = buildCommonPeerElimStep(
                            grid, cand, d, bit, Technique.TWO_STRING_KITE,
                            end1 = rEnd, end2 = cEnd,
                            primary = listOf(rEnd, rBox, cBox, cEnd),
                            usesEngineCandidates = usesEngineCandidates,
                            level1 = "A strong row link and column link for $d meet inside one box.",
                            level2 = "2-String Kite: Digit $d links ${cellLabel(rEnd)} and ${cellLabel(cEnd)} via Box ${SudokuSolver.boxOf(rBox) + 1}.",
                            level3 = "Because ${cellLabel(rBox)} and ${cellLabel(cBox)} share Box ${SudokuSolver.boxOf(rBox) + 1}, at least one of ${cellLabel(rEnd)} or ${cellLabel(cEnd)} must be $d. Eliminate $d from cells seeing both ends."
                        )
                        if (step != null) return step
                    }
                }
            }
        }
        return null
    }

    fun findColumnSwordfish(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        for (d in 1..9) {
            val bit = SudokuSolver.digitBit(d)
            val colRows = Array(9) { c ->
                if (!allEmptiesNoted(grid, cand, SudokuSolver.COLS[c])) emptyList()
                else (0..8).filter { r -> grid[r * 9 + c] == 0 && (cand[r * 9 + c] and bit) != 0 }
            }
            val viableCols = (0..8).filter { colRows[it].size in 2..3 }
            if (viableCols.size < 3) continue
            for (i in 0 until viableCols.size - 2) {
                for (j in i + 1 until viableCols.size - 1) {
                    for (k in j + 1 until viableCols.size) {
                        val c1 = viableCols[i]; val c2 = viableCols[j]; val c3 = viableCols[k]
                        val rowUnion = (colRows[c1] + colRows[c2] + colRows[c3]).toSet()
                        if (rowUnion.size != 3) continue
                        val colSet = setOf(c1, c2, c3)
                        val elims = linkedMapOf<Int, List<Int>>()
                        for (r in rowUnion) {
                            for (c in 0..8) {
                                if (c in colSet) continue
                                val cell = r * 9 + c
                                if (grid[cell] == 0 && (cand[cell] and bit) != 0) elims[cell] = listOf(d)
                            }
                        }
                        if (elims.isNotEmpty()) {
                            val primary = colSet.flatMap { c -> colRows[c].map { r -> r * 9 + c } }
                            return HintStep(
                                technique = Technique.SWORDFISH,
                                level1Nudge = "Track digit $d across three columns that share only three rows.",
                                level2Guidance = "Swordfish: Inspect Columns ${c1 + 1}, ${c2 + 1}, and ${c3 + 1} for $d.",
                                level3Explanation = "In Columns ${c1 + 1}, ${c2 + 1}, and ${c3 + 1}, $d is limited to Rows ${rowUnion.sorted().joinToString(", ") { "${it + 1}" }}. Eliminate $d from those rows in all other columns.",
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
        return null
    }

    /**
     * Pure single-propagation Forcing Chains (no backtracking/guessing):
     * 1. Bivalue cell forcing chains (2 candidates in one cell).
     * 2. Two-spot house forcing chains (2 places for a digit in one house).
     * 3. Trivalue cell forcing chains (3 candidates in one cell).
     * Propagation uses ONLY Naked Singles and Hidden Singles.
     */
    fun findForcingChain(grid: IntArray, cand: IntArray, usesEngineCandidates: Boolean): HintStep? {
        // 1. Bivalue cell forcing chains
        val biCells = (0 until 81).filter { grid[it] == 0 && SudokuSolver.maskCount(cand[it]) == 2 }
        for (cell in biCells) {
            val digits = SudokuSolver.maskToDigits(cand[cell])
            val step = evaluateCellForcingChain(grid, cand, cell, digits, usesEngineCandidates)
            if (step != null) return step
        }

        // 2. Two-spot house forcing chains
        for ((hIdx, house) in SudokuSolver.ALL_HOUSES.withIndex()) {
            if (!allEmptiesNoted(grid, cand, house)) continue
            for (d in 1..9) {
                val bit = SudokuSolver.digitBit(d)
                var placed = false
                var count = 0
                var c1 = -1
                var c2 = -1
                for (cell in house) {
                    if (grid[cell] == d) { placed = true; break }
                    if (grid[cell] == 0 && (cand[cell] and bit) != 0) {
                        count++
                        if (count == 1) c1 = cell else if (count == 2) c2 = cell
                    }
                }
                if (placed || count != 2) continue
                val step = evaluateHouseForcingChain(grid, cand, hIdx, d, c1, c2, usesEngineCandidates)
                if (step != null) return step
            }
        }

        // 3. Trivalue cell forcing chains
        val triCells = (0 until 81).filter { grid[it] == 0 && SudokuSolver.maskCount(cand[it]) == 3 }
        for (cell in triCells) {
            val digits = SudokuSolver.maskToDigits(cand[cell])
            val step = evaluateCellForcingChain(grid, cand, cell, digits, usesEngineCandidates)
            if (step != null) return step
        }
        return null
    }

    private fun evaluateCellForcingChain(
        grid: IntArray,
        cand: IntArray,
        cell: Int,
        digits: List<Int>,
        usesEngineCandidates: Boolean
    ): HintStep? {
        val survivingBoards = ArrayList<IntArray>(digits.size)
        val survivingElims = ArrayList<IntArray>(digits.size)
        for (d in digits) {
            val b = grid.clone()
            val c = cand.clone()
            val ok = propagateSingles(b, c, cell, d)
            if (!ok) {
                return HintStep(
                    technique = Technique.FORCING_CHAIN,
                    level1Nudge = "Testing candidate $d in ${cellLabel(cell)} leads to a contradiction.",
                    level2Guidance = "Forcing Chain: Assume ${cellLabel(cell)} = $d and follow forced singles.",
                    level3Explanation = "If ${cellLabel(cell)} were $d, forced singles produce a contradiction. Therefore $d can be eliminated from ${cellLabel(cell)}.",
                    primaryCells = listOf(cell),
                    candidateMarks = listOf(CandidateMark(cell, d, isElimination = true)),
                    eliminations = mapOf(cell to listOf(d)),
                    usesEngineCandidates = usesEngineCandidates
                )
            }
            val elim = IntArray(81)
            for (i in 0 until 81) {
                if (grid[i] != 0 || cand[i] == 0) continue
                val allowedOrPlaced = if (b[i] != 0) SudokuSolver.digitBit(b[i]) else c[i]
                elim[i] = cand[i] and allowedOrPlaced.inv()
            }
            survivingBoards.add(b)
            survivingElims.add(elim)
        }
        return extractVerityStep(
            grid = grid,
            cand = cand,
            survivingBoards = survivingBoards,
            survivingElims = survivingElims,
            sourceCells = listOf(cell),
            sourceDesc = "${cellLabel(cell)} (${digits.joinToString("/")})",
            usesEngineCandidates = usesEngineCandidates
        )
    }

    private fun evaluateHouseForcingChain(
        grid: IntArray,
        cand: IntArray,
        hIdx: Int,
        digit: Int,
        c1: Int,
        c2: Int,
        usesEngineCandidates: Boolean
    ): HintStep? {
        val cells = intArrayOf(c1, c2)
        val survivingBoards = ArrayList<IntArray>(2)
        val survivingElims = ArrayList<IntArray>(2)
        for (target in cells) {
            val b = grid.clone()
            val c = cand.clone()
            val ok = propagateSingles(b, c, target, digit)
            if (!ok) {
                val other = if (target == c1) c2 else c1
                return HintStep(
                    technique = Technique.FORCING_CHAIN,
                    level1Nudge = "Follow where digit $digit can go in ${houseName(hIdx)}.",
                    level2Guidance = "Forcing Chain: Placing $digit in ${cellLabel(target)} breaks ${houseName(hIdx)}.",
                    level3Explanation = "In ${houseName(hIdx)}, $digit must be in ${cellLabel(c1)} or ${cellLabel(c2)}. Assuming ${cellLabel(target)} = $digit causes a contradiction via singles, so ${cellLabel(other)} must be $digit.",
                    primaryCells = listOf(c1, c2),
                    placementCell = other,
                    placementDigit = digit,
                    placements = mapOf(other to digit),
                    candidateMarks = listOf(
                        CandidateMark(target, digit, isElimination = true),
                        CandidateMark(other, digit)
                    ),
                    usesEngineCandidates = usesEngineCandidates
                )
            }
            val elim = IntArray(81)
            for (i in 0 until 81) {
                if (grid[i] != 0 || cand[i] == 0) continue
                val allowedOrPlaced = if (b[i] != 0) SudokuSolver.digitBit(b[i]) else c[i]
                elim[i] = cand[i] and allowedOrPlaced.inv()
            }
            survivingBoards.add(b)
            survivingElims.add(elim)
        }
        return extractVerityStep(
            grid = grid,
            cand = cand,
            survivingBoards = survivingBoards,
            survivingElims = survivingElims,
            sourceCells = listOf(c1, c2),
            sourceDesc = "$digit in ${houseName(hIdx)} (${cellLabel(c1)} or ${cellLabel(c2)})",
            usesEngineCandidates = usesEngineCandidates
        )
    }

    private fun extractVerityStep(
        grid: IntArray,
        cand: IntArray,
        survivingBoards: List<IntArray>,
        survivingElims: List<IntArray>,
        sourceCells: List<Int>,
        sourceDesc: String,
        usesEngineCandidates: Boolean
    ): HintStep? {
        if (survivingBoards.size < 2) return null
        val firstB = survivingBoards[0]
        // Prefer a forced placement verity
        for (i in 0 until 81) {
            if (grid[i] != 0 || i in sourceCells) continue
            val v = firstB[i]
            if (v == 0) continue
            if (survivingBoards.all { it[i] == v }) {
                return HintStep(
                    technique = Technique.FORCING_CHAIN,
                    level1Nudge = "Every option for $sourceDesc leads to the same forced cell.",
                    level2Guidance = "Forcing Chain: Trace all branches from $sourceDesc to ${cellLabel(i)}.",
                    level3Explanation = "Whichever branch of $sourceDesc holds, forced singles always place $v in ${cellLabel(i)}.",
                    primaryCells = sourceCells + i,
                    placementCell = i,
                    placementDigit = v,
                    placements = mapOf(i to v),
                    candidateMarks = listOf(CandidateMark(i, v)),
                    usesEngineCandidates = usesEngineCandidates
                )
            }
        }
        // Otherwise look for a common candidate elimination verity
        for (i in 0 until 81) {
            if (grid[i] != 0 || cand[i] == 0) continue
            var common = survivingElims[0][i]
            var idx = 1
            while (common != 0 && idx < survivingElims.size) {
                common = common and survivingElims[idx][i]
                idx++
            }
            if (common != 0) {
                val elims = SudokuSolver.maskToDigits(common)
                return HintStep(
                    technique = Technique.FORCING_CHAIN,
                    level1Nudge = "Every option for $sourceDesc rules out the same candidate.",
                    level2Guidance = "Forcing Chain: Trace all branches from $sourceDesc to ${cellLabel(i)}.",
                    level3Explanation = "Whichever branch of $sourceDesc holds, forced singles always eliminate ${elims.joinToString(", ")} from ${cellLabel(i)}.",
                    primaryCells = sourceCells,
                    secondaryCells = listOf(i),
                    candidateMarks = elims.map { CandidateMark(i, it, isElimination = true) },
                    eliminations = mapOf(i to elims),
                    usesEngineCandidates = usesEngineCandidates
                )
            }
        }
        return null
    }

    /**
     * Deterministic Naked Single + Hidden Single propagation (NO guessing/backtracking).
     * Returns false on logical contradiction, true on quiescence.
     */
    private fun propagateSingles(board: IntArray, cand: IntArray, startCell: Int, startDigit: Int): Boolean {
        if (!placeCell(board, cand, startCell, startDigit)) return false
        var progress = true
        var guard = 0
        while (progress && guard < 81) {
            guard++
            progress = false
            // Naked singles
            for (i in 0 until 81) {
                if (board[i] != 0) continue
                val m = cand[i]
                if (m == 0) return false
                if (Integer.bitCount(m) == 1) {
                    val d = Integer.numberOfTrailingZeros(m) + 1
                    if (!placeCell(board, cand, i, d)) return false
                    progress = true
                }
            }
            if (progress) continue
            // Hidden singles
            for (house in SudokuSolver.ALL_HOUSES) {
                for (d in 1..9) {
                    val bit = SudokuSolver.digitBit(d)
                    var foundPlaced = false
                    var count = 0
                    var target = -1
                    for (cell in house) {
                        if (board[cell] == d) {
                            foundPlaced = true
                            break
                        }
                        if (board[cell] == 0 && (cand[cell] and bit) != 0) {
                            count++
                            target = cell
                            if (count > 1) break
                        }
                    }
                    if (!foundPlaced) {
                        if (count == 0) return false
                        if (count == 1) {
                            if (!placeCell(board, cand, target, d)) return false
                            progress = true
                        }
                    }
                }
            }
        }
        return true
    }

    private fun placeCell(board: IntArray, cand: IntArray, cell: Int, digit: Int): Boolean {
        val bit = SudokuSolver.digitBit(digit)
        if (board[cell] != 0) return board[cell] == digit
        if ((cand[cell] and bit) == 0) return false
        board[cell] = digit
        cand[cell] = 0
        for (p in SudokuSolver.PEERS[cell]) {
            if (board[p] == digit) return false
            if (board[p] == 0) {
                cand[p] = cand[p] and bit.inv()
                if (cand[p] == 0) return false
            }
        }
        return true
    }

    private fun buildCommonPeerElimStep(
        grid: IntArray,
        cand: IntArray,
        digit: Int,
        bit: Int,
        technique: Technique,
        end1: Int,
        end2: Int,
        primary: List<Int>,
        usesEngineCandidates: Boolean,
        level1: String,
        level2: String,
        level3: String
    ): HintStep? {
        val exclude = primary.toSet()
        val end1Peers = SudokuSolver.PEERS[end1].toSet()
        val elims = linkedMapOf<Int, List<Int>>()
        for (p in SudokuSolver.PEERS[end2]) {
            if (p in exclude || grid[p] != 0) continue
            if (p in end1Peers && (cand[p] and bit) != 0) {
                elims[p] = listOf(digit)
            }
        }
        if (elims.isEmpty()) return null
        return HintStep(
            technique = technique,
            level1Nudge = level1,
            level2Guidance = level2,
            level3Explanation = level3,
            primaryCells = primary,
            secondaryCells = elims.keys.toList(),
            candidateMarks = listOf(CandidateMark(end1, digit), CandidateMark(end2, digit)) +
                elims.keys.map { CandidateMark(it, digit, isElimination = true) },
            eliminations = elims,
            usesEngineCandidates = usesEngineCandidates
        )
    }
}
