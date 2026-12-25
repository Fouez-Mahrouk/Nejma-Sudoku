package com.nejma.sudoku.engine

/**
 * Curated 7-lesson Killer Sudoku Academy path (orders 36–42).
 * Every lesson uses a complete 81-cell Killer cage partition built over a canonical valid
 * 9×9 solution with minimal deterministic givens so [SudokuSolver.countSolutions] == 1.
 */
object AcademyKillerPathData {

    /** Canonical valid 9×9 Sudoku solution shared by the verified Killer lesson boards. */
    val SOLUTION: IntArray = intArrayOf(
        5, 3, 4, 6, 7, 8, 9, 1, 2,
        6, 7, 2, 1, 9, 5, 3, 4, 8,
        1, 9, 8, 3, 4, 2, 5, 6, 7,
        8, 5, 9, 7, 6, 1, 4, 2, 3,
        4, 2, 6, 8, 5, 3, 7, 9, 1,
        7, 1, 3, 9, 2, 4, 8, 5, 6,
        9, 6, 1, 5, 3, 7, 2, 8, 4,
        2, 8, 7, 4, 1, 9, 6, 3, 5,
        3, 4, 5, 2, 8, 6, 1, 7, 9
    )

    private data class VerifiedBoard(
        val cages: List<KillerCage>,
        val baseGrid: Map<Int, Int>
    )

