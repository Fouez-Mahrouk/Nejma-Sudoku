package com.nejma.sudoku.engine

/**
 * Sections 3 & 4 of the Academy winding route:
 *  - Patterns (9 lessons)
 *  - Wings & Rectangles (8 lessons)
 */
internal object AcademyPatternsData {

    val LESSONS: List<AcademyLesson> = listOf(
        // 13. X-Wing
        AcademyLesson(
            id = "x_wing",
            order = 13,
            section = AcademySection.PATTERNS,
            title = "X-Wing",
            subtitle = "Two-row rectangle symmetry",
            techniqueTag = "Fish",
            rewardPoints = 110,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Spot the rectangle",
                    body = "When a digit (5) appears only twice in two different rows — and both pairs align in the same two columns — it forms an X-Wing.",
                    highlightCells = listOf(11, 15, 56, 60),
                    candidateBadges = mapOf(11 to listOf(5), 15 to listOf(5), 56 to listOf(5), 60 to listOf(5), 38 to listOf(5, 8), 42 to listOf(5, 2)),
                    arrows = listOf(HintArrow(11, 60), HintArrow(15, 56))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Two diagonals, one truth",
                    body = "Either R2C3 & R7C7 are 5, or R2C7 & R7C3 are 5. Either way, Columns 3 and 7 already have 5, clearing R5C3 and R5C7.",
                    highlightCells = listOf(11, 15, 56, 60),
                    secondaryCells = listOf(38, 42),
                    eliminatedCandidates = mapOf(38 to listOf(5), 42 to listOf(5))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Cut the beam",
                    body = "Tap a cell outside the X-Wing in Columns 3 or 7 that loses candidate 5.",
                    highlightCells = listOf(38, 42),
                    secondaryCells = listOf(11, 15, 56, 60),
                    candidateBadges = mapOf(11 to listOf(5), 15 to listOf(5), 56 to listOf(5), 60 to listOf(5), 38 to listOf(5, 8), 42 to listOf(5, 2))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Confirm how X-Wing eliminations travel.",
                    highlightCells = listOf(11, 15, 56, 60)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R5C3 or R5C7 to eliminate candidate 5.",
                targetCells = setOf(38, 42),
                hintText = "Follow Columns 3 and 7 between Rows 2 and 7.",
                successText = "Exact! Both diagonal cases kill 5 in R5C3 and R5C7."
            ),
            quiz = LessonQuizQuestion(
                prompt = "If an X-Wing's defining pairs are in two ROWS, where do you eliminate?",
                options = listOf(
                    "From the rest of the two aligned COLUMNS",
                    "From the rest of the two rows",
                    "From the four corners themselves"
                ),
                correctIndex = 0,
                explanation = "The two rows are already restricted; the eliminations travel perpendicularly down the two columns."
            )
        ),

