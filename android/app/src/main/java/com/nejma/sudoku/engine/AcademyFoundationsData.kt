package com.nejma.sudoku.engine

/**
 * Sections 1 & 2 of the Academy winding route:
 *  - Foundations (3 lessons)
 *  - Locked Sets (9 lessons)
 */
internal object AcademyFoundationsData {

    val LESSONS: List<AcademyLesson> = listOf(
        // 1. Full House
        AcademyLesson(
            id = "full_house",
            order = 1,
            section = AcademySection.FOUNDATIONS,
            title = "Full House",
            subtitle = "Last empty cell in a house",
            techniqueTag = "House",
            rewardPoints = 30,
            baseGrid = mapOf(
                0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 6, 6 to 7, 7 to 8,
                9 to 4, 18 to 7, 27 to 2, 36 to 3, 45 to 5, 54 to 6, 63 to 8
            ),
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Count to nine",
                    body = "A Full House occurs when a row, column, or 3×3 box already has 8 filled digits and only 1 empty square left.",
                    highlightCells = listOf(8),
                    secondaryCells = (0..7).toList()
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Drop in the missing digit",
                    body = "Row 1 holds 1–8. Only 9 is missing, so R1C9 must be 9 immediately without checking any other house.",
                    highlightCells = listOf(8),
                    secondaryCells = (0..7).toList(),
                    placedDigits = mapOf(8 to 9)
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Finish Column 1",
                    body = "Tap the single empty cell in Column 1 and place the digit missing from 1–9.",
                    highlightCells = listOf(72),
                    secondaryCells = listOf(0, 9, 18, 27, 36, 45, 54, 63)
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Confirm how to recognize a Full House on any board.",
                    highlightCells = listOf(8),
                    secondaryCells = (0..7).toList()
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R9C1 and place the missing digit to finish Column 1.",
                targetCells = setOf(72),
                targetDigit = 9,
                candidateChoices = listOf(1, 3, 7, 9),
                hintText = "Column 1 has 1, 2, 3, 4, 5, 6, 7, and 8.",
                successText = "Exact! 9 completes the Full House in Column 1."
            ),
            quiz = LessonQuizQuestion(
                prompt = "When do you have a Full House?",
                options = listOf(
                    "When a row, column, or box has 8 digits placed and 1 empty cell",
                    "When two cells share the same pair of candidates",
                    "When a digit appears twice in one box"
                ),
                correctIndex = 0,
                explanation = "With 8 of 9 digits already placed in a single house, the remaining cell must take the missing digit."
            )
        ),