    /**
     * Completes an 81-cell orthogonal cage partition around [featuredCages] over [SOLUTION],
     * then adds deterministic givens from [SOLUTION] (excluding [keepEmpty]) until
     * [SudokuSolver.countSolutions] == 1.
     */
    private fun buildVerifiedBoard(
        seed: Long,
        featuredCages: List<List<Int>>,
        requiredGivens: Set<Int> = emptySet(),
        keepEmpty: Set<Int> = emptySet()
    ): VerifiedBoard {
        val assigned = IntArray(81) { -1 }
        val cages = mutableListOf<KillerCage>()

        for (cells in featuredCages) {
            val id = cages.size
            val sorted = cells.sorted()
            sorted.forEach { assigned[it] = id }
            cages.add(
                KillerCage(
                    id = id,
                    sum = sorted.sumOf { SOLUTION[it] },
                    cells = sorted,
                    patternIndex = id % 4
                )
            )
        }

        val rng = SeededRandom(seed)
        val order = (0 until 81).toMutableList()
        rng.shuffle(order)

        for (start in order) {
            if (assigned[start] != -1) continue
            val cageId = cages.size
            val desiredSize = 2 + rng.nextInt(2) // 2..3 cells for readable diagrams
            val members = mutableListOf(start)
            val usedDigits = mutableSetOf(SOLUTION[start])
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
                            if (assigned[nIdx] == -1 && SOLUTION[nIdx] !in usedDigits && nIdx !in frontier) {
                                frontier.add(nIdx)
                            }
                        }
                    }
                }
                if (frontier.isEmpty()) break
                val pick = frontier[rng.nextInt(frontier.size)]
                assigned[pick] = cageId
                usedDigits.add(SOLUTION[pick])
                members.add(pick)
            }

            // Merge lone orphan cells into an adjacent compatible cage (max size 4) when possible
            if (members.size == 1) {
                val r = start / 9
                val c = start % 9
                val d = SOLUTION[start]
                val dirs = arrayOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
                var merged = false
                for ((nr, nc) in dirs) {
                    if (nr !in 0..8 || nc !in 0..8) continue
                    val nCageId = assigned[nr * 9 + nc]
                    if (nCageId in featuredCages.size until cages.size) {
                        val target = cages[nCageId]
                        if (target.cells.size < 4 && target.cells.none { SOLUTION[it] == d }) {
                            val updated = (target.cells + start).sorted()
                            cages[nCageId] = target.copy(cells = updated, sum = target.sum + d)
                            assigned[start] = nCageId
                            merged = true
                            break
                        }
                    }
                }
                if (merged) continue
            }

            val sorted = members.sorted()
            cages.add(
                KillerCage(
                    id = cageId,
                    sum = sorted.sumOf { SOLUTION[it] },
                    cells = sorted,
                    patternIndex = cageId % 4
                )
            )
        }

        // Start with required teaching givens and add deterministic givens (never in keepEmpty) until unique
        val givens = IntArray(81)
        for (idx in requiredGivens) {
            givens[idx] = SOLUTION[idx]
        }
        val fillOrder = (0 until 81).filter { it !in requiredGivens && it !in keepEmpty }.toMutableList()
        rng.shuffle(fillOrder)

        for (idx in fillOrder) {
            if (SudokuSolver.countSolutions(givens, cages, limit = 2, maxNodes = 80_000) == 1) {
                break
            }
            givens[idx] = SOLUTION[idx]
        }

        val baseMap = linkedMapOf<Int, Int>()
        for (i in 0 until 81) {
            if (givens[i] != 0) baseMap[i] = givens[i]
        }
        return VerifiedBoard(cages = cages, baseGrid = baseMap)
    }

    private val board1 = buildVerifiedBoard(
        seed = 7101L,
        featuredCages = listOf(listOf(0, 1), listOf(2, 11), listOf(9, 10), listOf(18, 19, 20)),
        keepEmpty = setOf(0, 1, 2, 9, 10, 11, 18, 19, 20)
    )

    private val board2 = buildVerifiedBoard(
        seed = 7102L,
        featuredCages = listOf(listOf(0), listOf(1, 2), listOf(9, 18), listOf(10, 11), listOf(19, 20)),
        keepEmpty = setOf(0, 1, 2, 9, 10, 11, 18, 19, 20)
    )

    private val board3 = buildVerifiedBoard(
        seed = 7103L,
        featuredCages = listOf(listOf(7, 8), listOf(19, 20), listOf(4, 5, 6), listOf(35, 44)),
        keepEmpty = setOf(7, 8, 19, 20, 4, 5, 6, 35, 44)
    )

    private val board4 = buildVerifiedBoard(
        seed = 7104L,
        featuredCages = listOf(listOf(0, 1)),
        requiredGivens = setOf(7, 11, 28), // R1C8=1, R2C3=2, R4C2=5
        keepEmpty = setOf(0, 1)
    )

    private val board5 = buildVerifiedBoard(
        seed = 7105L,
        featuredCages = listOf(listOf(0, 1), listOf(2, 3), listOf(4, 5), listOf(6, 7)),
        keepEmpty = (0..8).toSet()
    )

    private val board6 = buildVerifiedBoard(
        seed = 7106L,
        featuredCages = listOf(listOf(0, 1), listOf(2, 11), listOf(9, 10), listOf(18, 19), listOf(20, 21)),
        keepEmpty = setOf(0, 1, 2, 9, 10, 11, 18, 19, 20, 21)
    )

    private val board7 = buildVerifiedBoard(
        seed = 7107L,
        featuredCages = listOf(listOf(0, 1), listOf(2, 11), listOf(9, 10), listOf(18, 19), listOf(20, 21)),
        keepEmpty = setOf(0, 1, 2, 9, 10, 11, 18, 19, 20, 21)
    )

    val LESSONS: List<AcademyLesson> = listOf(
        // 36. Cage Rules
        AcademyLesson(
            id = "killer_cage_rules",
            order = 36,
            section = AcademySection.KILLER_TRACK,
            title = "Cage Rules",
            subtitle = "Distinct digits summing to each clue",
            techniqueTag = "Rules",
            rewardPoints = 30,
            baseGrid = board1.baseGrid,
            cages = board1.cages,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Two rules combined",
                    body = "Killer keeps standard row, column, and 3×3 box rules, plus dashed cages. Each cage's digits must be DISTINCT and sum to its top-left clue.",
                    highlightCells = listOf(0, 1, 2, 9, 10, 11, 18, 19, 20)
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Check Box 1's cage sums",
                    body = "In Box 1: {R1C1,R1C2} = 5 + 3 = 8, {R1C3,R2C3} = 4 + 2 = 6, {R2C1,R2C2} = 6 + 7 = 13, and {R3C1,R3C2,R3C3} = 1 + 9 + 8 = 18. Together: 8 + 6 + 13 + 18 = 45.",
                    highlightCells = listOf(0, 1),
                    secondaryCells = listOf(2, 9, 10, 11, 18, 19, 20),
                    placedDigits = mapOf(0 to 5, 1 to 3)
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Complete the 8-cage",
                    body = "If R1C2 = 3 inside the 2-cell 8-cage {R1C1, R1C2}, tap R1C1 and place 8 − 3.",
                    highlightCells = listOf(0),
                    secondaryCells = listOf(1),
                    placedDigits = mapOf(1 to 3)
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Confirm you know both Killer cage rules.",
                    highlightCells = listOf(0, 1)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "R1C2 is 3 in the 2-cell 8-cage. Tap R1C1 and place 8 − 3.",
                targetCells = setOf(0),
                targetDigit = 5,
                candidateChoices = listOf(3, 4, 5, 6),
                hintText = "Subtract 3 from the cage sum 8: 8 − 3 = 5.",
                successText = "Exact! 5 + 3 = 8 with distinct digits."
            ),
            quiz = LessonQuizQuestion(
                prompt = "Can a 2-cell cage summing to 8 contain {4, 4}?",
                options = listOf("No — digits inside a cage cannot repeat", "Yes, if they are in different boxes", "Yes, always"),
                correctIndex = 0,
                explanation = "Digits inside a Killer cage must always be distinct, so {4, 4} is invalid."
            )
        ),

        // 37. Single-Cell Cages
        AcademyLesson(
            id = "killer_single_cell",
            order = 37,
            section = AcademySection.KILLER_TRACK,
            title = "Single-Cell Cages",
            subtitle = "A 1-cell cage equals its clue directly",
            techniqueTag = "1-Cell",
            rewardPoints = 40,
            baseGrid = board2.baseGrid,
            cages = board2.cages,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Free given digit",
                    body = "A 1-cell cage has only one digit, so its clue IS its exact value. Here R1C1 has a 1-cell cage clue of 5, so R1C1 = 5 immediately.",
                    highlightCells = listOf(0)
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Clear peers right away",
                    body = "Placing R1C1 = 5 eliminates 5 from neighboring cages {R1C2,R1C3} (sum 7 = 3 + 4) and {R2C1,R3C1} (sum 7 = 6 + 1), because neither can reuse 5.",
                    highlightCells = listOf(0),
                    secondaryCells = listOf(1, 2, 9, 18),
                    placedDigits = mapOf(0 to 5),
                    eliminatedCandidates = mapOf(1 to listOf(5), 2 to listOf(5), 9 to listOf(5), 18 to listOf(5))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Place the single-cell cage",
                    body = "Tap R1C1 inside the 1-cell cage labeled 5 and enter its exact value.",
                    highlightCells = listOf(0)
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Verify what a 1-cell cage tells you.",
                    highlightCells = listOf(0)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "R1C1 is a 1-cell cage with sum 5. Tap R1C1 and place 5.",
                targetCells = setOf(0),
                targetDigit = 5,
                candidateChoices = listOf(3, 5, 6, 8),
                hintText = "A 1-cell cage always equals its printed sum.",
                successText = "Solved! R1C1 = 5, clearing 5 from all its peers."
            ),
            quiz = LessonQuizQuestion(
                prompt = "After placing a 1-cell cage of 5 in Box 1, can {2, 5} still be used in another 7-cage inside Box 1?",
                options = listOf("No — 5 is already placed in Box 1, leaving {1, 6} or {3, 4}", "Yes, because it is in a different cage", "Only if 5 is in Row 1"),
                correctIndex = 0,
                explanation = "A 1-cell cage acts as a placed digit, eliminating 5 from its entire row, column, and box."
            )
        ),

        // 38. Unique Sum Combinations
        AcademyLesson(
            id = "killer_unique_combos",
            order = 38,
            section = AcademySection.KILLER_TRACK,
            title = "Unique Sum Combinations",
            subtitle = "Sums with only one valid digit set",
            techniqueTag = "Combos",
            rewardPoints = 50,
            baseGrid = board3.baseGrid,
            cages = board3.cages,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Extreme sums lock digits",
                    body = "Some cage sums have only ONE set of distinct digits 1–9: 3(2) = 1+2, 4(2) = 1+3, 16(2) = 7+9, 17(2) = 8+9, 24(3) = 7+8+9.",
                    highlightCells = listOf(7, 8, 19, 20),
                    candidateBadges = mapOf(
                        7 to listOf(1, 2), 8 to listOf(1, 2),
                        19 to listOf(8, 9), 20 to listOf(8, 9)
                    )
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Three-cell maximum",
                    body = "Look at {R1C5, R1C6, R1C7} summing to 24. Because 7 + 8 + 9 = 24 is the ONLY way to reach 24 in 3 cells, digits 1–6 are eliminated immediately.",
                    highlightCells = listOf(4, 5, 6),
                    candidateBadges = mapOf(4 to listOf(7, 8, 9), 5 to listOf(7, 8, 9), 6 to listOf(7, 8, 9)),
                    secondaryCells = listOf(35, 44)
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Solve the 17-cage",
                    body = "In {R3C2, R3C3} (sum 17 = 8 + 9), R3C3 is 8. Tap R3C2 and place its partner.",
                    highlightCells = listOf(19),
                    secondaryCells = listOf(20),
                    placedDigits = mapOf(20 to 8)
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Recall the unique 2-cell sum combinations.",
                    highlightCells = listOf(35, 44)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "R3C3 = 8 in the 2-cell 17-cage {R3C2, R3C3}. Tap R3C2 and place 17 − 8.",
                targetCells = setOf(19),
                targetDigit = 9,
                candidateChoices = listOf(6, 7, 8, 9),
                hintText = "17 in 2 cells is uniquely {8, 9}. 17 − 8 = 9.",
                successText = "Exact! 9 + 8 = 17."
            ),
            quiz = LessonQuizQuestion(
                prompt = "Which digit set is the ONLY valid combination for a 2-cell cage summing to 4?",
                options = listOf("{1, 3}", "{2, 2} or {1, 3}", "{1, 4}"),
                correctIndex = 0,
                explanation = "1 + 3 = 4 is unique because repeats ({2, 2}) are forbidden and 1 + 4 = 5."
            )
        ),

        // 39. Cage Combination Elimination
        AcademyLesson(
            id = "killer_combo_elim",
            order = 39,
            section = AcademySection.KILLER_TRACK,
            title = "Cage Combination Elimination",
            subtitle = "Prune invalid sum pairs using peers",
            techniqueTag = "Elim",
            rewardPoints = 60,
            baseGrid = board4.baseGrid,
            cages = board4.cages,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "List all combinations for sum 8",
                    body = "The 2-cell 8-cage {R1C1, R1C2} has three possible pairs: {1,7} (1+7=8), {2,6} (2+6=8), and {3,5} (3+5=8).",
                    highlightCells = listOf(0, 1),
                    candidateBadges = mapOf(0 to listOf(1, 2, 3, 5, 6, 7), 1 to listOf(1, 2, 3, 5, 6, 7))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Peers wipe out two pairs",
                    body = "R1C8 = 1 (same row) eliminates {1,7}, and R2C3 = 2 (same box) eliminates {2,6}. Only {3,5} survives! R4C2 = 5 (same column) rules out 5 from R1C2, forcing R1C2 = 3 and R1C1 = 5.",
                    highlightCells = listOf(0, 1),
                    secondaryCells = listOf(7, 11, 28),
                    eliminatedCandidates = mapOf(0 to listOf(1, 2, 6, 7), 1 to listOf(1, 2, 5, 6, 7)),
                    placedDigits = mapOf(1 to 3)
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Finish the eliminated cage",
                    body = "With {3,5} left and R1C2 = 3, tap R1C1 and place its partner.",
                    highlightCells = listOf(0),
                    secondaryCells = listOf(1, 7, 11, 28),
                    placedDigits = mapOf(1 to 3)
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Practice eliminating impossible cage pairs.",
                    highlightCells = listOf(0, 1)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Only {3, 5} survives in {R1C1, R1C2} and R1C2 = 3. Tap R1C1 and place 8 − 3.",
                targetCells = setOf(0),
                targetDigit = 5,
                candidateChoices = listOf(2, 5, 6, 7),
                hintText = "Peers already killed {1,7} and {2,6}. 8 − 3 = 5.",
                successText = "Nice deduction! 5 + 3 = 8."
            ),
            quiz = LessonQuizQuestion(
                prompt = "A 2-cell 8-cage can be {1,7}, {2,6}, or {3,5}. If 1 sees both cells, which pairs remain?",
                options = listOf("{2, 6} and {3, 5}", "Only {1, 7}", "All three pairs"),
                correctIndex = 0,
                explanation = "When 1 is forbidden from both cells, any combination containing 1 ({1, 7}) is eliminated."
            )
        ),

        // 40. Rule of 45
        AcademyLesson(
            id = "killer_rule_of_45",
            order = 40,
            section = AcademySection.KILLER_TRACK,
            title = "Rule of 45",
            subtitle = "Every row, column, and box sums to 45",
            techniqueTag = "45 Rule",
            rewardPoints = 70,
            baseGrid = board5.baseGrid,
            cages = board5.cages,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "1 + 2 + … + 9 = 45",
                    body = "Every complete row, column, and 3×3 box sums to exactly 45. Two houses sum to 90; three sum to 135.",
                    highlightCells = (0..8).toList()
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Add Row 1's four cages",
                    body = "The four cages covering R1C1–C8 sum to 8 + 10 + 15 + 10 = 43. Subtract from 45 to reveal the lone cell R1C9: 45 − 43 = 2.",
                    highlightCells = listOf(8),
                    secondaryCells = (0..7).toList(),
                    placedDigits = mapOf(8 to 2)
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Compute R1C9",
                    body = "R1C1–C8 total 8 + 10 + 15 + 10 = 43. Tap R1C9 and place 45 − 43.",
                    highlightCells = listOf(8),
                    secondaryCells = (0..7).toList()
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Lock in house sum arithmetic.",
                    highlightCells = (0..8).toList()
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Row 1's first 8 cells sum to 43 (8+10+15+10). Tap R1C9 and place 45 − 43.",
                targetCells = setOf(8),
                targetDigit = 2,
                candidateChoices = listOf(1, 2, 3, 4),
                hintText = "45 − 43 = 2.",
                successText = "Exact! 43 + 2 = 45."
            ),
            quiz = LessonQuizQuestion(
                prompt = "What is the exact total of 3 complete rows, columns, or boxes?",
                options = listOf("135 (45 × 3)", "90 (45 × 2)", "120"),
                correctIndex = 0,
                explanation = "Each full house sums to 45, so two sum to 90 and three sum to 135."
            )
        ),

        // 41. Innies and Outies
        AcademyLesson(
            id = "killer_innies_outies",
            order = 41,
            section = AcademySection.KILLER_TRACK,
            title = "Innies and Outies",
            subtitle = "Solve overhanging cells using 45",
            techniqueTag = "In/Out",
            rewardPoints = 80,
            baseGrid = board6.baseGrid,
            cages = board6.cages,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Total cages touching Box 1",
                    body = "Box 1 has 4 interior cages (8, 6, 13, 10) plus 1 overhanging cage {R3C3, R3C4} = 11 that pokes out by one cell (an 'outie', R3C4).",
                    highlightCells = listOf(21),
                    secondaryCells = listOf(0, 1, 2, 9, 10, 11, 18, 19, 20)
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Outie = total − 45",
                    body = "All five cages touching Box 1 sum to 8 + 6 + 13 + 10 + 11 = 48. Box 1 holds 45, so the overhanging outie R3C4 must be 48 − 45 = 3.",
                    highlightCells = listOf(21),
                    secondaryCells = listOf(20),
                    placedDigits = mapOf(21 to 3)
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Find the outie",
                    body = "Cages touching Box 1 total 48 (8+6+13+10+11). Tap R3C4 and place 48 − 45.",
                    highlightCells = listOf(21),
                    secondaryCells = listOf(20)
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Remember both innie and outie formulas.",
                    highlightCells = listOf(20, 21)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Cages touching Box 1 total 48, leaving outie R3C4. Tap R3C4 and place 48 − 45.",
                targetCells = setOf(21),
                targetDigit = 3,
                candidateChoices = listOf(2, 3, 5, 7),
                hintText = "Outie = Total cage sum (48) − 45.",
                successText = "Spot on! 48 − 45 = 3 belongs in R3C4."
            ),
            quiz = LessonQuizQuestion(
                prompt = "If the cages fully INSIDE a box sum to 37, leaving 1 cell uncovered (an innie), what is that innie?",
                options = listOf("8 (45 − 37)", "7 (45 − 38)", "11"),
                correctIndex = 0,
                explanation = "Innie = 45 − inside cage sum (45 − 37 = 8); Outie = overlapping cage sum − 45."
            )
        ),

        // 42. Cage and Box Interactions
        AcademyLesson(
            id = "killer_cage_box",
            order = 42,
            section = AcademySection.KILLER_TRACK,
            title = "Cage and Box Interactions",
            subtitle = "Chain box sums into overhanging cages",
            techniqueTag = "Box/Cage",
            rewardPoints = 90,
            baseGrid = board7.baseGrid,
            cages = board7.cages,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Isolate the innie inside Box 1",
                    body = "Four cages sit fully inside Box 1: 8 + 6 + 13 + 10 = 37. That leaves only R3C3 uncovered inside Box 1, so R3C3 = 45 − 37 = 8.",
                    highlightCells = listOf(20),
                    secondaryCells = listOf(0, 1, 2, 9, 10, 11, 18, 19)
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Carry the digit across the border",
                    body = "Because R3C3 = 8 is part of the 2-cell 11-cage {R3C3, R3C4} crossing into Box 2, R3C4 must be 11 − 8 = 3 — and 3 is eliminated from every other cell in Box 2!",
                    highlightCells = listOf(20, 21),
                    arrows = listOf(HintArrow(20, 21)),
                    placedDigits = mapOf(20 to 8, 21 to 3)
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Solve the border cell",
                    body = "With innie R3C3 = 8 inside the 11-cage {R3C3, R3C4}, tap R3C4 and place 11 − 8.",
                    highlightCells = listOf(21),
                    secondaryCells = listOf(20),
                    placedDigits = mapOf(20 to 8)
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Finish the Killer path with cage-and-box chaining.",
                    highlightCells = listOf(20, 21)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Box 1 leaves innie R3C3 = 45 − 37 = 8 inside 11-cage {R3C3, R3C4}. Tap R3C4 and place 11 − 8.",
                targetCells = setOf(21),
                targetDigit = 3,
                candidateChoices = listOf(2, 3, 4, 6),
                hintText = "11 − 8 = 3.",
                successText = "Complete! You mastered the entire Killer path."
            ),
            quiz = LessonQuizQuestion(
                prompt = "After placing R3C4 = 3 from a cage crossing from Box 1 into Box 2, what else does that eliminate?",
                options = listOf("3 from the rest of Box 2, Row 3, and Column 4", "Only 3 from Box 1", "Nothing outside the cage"),
                correctIndex = 0,
                explanation = "A digit solved via cage–box interaction acts across its entire row, column, and new 3×3 box."
            )
        )
    )
}