        // 14. Skyscraper
        AcademyLesson(
            id = "skyscraper",
            order = 14,
            section = AcademySection.PATTERNS,
            title = "Skyscraper",
            subtitle = "Uneven two-tower fish",
            techniqueTag = "Fish",
            rewardPoints = 115,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "One aligned base, offset roofs",
                    body = "In Columns 2 and 6, candidate 4 appears only twice each. Their bottom ends share Row 8, while their roofs sit at R2C2 and R3C6.",
                    highlightCells = listOf(10, 23, 64, 68),
                    candidateBadges = mapOf(10 to listOf(4), 23 to listOf(4), 64 to listOf(4), 68 to listOf(4), 14 to listOf(4, 7)),
                    arrows = listOf(HintArrow(10, 64), HintArrow(64, 68), HintArrow(68, 23))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "At least one roof is 4",
                    body = "Both base cells can't be 4 together, so at least one roof (R2C2 or R3C6) MUST be 4. Any cell seeing BOTH roofs loses 4!",
                    highlightCells = listOf(10, 23),
                    secondaryCells = listOf(14),
                    arrows = listOf(HintArrow(10, 14, isElimination = true), HintArrow(23, 14, isElimination = true)),
                    eliminatedCandidates = mapOf(14 to listOf(4))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Spot the shared view",
                    body = "Tap the cell that sees BOTH roofs (R2C2 and R3C6).",
                    highlightCells = listOf(14),
                    secondaryCells = listOf(10, 23, 64, 68),
                    candidateBadges = mapOf(10 to listOf(4), 23 to listOf(4), 14 to listOf(4, 7))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Remember the golden rule of Skyscrapers.",
                    highlightCells = listOf(10, 23)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R2C6 — it sees R2C2 by row and R3C6 by column.",
                targetCells = setOf(14),
                hintText = "Find the intersection of Row 2 and Column 6.",
                successText = "Nice catch! R2C6 sees both skyscraper roofs, so 4 is out."
            ),
            quiz = LessonQuizQuestion(
                prompt = "Which cells lose the Skyscraper digit?",
                options = listOf(
                    "Any cell that can see BOTH unaligned roof cells",
                    "Only cells between the two base cells",
                    "Both base cells"
                ),
                correctIndex = 0,
                explanation = "At least one roof must be true, so any common peer of the two roofs is eliminated."
            )
        ),

        // 15. 2-String Kite
        AcademyLesson(
            id = "two_string_kite",
            order = 15,
            section = AcademySection.PATTERNS,
            title = "2-String Kite",
            subtitle = "Row + column linked through one box",
            techniqueTag = "Kite",
            rewardPoints = 120,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Two strings tied in a box",
                    body = "Find a digit with only 2 spots in a row and 2 spots in a column, where one end of each sits inside the same 3×3 box.",
                    highlightCells = listOf(1, 6, 11, 56),
                    candidateBadges = mapOf(1 to listOf(8), 6 to listOf(8), 11 to listOf(8), 56 to listOf(8), 60 to listOf(8, 3)),
                    arrows = listOf(HintArrow(6, 1), HintArrow(1, 11), HintArrow(11, 56))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Free ends kill their intersection",
                    body = "Both box ends can't be 8, so either R1C7 or R7C3 must be 8. Thus R7C7 (seeing both!) cannot hold 8.",
                    highlightCells = listOf(6, 56),
                    secondaryCells = listOf(60),
                    arrows = listOf(HintArrow(6, 60, isElimination = true), HintArrow(56, 60, isElimination = true)),
                    eliminatedCandidates = mapOf(60 to listOf(8))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Cut the tail",
                    body = "Tap the intersection cell where the two free kite ends meet.",
                    highlightCells = listOf(60),
                    secondaryCells = listOf(6, 56),
                    candidateBadges = mapOf(6 to listOf(8), 56 to listOf(8), 60 to listOf(3, 8))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Review the geometry of a 2-String Kite.",
                    highlightCells = listOf(1, 6, 11, 56)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R7C7 — the meeting point of Column 7 and Row 7.",
                targetCells = setOf(60),
                hintText = "Follow down from R1C7 and right from R7C3.",
                successText = "Bullseye — R7C7 loses 8 and turns into 3."
            ),
            quiz = LessonQuizQuestion(
                prompt = "Where must the two 'inside' endpoints of a 2-String Kite sit?",
                options = listOf(
                    "In the same 3×3 box (distinct cells)",
                    "On opposite diagonals of the board",
                    "In the same row"
                ),
                correctIndex = 0,
                explanation = "The shared box creates the weak link connecting the row's strong link to the column's strong link."
            )
        ),

        // 16. Empty Rectangle
        AcademyLesson(
            id = "empty_rectangle",
            order = 16,
            section = AcademySection.PATTERNS,
            title = "Empty Rectangle",
            subtitle = "Box cross meets a strong line",
            techniqueTag = "ER",
            rewardPoints = 125,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "A cross inside a box",
                    body = "In Box 1, all candidates for digit 6 lie on Row 2 or Column 2 (leaving the other 4 squares empty). Pair that with a 2-cell strong link in Column 7.",
                    highlightCells = listOf(10, 11, 19, 15, 60),
                    candidateBadges = mapOf(10 to listOf(6), 11 to listOf(6), 19 to listOf(6), 15 to listOf(6), 60 to listOf(6), 55 to listOf(6, 2)),
                    arrows = listOf(HintArrow(60, 15), HintArrow(15, 11))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Either way, R7C2 loses 6",
                    body = "If R7C7 is 6 → R7C2 can't be 6. If R2C7 is 6 → Box 1's Row 2 clears, forcing 6 into Column 2 → R7C2 can't be 6!",
                    highlightCells = listOf(10, 11, 19, 15, 60),
                    secondaryCells = listOf(55),
                    eliminatedCandidates = mapOf(55 to listOf(6))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Target the corner",
                    body = "Tap the intersection of Row 7 and Box 1's Column 2.",
                    highlightCells = listOf(55),
                    secondaryCells = listOf(19, 60),
                    candidateBadges = mapOf(55 to listOf(2, 6))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Confirm what 'Empty Rectangle' means inside a box.",
                    highlightCells = listOf(10, 11, 19)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R7C2 to remove candidate 6.",
                targetCells = setOf(55),
                hintText = "Look directly under Column 2 in Row 7.",
                successText = "Sharp! R7C2 loses 6 in both branches."
            ),
            quiz = LessonQuizQuestion(
                prompt = "What defines an Empty Rectangle (ER) in a 3×3 box?",
                options = listOf(
                    "All candidates for a digit lie inside one row and one column of that box",
                    "The box has no givens at all",
                    "Four candidates sit in the four corners of the box"
                ),
                correctIndex = 0,
                explanation = "Because one row + one column cover every occurrence, at least one arm must hold the digit."
            )
        ),

        // 17. Swordfish
        AcademyLesson(
            id = "swordfish",
            order = 17,
            section = AcademySection.PATTERNS,
            title = "Swordfish",
            subtitle = "Three-row fish pattern",
            techniqueTag = "Fish",
            rewardPoints = 130,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Scale X-Wing up to 3×3",
                    body = "In Rows 1, 4, and 8, digit 3 appears only inside Columns 2, 5, and 8. Three rows locked to three columns = Swordfish!",
                    highlightCells = listOf(1, 4, 28, 34, 67, 70),
                    candidateBadges = mapOf(
                        1 to listOf(3), 4 to listOf(3), 28 to listOf(3),
                        34 to listOf(3), 67 to listOf(3), 70 to listOf(3),
                        46 to listOf(3, 9)
                    )
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Sweep Columns 2, 5, and 8",
                    body = "Rows 1, 4, and 8 consume all three 3s across Columns 2, 5, and 8 — eliminating 3 from R6C2 and any other cell outside those rows.",
                    highlightCells = listOf(1, 4, 28, 34, 67, 70),
                    secondaryCells = listOf(46),
                    eliminatedCandidates = mapOf(46 to listOf(3))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Clear the extra fin",
                    body = "Tap R6C2 in Column 2 outside the three Swordfish rows.",
                    highlightCells = listOf(46),
                    secondaryCells = listOf(1, 28),
                    candidateBadges = mapOf(46 to listOf(3, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Verify the shape of a Swordfish.",
                    highlightCells = listOf(1, 4, 28, 34, 67, 70)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R6C2 to eliminate candidate 3.",
                targetCells = setOf(46),
                hintText = "Row 6 isn't one of the Swordfish rows (1, 4, 8), yet Column 2 is locked.",
                successText = "Yes! Removing 3 from R6C2 resolves the cell to 9."
            ),
            quiz = LessonQuizQuestion(
                prompt = "Does every row of a Swordfish need all 3 columns as candidates?",
                options = listOf(
                    "No — each row only needs 2 or 3 candidates confined within those 3 columns",
                    "Yes — all 9 intersections must be present",
                    "Only when it is a Killer puzzle"
                ),
                correctIndex = 0,
                explanation = "As long as the union of columns across the 3 rows equals 3, the Swordfish holds."
            )
        ),

        // 18. Jellyfish
        AcademyLesson(
            id = "jellyfish",
            order = 18,
            section = AcademySection.PATTERNS,
            title = "Jellyfish",
            subtitle = "Four-row fish pattern",
            techniqueTag = "Fish",
            rewardPoints = 140,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "The 4×4 big sibling",
                    body = "In four rows (1, 3, 6, 8), digit 9 only appears within four columns (1, 4, 6, 9). Those four lines lock all four 9s.",
                    highlightCells = listOf(0, 3, 21, 23, 45, 53, 68, 71),
                    candidateBadges = mapOf(0 to listOf(9), 3 to listOf(9), 21 to listOf(9), 23 to listOf(9), 45 to listOf(9), 53 to listOf(9), 68 to listOf(9), 71 to listOf(9), 36 to listOf(9, 4))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Eliminate down the four columns",
                    body = "Remove 9 from R5C1 and every other cell in Columns 1, 4, 6, and 9 that lies outside Rows 1, 3, 6, and 8.",
                    highlightCells = listOf(0, 3, 21, 23, 45, 53, 68, 71),
                    secondaryCells = listOf(36),
                    eliminatedCandidates = mapOf(36 to listOf(9))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Trim Column 1",
                    body = "Tap R5C1 to clear candidate 9.",
                    highlightCells = listOf(36),
                    secondaryCells = listOf(0, 45),
                    candidateBadges = mapOf(36 to listOf(4, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Know your fish family sizes.",
                    highlightCells = listOf(0, 3, 21, 23)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R5C1 to eliminate 9 via the Jellyfish.",
                targetCells = setOf(36),
                hintText = "Look in Column 1 on Row 5.",
                successText = "Clean cut — R5C1 loses 9!"
            ),
            quiz = LessonQuizQuestion(
                prompt = "How many base rows and cover columns form a Jellyfish?",
                options = listOf("4 rows and 4 columns", "3 rows and 3 columns", "2 rows and 2 columns"),
                correctIndex = 0,
                explanation = "X-Wing = 2×2, Swordfish = 3×3, Jellyfish = 4×4."
            )
        ),

        // 19. Remote Pair
        AcademyLesson(
            id = "remote_pair",
            order = 19,
            section = AcademySection.PATTERNS,
            title = "Remote Pair",
            subtitle = "Even chain of identical pairs",
            techniqueTag = "Pair",
            rewardPoints = 125,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Alternating twin cells",
                    body = "Link an even-length chain of cells holding the exact same bivalue pair {4, 7}: R1C1 → R1C6 → R5C6 → R5C9.",
                    highlightCells = listOf(0, 5, 41, 44),
                    candidateBadges = mapOf(0 to listOf(4, 7), 5 to listOf(4, 7), 41 to listOf(4, 7), 44 to listOf(4, 7), 36 to listOf(4, 7, 2)),
                    arrows = listOf(HintArrow(0, 5), HintArrow(5, 41), HintArrow(41, 44))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Opposite colors kill both digits",
                    body = "Since the chain has 4 cells (even), R1C1 and R5C9 hold OPPOSITE values. R5C1 sees both — so neither 4 nor 7 can live there!",
                    highlightCells = listOf(0, 44),
                    secondaryCells = listOf(36),
                    eliminatedCandidates = mapOf(36 to listOf(4, 7))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Clear both digits",
                    body = "Tap R5C1, which sees both ends of the Remote Pair chain.",
                    highlightCells = listOf(36),
                    secondaryCells = listOf(0, 44),
                    candidateBadges = mapOf(36 to listOf(2, 4, 7))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Check why chain length must be even.",
                    highlightCells = listOf(0, 5, 41, 44)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R5C1 to remove both 4 and 7.",
                targetCells = setOf(36),
                hintText = "Find the cell sharing Column 1 with R1C1 and Row 5 with R5C9.",
                successText = "Awesome — both 4 and 7 vanish from R5C1, leaving 2!"
            ),
            quiz = LessonQuizQuestion(
                prompt = "How many cells must be in a Remote Pair chain for opposite endpoints to eliminate BOTH digits?",
                options = listOf(
                    "An even number (4, 6, 8…)",
                    "An odd number (3, 5, 7…)",
                    "Always exactly 2"
                ),
                correctIndex = 0,
                explanation = "Color A → B → A → B guarantees the first and last cells always take opposite digits."
            )
        ),

        // 20. Simple Coloring
        AcademyLesson(
            id = "simple_coloring",
            order = 20,
            section = AcademySection.PATTERNS,
            title = "Simple Coloring",
            subtitle = "Two-color conjugate traps",
            techniqueTag = "Color",
            rewardPoints = 135,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Paint strong links A and B",
                    body = "Follow strong links (houses with exactly 2 spots) for digit 2, alternating colors: Blue (R1C2, R5C7) vs Gold (R1C7, R5C2).",
                    highlightCells = listOf(1, 6, 37, 42),
                    candidateBadges = mapOf(1 to listOf(2), 6 to listOf(2), 37 to listOf(2), 42 to listOf(2), 43 to listOf(2, 9)),
                    arrows = listOf(HintArrow(1, 6), HintArrow(6, 42), HintArrow(37, 42))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Color Trap vs Color Wrap",
                    body = "If one color appears twice in the same house (Wrap), that color is FALSE everywhere. Otherwise, any cell seeing both colors (Trap) loses the digit!",
                    highlightCells = listOf(1, 6, 37, 42),
                    secondaryCells = listOf(43),
                    eliminatedCandidates = mapOf(43 to listOf(2))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Spring the trap",
                    body = "Tap R5C8, which sees both a Blue cell and a Gold cell in its house.",
                    highlightCells = listOf(43),
                    secondaryCells = listOf(37, 42),
                    candidateBadges = mapOf(43 to listOf(2, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Remember the two Simple Coloring rules.",
                    highlightCells = listOf(1, 6, 37, 42)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R5C8 to eliminate candidate 2.",
                targetCells = setOf(43),
                hintText = "Look right beside R5C7 on Row 5.",
                successText = "Nice — seeing both colors eliminates 2!"
            ),
            quiz = LessonQuizQuestion(
                prompt = "In Simple Coloring, what happens if TWO cells of the same color share a row, column, or box?",
                options = listOf(
                    "That color is FALSE everywhere — eliminate all cells of that color",
                    "Both cells are confirmed true",
                    "Switch to Killer mode"
                ),
                correctIndex = 0,
                explanation = "Two identical digits cannot coexist in one house, so the entire color class is contradicted."
            )
        ),

        // 21. W-Wing
        AcademyLesson(
            id = "w_wing",
            order = 21,
            section = AcademySection.PATTERNS,
            title = "W-Wing",
            subtitle = "Two matching pairs bridged by a strong link",
            techniqueTag = "Wing",
            rewardPoints = 140,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Twin bivalue endpoints",
                    body = "Spot two identical bivalue cells {3, 8} (R1C2 and R6C7) linked via a strong link on 8 in Column 2 and Column 7.",
                    highlightCells = listOf(1, 51, 28, 33),
                    candidateBadges = mapOf(1 to listOf(3, 8), 51 to listOf(3, 8), 28 to listOf(8), 33 to listOf(8), 46 to listOf(3, 9)),
                    arrows = listOf(HintArrow(1, 28), HintArrow(28, 33), HintArrow(33, 51))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "At least one wing must be 3",
                    body = "Because R4C2 and R4C7 can't both miss 8, at least one of the two {3, 8} wings must become 3 — eliminating 3 from R6C2.",
                    highlightCells = listOf(1, 51),
                    secondaryCells = listOf(46),
                    eliminatedCandidates = mapOf(46 to listOf(3))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Prune the shared peer",
                    body = "Tap R6C2, which sees both {3, 8} endpoints.",
                    highlightCells = listOf(46),
                    secondaryCells = listOf(1, 51),
                    candidateBadges = mapOf(46 to listOf(3, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Confirm how a W-Wing links its endpoints.",
                    highlightCells = listOf(1, 51)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R6C2 to eliminate candidate 3.",
                targetCells = setOf(46),
                hintText = "Find the intersection of Column 2 (below R1C2) and Row 6 (left of R6C7).",
                successText = "Exactly — R6C2 cannot hold 3!"
            ),
            quiz = LessonQuizQuestion(
                prompt = "What connects the two identical bivalue cells {a, b} in a W-Wing?",
                options = listOf(
                    "A strong link on one of those digits (a or b) in a house seeing both wings",
                    "A Killer cage sum",
                    "A third cell containing {a, b, c}"
                ),
                correctIndex = 0,
                explanation = "The strong link ensures both wings can't simultaneously take the linked digit, forcing at least one to take the other digit."
            )
        ),

        // 22. XY-Wing
        AcademyLesson(
            id = "xy_wing",
            order = 22,
            section = AcademySection.WINGS_RECTANGLES,
            title = "XY-Wing",
            subtitle = "Three-cell pivot & pincers",
            techniqueTag = "Wing",
            rewardPoints = 130,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Pivot sees both pincers",
                    body = "Pivot R2C2 holds {1, 2}. It sees wing R2C6 {1, 5} and wing R6C2 {2, 5}.",
                    highlightCells = listOf(10, 14, 46),
                    candidateBadges = mapOf(10 to listOf(1, 2), 14 to listOf(1, 5), 46 to listOf(2, 5), 50 to listOf(5, 9)),
                    arrows = listOf(HintArrow(10, 14), HintArrow(10, 46))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Both cases produce a 5",
                    body = "If R2C2 = 1 → R2C6 = 5. If R2C2 = 2 → R6C2 = 5. Either way, R6C6 (seeing both wings) loses 5!",
                    highlightCells = listOf(14, 46),
                    secondaryCells = listOf(50),
                    arrows = listOf(HintArrow(14, 50, isElimination = true), HintArrow(46, 50, isElimination = true)),
                    eliminatedCandidates = mapOf(50 to listOf(5))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Eliminate the shared wing digit",
                    body = "Tap R6C6 where 5 must be eliminated.",
                    highlightCells = listOf(50),
                    secondaryCells = listOf(14, 46),
                    candidateBadges = mapOf(50 to listOf(5, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Recall which digit an XY-Wing eliminates.",
                    highlightCells = listOf(10, 14, 46)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R6C6 to eliminate candidate 5.",
                targetCells = setOf(50),
                hintText = "Find the corner completing the rectangle with R2C2, R2C6, and R6C2.",
                successText = "Solved — removing 5 leaves 9 in R6C6!"
            ),
            quiz = LessonQuizQuestion(
                prompt = "With pivot {X,Y} and wings {X,Z} and {Y,Z}, which digit is eliminated?",
                options = listOf("Z, from cells seeing BOTH wings", "X, from the pivot", "Y, from every box"),
                correctIndex = 0,
                explanation = "No matter what X or Y the pivot picks, one of the two wings is forced to be Z."
            )
        ),

        // 23. XYZ-Wing
        AcademyLesson(
            id = "xyz_wing",
            order = 23,
            section = AcademySection.WINGS_RECTANGLES,
            title = "XYZ-Wing",
            subtitle = "Three-digit pivot hinge",
            techniqueTag = "Wing",
            rewardPoints = 140,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "The pivot also carries Z",
                    body = "Pivot R2C2 holds {1, 2, 5}. It sees wing R2C3 {1, 5} (same box & row) and wing R6C2 {2, 5}.",
                    highlightCells = listOf(10, 11, 46),
                    candidateBadges = mapOf(10 to listOf(1, 2, 5), 11 to listOf(1, 5), 46 to listOf(2, 5), 19 to listOf(5, 7)),
                    arrows = listOf(HintArrow(10, 11), HintArrow(10, 46))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Must see all THREE cells",
                    body = "Because 5 can sit in the pivot itself too, an elimination must see pivot AND both wings — here R3C2 loses 5!",
                    highlightCells = listOf(10, 11, 46),
                    secondaryCells = listOf(19),
                    eliminatedCandidates = mapOf(19 to listOf(5))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Pick the triple peer",
                    body = "Tap R3C2 — the cell that sees R2C2, R2C3, and R6C2 all at once.",
                    highlightCells = listOf(19),
                    secondaryCells = listOf(10, 11, 46),
                    candidateBadges = mapOf(19 to listOf(5, 7))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Contrast XY-Wing and XYZ-Wing peer rules.",
                    highlightCells = listOf(10, 11, 46)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R3C2 to eliminate candidate 5.",
                targetCells = setOf(19),
                hintText = "Look directly below the pivot inside Box 1.",
                successText = "Exact! R3C2 sees all three XYZ-Wing cells and sheds 5."
            ),
            quiz = LessonQuizQuestion(
                prompt = "How does an XYZ-Wing differ from an XY-Wing?",
                options = listOf(
                    "Eliminations must see the pivot AND both wings",
                    "Eliminations only see one wing",
                    "It works with 4 digits"
                ),
                correctIndex = 0,
                explanation = "Because Z is also inside the pivot, the target must cover all three possibilities."
            )
        ),

        // 24. WXYZ-Wing
        AcademyLesson(
            id = "wxyz_wing",
            order = 24,
            section = AcademySection.WINGS_RECTANGLES,
            title = "WXYZ-Wing",
            subtitle = "Four-cell, four-digit ALS wing",
            techniqueTag = "Wing",
            rewardPoints = 155,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Four cells, four digits",
                    body = "Four cells across two houses hold only digits {1, 2, 3, 4} total. Only digit 4 is 'non-restricted' (not all 4s see each other).",
                    highlightCells = listOf(0, 1, 10, 14),
                    candidateBadges = mapOf(0 to listOf(1, 2), 1 to listOf(2, 3, 4), 10 to listOf(1, 3), 14 to listOf(3, 4), 11 to listOf(4, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Clear peers of every Z cell",
                    body = "Because digits 1–3 are fully restricted, at least one 4 inside the wing must be true. Any cell seeing every 4 in the wing (R2C3) loses 4!",
                    highlightCells = listOf(1, 14),
                    secondaryCells = listOf(11),
                    eliminatedCandidates = mapOf(11 to listOf(4))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Cut the common Z",
                    body = "Tap R2C3 to remove candidate 4.",
                    highlightCells = listOf(11),
                    secondaryCells = listOf(1, 14),
                    candidateBadges = mapOf(11 to listOf(4, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Check what makes the elimination digit valid.",
                    highlightCells = listOf(0, 1, 10, 14)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R2C3 to remove 4.",
                targetCells = setOf(11),
                hintText = "R2C3 sees both R1C2 (by box) and R2C6 (by row).",
                successText = "Nice — R2C3 loses 4 and becomes 9."
            ),
            quiz = LessonQuizQuestion(
                prompt = "In a WXYZ-Wing, which digit can be eliminated from external peers?",
                options = listOf(
                    "The single non-restricted digit Z, from cells seeing ALL Z cells in the wing",
                    "Any digit that appears twice",
                    "Always digit 1"
                ),
                correctIndex = 0,
                explanation = "If the restricted digits stay within the wing, at least one Z cell must be true."
            )
        ),

        // 25. Unique Rectangle Type 1
        AcademyLesson(
            id = "ur_type_1",
            order = 25,
            section = AcademySection.WINGS_RECTANGLES,
            title = "Unique Rectangle Type 1",
            subtitle = "Avoid a deadly two-solution loop",
            techniqueTag = "UR-1",
            rewardPoints = 140,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Three twins, one guard",
                    body = "Valid Sudoku puzzles have ONE solution. If 4 corners across 2 boxes held only {2, 7}, you could swap them forever — impossible!",
                    highlightCells = listOf(0, 3, 27, 30),
                    candidateBadges = mapOf(0 to listOf(2, 7), 3 to listOf(2, 7), 27 to listOf(2, 7), 30 to listOf(2, 7, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Force the guard cell",
                    body = "R4C4 is the only cell with an extra candidate (9). To prevent a deadly swap, R4C4 cannot be 2 or 7 — it MUST be 9!",
                    highlightCells = listOf(30),
                    secondaryCells = listOf(0, 3, 27),
                    eliminatedCandidates = mapOf(30 to listOf(2, 7)),
                    placedDigits = mapOf(30 to 9)
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Break the deadlock",
                    body = "Tap the guard corner and remove {2, 7} by placing its safe digit.",
                    highlightCells = listOf(30),
                    secondaryCells = listOf(0, 3, 27),
                    candidateBadges = mapOf(30 to listOf(2, 7, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Remember why a deadly rectangle must span EXACTLY 2 boxes.",
                    highlightCells = listOf(0, 3, 27, 30)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R4C4 and place the digit that breaks the deadly pattern.",
                targetCells = setOf(30),
                targetDigit = 9,
                candidateChoices = listOf(2, 7, 9),
                hintText = "Choose the only extra candidate outside {2, 7}.",
                successText = "Saved! Placing 9 guarantees uniqueness."
            ),
            quiz = LessonQuizQuestion(
                prompt = "A valid Unique Rectangle must occupy how many 3×3 boxes?",
                options = listOf("Exactly 2 boxes", "4 separate boxes", "Just 1 box"),
                correctIndex = 0,
                explanation = "Only across 2 boxes does swapping the two digits leave every row, column, and box valid."
            )
        ),

        // 26. Unique Rectangle Type 2
        AcademyLesson(
            id = "ur_type_2",
            order = 26,
            section = AcademySection.WINGS_RECTANGLES,
            title = "Unique Rectangle Type 2",
            subtitle = "Twin floor with matching extra digit",
            techniqueTag = "UR-2",
            rewardPoints = 145,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Same extra digit X on one side",
                    body = "Two roof corners (R4C1, R4C4) both hold {2, 7, 5} while floor corners hold {2, 7}. At least one roof MUST be 5!",
                    highlightCells = listOf(0, 3, 27, 30),
                    candidateBadges = mapOf(0 to listOf(2, 7), 3 to listOf(2, 7), 27 to listOf(2, 7, 5), 30 to listOf(2, 7, 5), 33 to listOf(5, 8))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Eliminate X from shared peers",
                    body = "Since R4C1 or R4C4 must be 5, eliminate 5 from every cell seeing both (like R4C7).",
                    highlightCells = listOf(27, 30),
                    secondaryCells = listOf(33),
                    eliminatedCandidates = mapOf(33 to listOf(5))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Remove the extra digit",
                    body = "Tap R4C7 to clear candidate 5.",
                    highlightCells = listOf(33),
                    secondaryCells = listOf(27, 30),
                    candidateBadges = mapOf(33 to listOf(5, 8))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Confirm what Type 2 removes.",
                    highlightCells = listOf(27, 30)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R4C7 to remove candidate 5.",
                targetCells = setOf(33),
                hintText = "Look along Row 4 outside the rectangle.",
                successText = "Yes! At least one roof corner must hold 5."
            ),
            quiz = LessonQuizQuestion(
                prompt = "In UR Type 2, which candidate is eliminated outside the rectangle?",
                options = listOf(
                    "The single shared extra digit X, from cells seeing both roof corners",
                    "Both base digits A and B from the floor",
                    "Any digit in the column"
                ),
                correctIndex = 0,
                explanation = "Avoiding the deadly {A,B} swap forces at least one X to be true."
            )
        ),

        // 27. Unique Rectangle Type 3
        AcademyLesson(
            id = "ur_type_3",
            order = 27,
            section = AcademySection.WINGS_RECTANGLES,
            title = "Unique Rectangle Type 3",
            subtitle = "Roof acts like a virtual Naked Pair",
            techniqueTag = "UR-3",
            rewardPoints = 150,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Extra digits team up",
                    body = "Two roof cells hold {2, 7, 4} and {2, 7, 6}. At least one MUST be 4 or 6, so together they act as a single virtual {4, 6} cell!",
                    highlightCells = listOf(0, 3, 27, 30),
                    candidateBadges = mapOf(0 to listOf(2, 7), 3 to listOf(2, 7), 27 to listOf(2, 7, 4), 30 to listOf(2, 7, 6), 31 to listOf(4, 6), 33 to listOf(4, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Pair with R4C5 {4, 6}",
                    body = "The virtual {4, 6} roof + R4C5 {4, 6} create a Naked Pair in Row 4 — clearing 4 from R4C7!",
                    highlightCells = listOf(27, 30, 31),
                    secondaryCells = listOf(33),
                    eliminatedCandidates = mapOf(33 to listOf(4))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Clear Row 4",
                    body = "Tap R4C7 to eliminate 4.",
                    highlightCells = listOf(33),
                    secondaryCells = listOf(31),
                    candidateBadges = mapOf(33 to listOf(4, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Keep Type 3's 'virtual cell' insight handy.",
                    highlightCells = listOf(27, 30, 31)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R4C7 to eliminate candidate 4.",
                targetCells = setOf(33),
                hintText = "Follow Row 4 past R4C5.",
                successText = "Clean! Virtual cell + R4C5 form a Naked Pair {4, 6}."
            ),
            quiz = LessonQuizQuestion(
                prompt = "How do the two roof corners behave in Unique Rectangle Type 3?",
                options = listOf(
                    "As a single 'virtual cell' holding their combined extra digits",
                    "As a Swordfish",
                    "As two guaranteed singles"
                ),
                correctIndex = 0,
                explanation = "You can pair those combined extra digits with other cells in the same house to form Naked subsets."
            )
        ),

        // 28. Unique Rectangle Type 4
        AcademyLesson(
            id = "ur_type_4",
            order = 28,
            section = AcademySection.WINGS_RECTANGLES,
            title = "Unique Rectangle Type 4",
            subtitle = "Conjugate pair locks the base digit",
            techniqueTag = "UR-4",
            rewardPoints = 150,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "One base digit is locked to the roof",
                    body = "Floor corners hold {2, 7}. Roof corners (R4C1, R4C4) have extra notes — AND digit 2 appears nowhere else in Row 4!",
                    highlightCells = listOf(0, 3, 27, 30),
                    candidateBadges = mapOf(0 to listOf(2, 7), 3 to listOf(2, 7), 27 to listOf(2, 7, 4), 30 to listOf(2, 7, 8))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Remove the OTHER base digit",
                    body = "If either roof became 7, the locked 2 forces the deadly swap! So BOTH roof corners lose candidate 7.",
                    highlightCells = listOf(27, 30),
                    secondaryCells = listOf(0, 3),
                    eliminatedCandidates = mapOf(27 to listOf(7), 30 to listOf(7))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Prune the roof",
                    body = "Tap either roof corner (R4C1 or R4C4) to drop candidate 7.",
                    highlightCells = listOf(27, 30),
                    secondaryCells = listOf(0, 3),
                    candidateBadges = mapOf(27 to listOf(2, 7, 4), 30 to listOf(2, 7, 8))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Keep Type 2 and Type 4 straight.",
                    highlightCells = listOf(27, 30)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R4C1 or R4C4 to eliminate candidate 7.",
                targetCells = setOf(27, 30),
                hintText = "Click either roof corner in Row 4.",
                successText = "Spot on — dropping 7 prevents the forced swap!"
            ),
            quiz = LessonQuizQuestion(
                prompt = "In UR Type 4, if base digit A is strongly linked between the roof cells, what is eliminated from them?",
                options = listOf("Base digit B from both roof cells", "Digit A from the floor cells", "All extra digits"),
                correctIndex = 0,
                explanation = "Putting B in either roof would leave the other roof holding A and create the deadly {A,B} swap."
            )
        ),

        // 29. BUG+1
        AcademyLesson(
            id = "bug_plus_1",
            order = 29,
            section = AcademySection.WINGS_RECTANGLES,
            title = "BUG+1 (Bivalue Universal Grave)",
            subtitle = "Binary Universal Grave breaker",
            techniqueTag = "BUG+1",
            rewardPoints = 155,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Every cell bivalue, except one",
                    body = "If every empty cell in a puzzle has exactly 2 candidates, the puzzle has 2 solutions (deadly!). When just ONE cell has 3 candidates, it breaks the tie.",
                    highlightCells = listOf(40),
                    secondaryCells = listOf(38, 39, 41, 42),
                    candidateBadges = mapOf(38 to listOf(1, 5), 39 to listOf(1, 4), 40 to listOf(4, 5, 8), 41 to listOf(4, 8), 42 to listOf(5, 8))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Pick the triple-count digit",
                    body = "Count candidates in R5's row/col/box: the digit appearing 3 times in that cell's houses (here 5) must be placed in R5C5!",
                    highlightCells = listOf(40),
                    placedDigits = mapOf(40 to 5)
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Resolve the BUG+1",
                    body = "Tap R5C5 and place 5 (the odd-count digit) to unlock the board.",
                    highlightCells = listOf(40),
                    candidateBadges = mapOf(40 to listOf(4, 5, 8))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Verify which candidate wins in a BUG+1 cell.",
                    highlightCells = listOf(40)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R5C5 and place digit 5.",
                targetCells = setOf(40),
                targetDigit = 5,
                candidateChoices = listOf(4, 5, 8),
                hintText = "Digit 5 appears an odd number of times (3) along the affected houses.",
                successText = "Boom! Placing 5 breaks the BUG instantly."
            ),
            quiz = LessonQuizQuestion(
                prompt = "In the single 3-candidate cell of a BUG+1, which digit must be placed?",
                options = listOf(
                    "The candidate that appears 3 times (odd count) in its row, column, and box",
                    "The smallest digit",
                    "The largest digit"
                ),
                correctIndex = 0,
                explanation = "Only placing the triple-occurrence digit restores every house to valid even balance."
            )
        )
    )
}