        // 2. Naked Single
        AcademyLesson(
            id = "naked_single",
            order = 2,
            section = AcademySection.FOUNDATIONS,
            title = "Naked Single",
            subtitle = "Only one candidate survives",
            techniqueTag = "Single",
            rewardPoints = 40,
            baseGrid = mapOf(
                0 to 5, 1 to 3, 2 to 4, 3 to 6, 4 to 7, 5 to 8,
                9 to 6, 10 to 7, 11 to 2,
                18 to 1, 19 to 9, 20 to 8,
                35 to 1, 44 to 9, 53 to 4, 62 to 7,
                // exercise cell R5C5: its row and column leave only 2
                36 to 3, 37 to 5, 39 to 1, 58 to 4, 67 to 6, 76 to 8
            ),
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Cross-check all three houses",
                    body = "A Naked Single happens when a cell sees 8 different digits across its row, column, and box, leaving just 1 valid digit.",
                    highlightCells = listOf(8),
                    secondaryCells = listOf(0, 1, 2, 3, 4, 5, 35, 44, 53)
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Only one survivor remains",
                    body = "R1C9 sees 3, 4, 5, 6, 7, 8 in Row 1 and 1, 9, 4 in Column 9 — leaving only a single valid candidate: 2.",
                    highlightCells = listOf(8),
                    secondaryCells = listOf(0, 1, 2, 3, 4, 5, 35, 44, 53),
                    candidateBadges = mapOf(8 to listOf(2)),
                    placedDigits = mapOf(8 to 2)
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Find the survivor",
                    body = "Check Row 5 and Column 5. Tap the highlighted target and choose its lone candidate.",
                    highlightCells = listOf(40),
                    secondaryCells = listOf(4, 36, 37, 39, 44, 58, 67, 76)
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Spot the difference between a Naked Single and a Full House.",
                    highlightCells = listOf(8)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "R5C5 already sees 1, 3, 4, 5, 6, 7, 8, and 9 across its peers. Place the survivor.",
                targetCells = setOf(40),
                targetDigit = 2,
                candidateChoices = listOf(2, 3, 6, 9),
                hintText = "Only one digit from 1–9 isn't blocked by Row 5 or Column 5.",
                successText = "Clean deduction — 2 is the only candidate left for R5C5."
            ),
            quiz = LessonQuizQuestion(
                prompt = "What makes a Naked Single different from a Full House?",
                options = listOf(
                    "The cell combines eliminations from its row, column, AND box",
                    "It only works in Killer Sudoku",
                    "It eliminates digits from other rows"
                ),
                correctIndex = 0,
                explanation = "A single house may still have multiple blanks, yet the intersection of all three peer houses leaves only 1 candidate."
            )
        ),

        // 3. Hidden Single
        AcademyLesson(
            id = "hidden_single",
            order = 3,
            section = AcademySection.FOUNDATIONS,
            title = "Hidden Single",
            subtitle = "Only home for a digit",
            techniqueTag = "Single",
            rewardPoints = 50,
            baseGrid = mapOf(
                13 to 7, 25 to 7, 45 to 7,
                0 to 1, 2 to 4, 9 to 6, 11 to 2, 18 to 3, 19 to 9
            ),
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Sweep with one digit",
                    body = "Even if a cell holds many pencil marks, a digit is a Hidden Single if it can only fit in ONE square of a row, column, or box.",
                    highlightCells = listOf(13, 25),
                    secondaryCells = listOf(9, 11, 12, 10, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 26)
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Cross-hatch Box 1",
                    body = "Rows 2 and 3 already have 7s, and R1C1 & R1C3 are filled. Only R1C2 remains for 7 in Box 1.",
                    highlightCells = listOf(1),
                    secondaryCells = listOf(0, 2, 9, 10, 11, 18, 19, 20),
                    arrows = listOf(HintArrow(13, 10), HintArrow(25, 20)),
                    placedDigits = mapOf(1 to 7)
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Place the hidden 7",
                    body = "Tap the only cell in Box 1 where 7 can sit, then place 7.",
                    highlightCells = listOf(1),
                    secondaryCells = listOf(9, 10, 11, 18, 19, 20),
                    candidateBadges = mapOf(1 to listOf(5, 7, 8))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Test your instinct for Hidden Singles.",
                    highlightCells = listOf(1)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap the lone square in Box 1 where 7 can live.",
                targetCells = setOf(1),
                targetDigit = 7,
                candidateChoices = listOf(5, 7, 8),
                hintText = "7 is blocked in Rows 2 and 3 by existing 7s.",
                successText = "Yes! Even with notes {5, 7, 8}, 7 has no other home in Box 1."
            ),
            quiz = LessonQuizQuestion(
                prompt = "A cell has notes {3, 5, 7}. When is 7 a Hidden Single?",
                options = listOf(
                    "When no other cell in the same row, column, or box can hold 7",
                    "Whenever 7 is the largest candidate in the cell",
                    "When 7 appears in all three boxes of the band"
                ),
                correctIndex = 0,
                explanation = "Hidden means other candidates may still sit in that cell, yet only that cell can take the digit in its house."
            )
        ),

        // 4. Pointing Pair
        AcademyLesson(
            id = "pointing_pair",
            order = 4,
            section = AcademySection.LOCKED_SETS,
            title = "Pointing Pair",
            subtitle = "Two box cells claim a line",
            techniqueTag = "Locked",
            rewardPoints = 60,
            baseGrid = mapOf(0 to 1, 9 to 2, 18 to 3, 2 to 4, 11 to 5, 20 to 6, 19 to 9),
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Confined to one line",
                    body = "When a digit's only two spots in a box lie in the same row or column, that digit MUST be placed in one of those two cells.",
                    highlightCells = listOf(1, 10),
                    candidateBadges = mapOf(1 to listOf(7, 8), 10 to listOf(7, 8), 37 to listOf(7, 2), 64 to listOf(7, 4))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Eliminate down the column",
                    body = "Because Box 1's 7 is locked to Column 2 (R1C2 & R2C2), remove 7 from R5C2 and R8C2 outside Box 1.",
                    highlightCells = listOf(1, 10),
                    secondaryCells = listOf(37, 64),
                    arrows = listOf(HintArrow(10, 37, isElimination = true), HintArrow(10, 64, isElimination = true)),
                    eliminatedCandidates = mapOf(37 to listOf(7), 64 to listOf(7))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Target the elimination",
                    body = "Tap R5C2 (or R8C2) to remove the impossible 7 candidate.",
                    highlightCells = listOf(37, 64),
                    secondaryCells = listOf(1, 10),
                    candidateBadges = mapOf(1 to listOf(7, 8), 10 to listOf(7, 8), 37 to listOf(2, 7), 64 to listOf(4, 7))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Check where a Pointing Pair eliminates candidates.",
                    highlightCells = listOf(1, 10)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap a cell outside Box 1 in Column 2 where candidate 7 can be eliminated.",
                targetCells = setOf(37, 64),
                hintText = "Look along Column 2 below Box 1.",
                successText = "Spot on — Box 1 claims Column 2's 7, clearing R5C2 and R8C2."
            ),
            quiz = LessonQuizQuestion(
                prompt = "Where does a Pointing Pair eliminate the locked digit?",
                options = listOf(
                    "In the rest of that row or column, outside the box",
                    "Inside every other cell of the same box",
                    "Nowhere until a third cell joins"
                ),
                correctIndex = 0,
                explanation = "The box already reserves the digit along that line, so outside cells on the line cannot contain it."
            )
        ),

        // 5. Pointing Triple
        AcademyLesson(
            id = "pointing_triple",
            order = 5,
            section = AcademySection.LOCKED_SETS,
            title = "Pointing Triple",
            subtitle = "Three box cells claim a line",
            techniqueTag = "Locked",
            rewardPoints = 65,
            baseGrid = mapOf(0 to 4, 1 to 6, 2 to 9, 18 to 1, 19 to 3, 20 to 8),
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Same rule, three cells",
                    body = "A Pointing Triple works just like a Pointing Pair: all 3 spots for a digit inside a box fall along one single row or column.",
                    highlightCells = listOf(9, 10, 11),
                    candidateBadges = mapOf(9 to listOf(5, 7), 10 to listOf(5, 2), 11 to listOf(5, 7), 14 to listOf(5, 4), 16 to listOf(5, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Sweep across Row 2",
                    body = "In Box 1, digit 5 can only sit in R2C1, R2C2, or R2C3. Remove 5 from R2C6 and R2C8.",
                    highlightCells = listOf(9, 10, 11),
                    secondaryCells = listOf(14, 16),
                    arrows = listOf(HintArrow(11, 14, isElimination = true), HintArrow(11, 16, isElimination = true)),
                    eliminatedCandidates = mapOf(14 to listOf(5), 16 to listOf(5))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Clear the beam",
                    body = "Tap a cell in Row 2 outside Box 1 that loses candidate 5.",
                    highlightCells = listOf(14, 16),
                    secondaryCells = listOf(9, 10, 11),
                    candidateBadges = mapOf(9 to listOf(5), 10 to listOf(5), 11 to listOf(5), 14 to listOf(4, 5), 16 to listOf(5, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Verify when a Pointing Triple is valid.",
                    highlightCells = listOf(9, 10, 11)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R2C6 or R2C8 to clear 5 outside Box 1.",
                targetCells = setOf(14, 16),
                hintText = "Follow Row 2 past Box 1's right border.",
                successText = "Nice! All three 5s of Box 1 lie in Row 2, so Row 2 outside Box 1 loses 5."
            ),
            quiz = LessonQuizQuestion(
                prompt = "What is required for a valid Pointing Triple on digit d?",
                options = listOf(
                    "All candidates for d in that box lie in one row or column (3 cells)",
                    "Only 2 boxes in the band share digit d",
                    "The 3 cells contain only 3 digits total"
                ),
                correctIndex = 0,
                explanation = "No other cell in the box may hold d; confining it to 3 aligned cells clears the rest of the line."
            )
        ),

        // 6. Box/Line Reduction
        AcademyLesson(
            id = "box_line_reduction",
            order = 6,
            section = AcademySection.LOCKED_SETS,
            title = "Box/Line Reduction",
            subtitle = "Line claims the box",
            techniqueTag = "Claiming",
            rewardPoints = 70,
            baseGrid = mapOf(3 to 2, 4 to 8, 5 to 6, 6 to 1, 7 to 9, 8 to 5),
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "The mirror of Pointing",
                    body = "If every candidate for a digit in a ROW or COLUMN sits inside ONE single box, that digit is claimed by the line — remove it from the rest of the box.",
                    highlightCells = listOf(0, 1, 2),
                    candidateBadges = mapOf(0 to listOf(3, 7), 1 to listOf(3, 4), 2 to listOf(3, 4), 10 to listOf(3, 8), 19 to listOf(3, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Eliminate inside Box 1",
                    body = "Row 1's only 3s are inside Box 1. Therefore R2C2 and R3C2 cannot be 3.",
                    highlightCells = listOf(0, 1, 2),
                    secondaryCells = listOf(10, 19),
                    arrows = listOf(HintArrow(1, 10, isElimination = true), HintArrow(1, 19, isElimination = true)),
                    eliminatedCandidates = mapOf(10 to listOf(3), 19 to listOf(3))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Trim the box",
                    body = "Tap R2C2 or R3C2 to eliminate the claimed 3 inside Box 1.",
                    highlightCells = listOf(10, 19),
                    secondaryCells = listOf(0, 1, 2),
                    candidateBadges = mapOf(0 to listOf(3), 1 to listOf(3), 10 to listOf(3, 8), 19 to listOf(3, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Compare Pointing and Box/Line Reduction.",
                    highlightCells = listOf(0, 1, 2)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap a cell inside Box 1 outside Row 1 that loses candidate 3.",
                targetCells = setOf(10, 19),
                hintText = "Stay inside Box 1, below Row 1.",
                successText = "Correct! Row 1 already supplies Box 1's 3, clearing R2C2 and R3C2."
            ),
            quiz = LessonQuizQuestion(
                prompt = "In Box/Line Reduction (Claiming), which cells lose the candidate?",
                options = listOf(
                    "Other cells in the same BOX outside the claiming line",
                    "Other cells in the same line outside the box",
                    "Only diagonal cells across the grid"
                ),
                correctIndex = 0,
                explanation = "Because the line MUST place the digit inside that box, no other square in the box may hold it."
            )
        ),

        // 7. Naked Pair
        AcademyLesson(
            id = "naked_pair",
            order = 7,
            section = AcademySection.LOCKED_SETS,
            title = "Naked Pair",
            subtitle = "Two cells lock two digits",
            techniqueTag = "Pair",
            rewardPoints = 75,
            baseGrid = mapOf(0 to 1, 1 to 2, 3 to 5, 5 to 6, 7 to 9),
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Spot the twin notes",
                    body = "Two cells in the same house with only {3, 4} as candidates lock 3 and 4 exclusively to those two squares.",
                    highlightCells = listOf(2, 4),
                    candidateBadges = mapOf(2 to listOf(3, 4), 4 to listOf(3, 4), 6 to listOf(3, 7, 8), 8 to listOf(4, 7, 8))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Clear the peers",
                    body = "Strip 3 and 4 from R1C7 and R1C9 — leaving a fresh {7, 8} pair in Row 1.",
                    highlightCells = listOf(2, 4),
                    secondaryCells = listOf(6, 8),
                    arrows = listOf(HintArrow(2, 6, isElimination = true), HintArrow(4, 8, isElimination = true)),
                    eliminatedCandidates = mapOf(6 to listOf(3), 8 to listOf(4))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Eliminate from peers",
                    body = "Tap R1C7 or R1C9 where 3 or 4 must be removed.",
                    highlightCells = listOf(6, 8),
                    secondaryCells = listOf(2, 4),
                    candidateBadges = mapOf(2 to listOf(3, 4), 4 to listOf(3, 4), 6 to listOf(3, 7, 8), 8 to listOf(4, 7, 8))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Confirm how Naked Pairs work.",
                    highlightCells = listOf(2, 4)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap a peer cell in Row 1 that loses 3 or 4.",
                targetCells = setOf(6, 8),
                hintText = "Ignore the locked {3,4} cells; tap the others in Row 1.",
                successText = "Great eye — peers R1C7 and R1C9 shed 3 and 4."
            ),
            quiz = LessonQuizQuestion(
                prompt = "Two cells in a box contain only {2, 6}. What follows?",
                options = listOf(
                    "Remove 2 and 6 from every other cell in that box",
                    "Place 2 immediately in the left cell",
                    "Remove all other digits from the row"
                ),
                correctIndex = 0,
                explanation = "You don't yet know which holds 2 or 6, only that no other cell in their shared house can use either."
            )
        ),

        // 8. Naked Triple
        AcademyLesson(
            id = "naked_triple",
            order = 8,
            section = AcademySection.LOCKED_SETS,
            title = "Naked Triple",
            subtitle = "Three cells lock three digits",
            techniqueTag = "Triple",
            rewardPoints = 85,
            baseGrid = mapOf(0 to 9, 1 to 8, 5 to 7, 7 to 6),
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Subsets count too",
                    body = "Three cells in a house whose combined candidates contain only 3 digits — like {1,2}, {2,3}, {1,3} — lock all 3 digits together.",
                    highlightCells = listOf(2, 3, 4),
                    candidateBadges = mapOf(2 to listOf(1, 2), 3 to listOf(2, 3), 4 to listOf(1, 3), 6 to listOf(1, 4, 5), 8 to listOf(3, 4, 5))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Trim the row",
                    body = "Neither cell needs all 3 marks! Together R1C3–C5 reserve {1, 2, 3}, removing 1 from R1C7 and 3 from R1C9.",
                    highlightCells = listOf(2, 3, 4),
                    secondaryCells = listOf(6, 8),
                    arrows = listOf(HintArrow(4, 6, isElimination = true), HintArrow(3, 8, isElimination = true)),
                    eliminatedCandidates = mapOf(6 to listOf(1), 8 to listOf(3))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Find an affected cell",
                    body = "Tap a cell in Row 1 outside the triple that loses a candidate.",
                    highlightCells = listOf(6, 8),
                    secondaryCells = listOf(2, 3, 4),
                    candidateBadges = mapOf(2 to listOf(1, 2), 3 to listOf(2, 3), 4 to listOf(1, 3), 6 to listOf(1, 4, 5), 8 to listOf(3, 4, 5))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Check what counts as a valid Naked Triple.",
                    highlightCells = listOf(2, 3, 4)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R1C7 or R1C9 where a digit from {1, 2, 3} is cleared.",
                targetCells = setOf(6, 8),
                hintText = "Look outside columns 3, 4, and 5.",
                successText = "Exactly right — {1, 2, 3} are locked in the triple."
            ),
            quiz = LessonQuizQuestion(
                prompt = "Which set of 3 cells in one row forms a Naked Triple?",
                options = listOf(
                    "{1, 2}, {2, 3}, and {1, 3}",
                    "{1, 2, 3}, {2, 3, 4}, and {1, 3}",
                    "{1, 2}, {2, 5}, and {3, 4}"
                ),
                correctIndex = 0,
                explanation = "The union of candidates across all 3 cells must contain exactly 3 digits total."
            )
        ),

        // 9. Naked Quad
        AcademyLesson(
            id = "naked_quad",
            order = 9,
            section = AcademySection.LOCKED_SETS,
            title = "Naked Quad",
            subtitle = "Four cells lock four digits",
            techniqueTag = "Quad",
            rewardPoints = 95,
            baseGrid = mapOf(4 to 9),
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Four squares, four digits",
                    body = "When 4 cells in a house contain only candidates from a 4-digit union (e.g. {1, 2, 3, 4}), those 4 digits are banned from the remaining cells.",
                    highlightCells = listOf(0, 1, 2, 3),
                    candidateBadges = mapOf(
                        0 to listOf(1, 2), 1 to listOf(2, 3), 2 to listOf(3, 4), 3 to listOf(1, 4),
                        5 to listOf(1, 5, 6), 8 to listOf(4, 7, 8)
                    )
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Protect the rest of the row",
                    body = "Remove 1, 2, 3, and 4 from R1C6 and R1C9 — often turning the remaining cells into pairs or singles.",
                    highlightCells = listOf(0, 1, 2, 3),
                    secondaryCells = listOf(5, 8),
                    eliminatedCandidates = mapOf(5 to listOf(1), 8 to listOf(4))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Apply the quad",
                    body = "Tap a cell outside the {1,2,3,4} quad to eliminate its overlapping digit.",
                    highlightCells = listOf(5, 8),
                    secondaryCells = listOf(0, 1, 2, 3),
                    candidateBadges = mapOf(5 to listOf(1, 5, 6), 8 to listOf(4, 7, 8))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Spot the shortcut between a Naked Quad and a Hidden Set.",
                    highlightCells = listOf(0, 1, 2, 3)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R1C6 or R1C9 to trim away {1, 2, 3, 4}.",
                targetCells = setOf(5, 8),
                hintText = "Choose one of the cells to the right of the 4-cell quad.",
                successText = "Done! The remaining cells are freed of {1,2,3,4}."
            ),
            quiz = LessonQuizQuestion(
                prompt = "A row has 7 empty cells, and 4 form a Naked Quad. What must the other 3 cells form?",
                options = listOf(
                    "A Hidden Triple holding the remaining 3 digits",
                    "An X-Wing",
                    "A BUG+1 pattern"
                ),
                correctIndex = 0,
                explanation = "Naked and Hidden subsets are always exact complements inside the same house."
            )
        ),

        // 10. Hidden Pair
        AcademyLesson(
            id = "hidden_pair",
            order = 10,
            section = AcademySection.LOCKED_SETS,
            title = "Hidden Pair",
            subtitle = "Two digits share two cells",
            techniqueTag = "Hidden",
            rewardPoints = 80,
            baseGrid = mapOf(0 to 9, 9 to 5, 18 to 8),
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Buried under extra notes",
                    body = "When digits 6 and 7 appear as candidates in ONLY two cells of a box, erase every other candidate from those two cells.",
                    highlightCells = listOf(1, 2),
                    candidateBadges = mapOf(1 to listOf(2, 4, 6, 7), 2 to listOf(3, 4, 6, 7), 10 to listOf(2, 3, 4), 19 to listOf(1, 2, 4))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Unmask the pair",
                    body = "Because 6 and 7 live nowhere else in Box 1, strip 2, 3, and 4 from R1C2 and R1C3.",
                    highlightCells = listOf(1, 2),
                    candidateBadges = mapOf(1 to listOf(6, 7), 2 to listOf(6, 7)),
                    eliminatedCandidates = mapOf(1 to listOf(2, 4), 2 to listOf(3, 4))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Tap the hidden home",
                    body = "Tap one of the two cells that gets stripped down to {6, 7}.",
                    highlightCells = listOf(1, 2),
                    secondaryCells = listOf(10, 19),
                    candidateBadges = mapOf(1 to listOf(2, 6, 7), 2 to listOf(3, 6, 7), 10 to listOf(2, 3))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Make sure you eliminate from the right cells.",
                    highlightCells = listOf(1, 2)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R1C2 or R1C3 — the cells holding the Hidden Pair {6, 7}.",
                targetCells = setOf(1, 2),
                hintText = "Look for the two cells containing both 6 and 7.",
                successText = "Clean unmasking! Extra candidates vanish from R1C2 and R1C3."
            ),
            quiz = LessonQuizQuestion(
                prompt = "When you find a Hidden Pair {6, 7}, which candidates do you erase?",
                options = listOf(
                    "All OTHER digits (not 6 or 7) inside those two cells",
                    "6 and 7 from the other cells in the house",
                    "Every even digit in the box"
                ),
                correctIndex = 0,
                explanation = "6 and 7 are already absent from other cells — erasing the extra notes INSIDE the pair turns it into a Naked Pair."
            )
        ),

        // 11. Hidden Triple
        AcademyLesson(
            id = "hidden_triple",
            order = 11,
            section = AcademySection.LOCKED_SETS,
            title = "Hidden Triple",
            subtitle = "Three digits confined to three cells",
            techniqueTag = "Hidden",
            rewardPoints = 90,
            baseGrid = mapOf(0 to 9, 1 to 8),
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Three hidden guests",
                    body = "If digits 2, 5, and 7 appear only inside R1C3, R1C4, and R1C5 in Row 1, strip every other note out of those three squares.",
                    highlightCells = listOf(2, 3, 4),
                    candidateBadges = mapOf(2 to listOf(2, 5, 1), 3 to listOf(5, 7, 4), 4 to listOf(2, 7, 6), 6 to listOf(1, 4, 6))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Erase the impostors",
                    body = "Only {2, 5, 7} may remain in R1C3–C5, clearing 1, 4, and 6 from them immediately.",
                    highlightCells = listOf(2, 3, 4),
                    eliminatedCandidates = mapOf(2 to listOf(1), 3 to listOf(4), 4 to listOf(6))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Reveal the triple",
                    body = "Tap one of the three cells containing the Hidden Triple {2, 5, 7}.",
                    highlightCells = listOf(2, 3, 4),
                    secondaryCells = listOf(6),
                    candidateBadges = mapOf(2 to listOf(1, 2, 5), 3 to listOf(4, 5, 7), 4 to listOf(2, 6, 7))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Check what gets removed in a Hidden Triple.",
                    highlightCells = listOf(2, 3, 4)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R1C3, R1C4, or R1C5 to lock in the Hidden Triple.",
                targetCells = setOf(2, 3, 4),
                hintText = "Choose one of the three highlighted cells holding 2, 5, or 7.",
                successText = "Nice — digits 1, 4, and 6 are cleared from those three cells."
            ),
            quiz = LessonQuizQuestion(
                prompt = "In a Hidden Triple, must all three digits appear in every one of the three cells?",
                options = listOf(
                    "No — each digit only needs to be confined to those 3 cells overall",
                    "Yes — every cell must hold all three digits",
                    "Only in corner boxes"
                ),
                correctIndex = 0,
                explanation = "Subsets like {2,5}, {5,7}, {2,7} still count as a Hidden Triple whenever 2, 5, and 7 appear nowhere else in the house."
            )
        ),

        // 12. Hidden Quad
        AcademyLesson(
            id = "hidden_quad",
            order = 12,
            section = AcademySection.LOCKED_SETS,
            title = "Hidden Quad",
            subtitle = "Four digits confined to four cells",
            techniqueTag = "Hidden",
            rewardPoints = 100,
            baseGrid = mapOf(8 to 9),
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Four buried digits",
                    body = "When four digits (say {1, 2, 3, 4}) appear ONLY in four cells of a house, remove all other candidate notes from those four cells.",
                    highlightCells = listOf(0, 1, 2, 3),
                    candidateBadges = mapOf(
                        0 to listOf(1, 2, 7), 1 to listOf(2, 3, 8),
                        2 to listOf(3, 4, 5), 3 to listOf(1, 4, 6),
                        5 to listOf(5, 6, 7)
                    )
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Clear the clutter",
                    body = "Stripping 5, 6, 7, and 8 from R1C1–C4 simplifies the entire row and often unmasks a Naked Pair or Single.",
                    highlightCells = listOf(0, 1, 2, 3),
                    eliminatedCandidates = mapOf(0 to listOf(7), 1 to listOf(8), 2 to listOf(5), 3 to listOf(6))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Spot the quad cell",
                    body = "Tap any cell in the Hidden Quad {1, 2, 3, 4} to strip its extra notes.",
                    highlightCells = listOf(0, 1, 2, 3),
                    secondaryCells = listOf(5),
                    candidateBadges = mapOf(0 to listOf(1, 2, 7), 1 to listOf(2, 3, 8), 2 to listOf(3, 4, 5), 3 to listOf(1, 4, 6))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Review how to hunt for Hidden Quads quickly.",
                    highlightCells = listOf(0, 1, 2, 3)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap one of the four cells (R1C1–C4) forming the Hidden Quad.",
                targetCells = setOf(0, 1, 2, 3),
                hintText = "Stay within the first four columns of Row 1.",
                successText = "Cleared! Now R1C1–C4 hold only {1, 2, 3, 4}."
            ),
            quiz = LessonQuizQuestion(
                prompt = "What is often the fastest way to spot a Hidden Quad?",
                options = listOf(
                    "Look for its complement: a smaller Naked Pair/Triple in the remaining cells",
                    "Only check diagonal cells",
                    "Wait until the puzzle is solved"
                ),
                correctIndex = 0,
                explanation = "Inside any 9-cell house, a Hidden Quad is simply the leftover twin of a smaller Naked set."
            )
        )
    )
}
