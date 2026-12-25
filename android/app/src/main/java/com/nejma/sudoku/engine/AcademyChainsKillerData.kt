package com.nejma.sudoku.engine

/**
 * Section 5 of the main winding route (Chains: 6 lessons)
 * plus the separate Killer Track (4 lessons).
 */
internal object AcademyChainsKillerData {

    val LESSONS: List<AcademyLesson> = listOf(
        // 30. X-Chain
        AcademyLesson(
            id = "x_chain",
            order = 30,
            section = AcademySection.CHAINS,
            title = "X-Chain",
            subtitle = "Single-digit alternating chain",
            techniqueTag = "Chain",
            rewardPoints = 150,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Strong-weak-strong on one digit",
                    body = "Start and end on strong links for digit 6: R1C2 =6= R1C7 -6- R5C7 =6= R5C3. Either R1C2 or R5C3 MUST be 6.",
                    highlightCells = listOf(1, 6, 42, 38),
                    candidateBadges = mapOf(1 to listOf(6), 6 to listOf(6), 42 to listOf(6), 38 to listOf(6), 37 to listOf(6, 4)),
                    arrows = listOf(HintArrow(1, 6), HintArrow(6, 42), HintArrow(42, 38))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Cut the common peer",
                    body = "R5C2 sees both endpoints (R1C2 by column, R5C3 by row) — so candidate 6 is eliminated from R5C2!",
                    highlightCells = listOf(1, 38),
                    secondaryCells = listOf(37),
                    arrows = listOf(HintArrow(1, 37, isElimination = true), HintArrow(38, 37, isElimination = true)),
                    eliminatedCandidates = mapOf(37 to listOf(6))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Find the endpoint intersection",
                    body = "Tap the cell seeing both ends of the X-Chain.",
                    highlightCells = listOf(37),
                    secondaryCells = listOf(1, 38),
                    candidateBadges = mapOf(37 to listOf(4, 6))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Confirm how an X-Chain begins and ends.",
                    highlightCells = listOf(1, 6, 42, 38)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R5C2 to eliminate candidate 6.",
                targetCells = setOf(37),
                hintText = "Look directly under R1C2 in Row 5.",
                successText = "Clean chain deduction — R5C2 resolves to 4."
            ),
            quiz = LessonQuizQuestion(
                prompt = "An X-Chain alternates between strong and weak links on ONE digit. How must it start and end?",
                options = listOf("Both start and end on a STRONG link", "Both start and end on a weak link", "Randomly"),
                correctIndex = 0,
                explanation = "Starting and ending strong guarantees at least one endpoint is true."
            )
        ),

        // 31. XY-Chain
        AcademyLesson(
            id = "xy_chain",
            order = 31,
            section = AcademySection.CHAINS,
            title = "XY-Chain",
            subtitle = "Chain of bivalue cells",
            techniqueTag = "Chain",
            rewardPoints = 155,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Link bivalue dominoes",
                    body = "Trace {5,2} → {2,7} → {7,5}. Every link flips between digits inside bivalue cells so both ends agree on 5.",
                    highlightCells = listOf(0, 4, 40),
                    candidateBadges = mapOf(0 to listOf(5, 2), 4 to listOf(2, 7), 40 to listOf(7, 5), 36 to listOf(5, 9)),
                    arrows = listOf(HintArrow(0, 4), HintArrow(4, 40))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Either end forces a 5",
                    body = "If R1C1 isn't 5 → it's 2 → R1C5 is 7 → R5C5 MUST be 5! Therefore R5C1 (seeing both ends) cannot be 5.",
                    highlightCells = listOf(0, 40),
                    secondaryCells = listOf(36),
                    eliminatedCandidates = mapOf(36 to listOf(5))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Drop candidate 5",
                    body = "Tap R5C1 to eliminate 5.",
                    highlightCells = listOf(36),
                    secondaryCells = listOf(0, 40),
                    candidateBadges = mapOf(36 to listOf(5, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Remember what each cell in an XY-Chain contains.",
                    highlightCells = listOf(0, 4, 40)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R5C1 to eliminate candidate 5.",
                targetCells = setOf(36),
                hintText = "Look directly under R1C1 on Row 5.",
                successText = "Done! R5C1 sheds 5 and unlocks 9."
            ),
            quiz = LessonQuizQuestion(
                prompt = "How many candidates does EVERY cell inside an XY-Chain hold?",
                options = listOf("Exactly 2 (bivalue cells)", "3 or 4 candidates", "Any number"),
                correctIndex = 0,
                explanation = "Bivalue cells naturally provide strong links between their two digits."
            )
        ),

        // 32. Alternating Inference Chain (AIC)
        AcademyLesson(
            id = "aic",
            order = 32,
            section = AcademySection.CHAINS,
            title = "Alternating Inference Chain",
            subtitle = "General strong/weak logic web",
            techniqueTag = "AIC",
            rewardPoints = 165,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "The master framework",
                    body = "An AIC unifies X-Chains, XY-Chains, Skyscrapers, and Wings: alternate strong and weak links across any digits and houses.",
                    highlightCells = listOf(1, 5, 41, 43),
                    candidateBadges = mapOf(1 to listOf(3, 8), 5 to listOf(8), 41 to listOf(8, 3), 43 to listOf(3, 7)),
                    arrows = listOf(HintArrow(1, 5), HintArrow(5, 41), HintArrow(41, 43))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Continuous vs discontinuous loops",
                    body = "A discontinuous AIC proves at least one endpoint is true — clearing common peers. Here R1C8 loses 3 because both ends feed it!",
                    highlightCells = listOf(1, 43),
                    secondaryCells = listOf(7),
                    eliminatedCandidates = mapOf(7 to listOf(3))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Execute the AIC cut",
                    body = "Tap R1C8 to remove candidate 3.",
                    highlightCells = listOf(7),
                    secondaryCells = listOf(1, 43),
                    candidateBadges = mapOf(7 to listOf(3, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Spot the defining property of every valid AIC.",
                    highlightCells = listOf(1, 5, 41, 43)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R1C8 to eliminate candidate 3.",
                targetCells = setOf(7),
                hintText = "Follow Row 1 directly above R5C8.",
                successText = "Masterful! R1C8 drops 3."
            ),
            quiz = LessonQuizQuestion(
                prompt = "Which earlier techniques are actually special cases of an AIC?",
                options = listOf("Skyscrapers, X-Chains, XY-Chains & W-Wings", "Only Full House", "Killer 45 sums"),
                correctIndex = 0,
                explanation = "Almost every alternating strong-weak deduction is expressible as an AIC."
            )
        ),

        // 33. Sue de Coq
        AcademyLesson(
            id = "sue_de_coq",
            order = 33,
            section = AcademySection.CHAINS,
            title = "Sue de Coq",
            subtitle = "Box-line intersection split",
            techniqueTag = "SdC",
            rewardPoints = 170,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Overloaded intersection",
                    body = "Two cells in Box 1 ∩ Row 1 hold 4 candidates {1, 2, 3, 4}. Split them with {1, 2} in Row 1 (R1C5) and {3, 4} in Box 1 (R2C2).",
                    highlightCells = listOf(0, 1, 4, 10),
                    candidateBadges = mapOf(0 to listOf(1, 2, 3), 1 to listOf(2, 3, 4), 4 to listOf(1, 2), 10 to listOf(3, 4), 7 to listOf(1, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Double elimination wave",
                    body = "All 4 digits are locked! Remove {1, 2} from the rest of Row 1 (R1C8) and {3, 4} from the rest of Box 1.",
                    highlightCells = listOf(0, 1, 4, 10),
                    secondaryCells = listOf(7),
                    eliminatedCandidates = mapOf(7 to listOf(1))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Prune Row 1",
                    body = "Tap R1C8 to remove 1 locked by the Sue de Coq.",
                    highlightCells = listOf(7),
                    secondaryCells = listOf(4),
                    candidateBadges = mapOf(7 to listOf(1, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Remember the counting rule for Sue de Coq.",
                    highlightCells = listOf(0, 1, 4, 10)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R1C8 to remove candidate 1.",
                targetCells = setOf(7),
                hintText = "Look along Row 1 in Column 8.",
                successText = "Exact! Both houses are simultaneously locked."
            ),
            quiz = LessonQuizQuestion(
                prompt = "How many extra digits beyond the intersection cell count trigger a basic 2-cell Sue de Coq?",
                options = listOf("2 extra digits (4 total in 2 cells, paired with two bivalue cells)", "Zero extra digits", "6 extra digits"),
                correctIndex = 0,
                explanation = "Four digits in 2 intersection cells split cleanly into a row subset and a box subset."
            )
        ),

        // 34. ALS-XZ
        AcademyLesson(
            id = "als_xz",
            order = 34,
            section = AcademySection.CHAINS,
            title = "ALS-XZ",
            subtitle = "Two Almost Locked Sets joined by X",
            techniqueTag = "ALS",
            rewardPoints = 175,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "N cells with N+1 digits",
                    body = "An Almost Locked Set (ALS) holds one extra digit. Link ALS A {1,2,3} (2 cells) and ALS B {2,3,4} (2 cells) through restricted common digit X = 2.",
                    highlightCells = listOf(0, 1, 18, 19),
                    candidateBadges = mapOf(0 to listOf(1, 2), 1 to listOf(1, 3), 18 to listOf(2, 4), 19 to listOf(3, 4), 9 to listOf(3, 8))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Z clears every common peer",
                    body = "Because all 2s in A and B see each other, at least one ALS keeps Z = 3 — removing 3 from R2C1!",
                    highlightCells = listOf(1, 19),
                    secondaryCells = listOf(9),
                    eliminatedCandidates = mapOf(9 to listOf(3))
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Strike Z",
                    body = "Tap R2C1 to eliminate candidate 3.",
                    highlightCells = listOf(9),
                    secondaryCells = listOf(1, 19),
                    candidateBadges = mapOf(9 to listOf(3, 8))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Check what defines an ALS.",
                    highlightCells = listOf(0, 1, 18, 19)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R2C1 to remove candidate 3.",
                targetCells = setOf(9),
                hintText = "Look directly between Row 1 and Row 3 in Column 1.",
                successText = "Precision! ALS-XZ clears 3 from R2C1."
            ),
            quiz = LessonQuizQuestion(
                prompt = "What defines an Almost Locked Set (ALS)?",
                options = listOf("N empty cells in a house containing N+1 candidates total", "N cells with N candidates", "A row missing 1 digit"),
                correctIndex = 0,
                explanation = "Every XY-Wing is actually a tiny ALS-XZ where both sets have size 1!"
            )
        ),

        // 35. Forcing Chain
        AcademyLesson(
            id = "forcing_chain",
            order = 35,
            section = AcademySection.CHAINS,
            title = "Forcing Chain",
            subtitle = "Test both branches to one truth",
            techniqueTag = "Force",
            rewardPoints = 180,
            steps = listOf(
                LessonStep(
                    kind = LessonStepKind.EXPLAIN,
                    title = "Every road leads to Rome",
                    body = "Start from a bivalue cell (R1C1 {1, 2}). If 1 forces R5C5 = 9 AND 2 ALSO forces R5C5 = 9, then R5C5 MUST be 9!",
                    highlightCells = listOf(0, 40),
                    secondaryCells = listOf(4, 36),
                    candidateBadges = mapOf(0 to listOf(1, 2), 40 to listOf(4, 9)),
                    arrows = listOf(HintArrow(0, 4), HintArrow(4, 40), HintArrow(0, 36), HintArrow(36, 40))
                ),
                LessonStep(
                    kind = LessonStepKind.WATCH,
                    title = "Converging deductions",
                    body = "No guessing needed: both branches prove R5C5 = 9 mathematically, finishing the stubborn puzzle.",
                    highlightCells = listOf(40),
                    placedDigits = mapOf(40 to 9)
                ),
                LessonStep(
                    kind = LessonStepKind.TRY,
                    title = "Lock the common outcome",
                    body = "Tap R5C5 and place 9 — the digit forced by both branches.",
                    highlightCells = listOf(40),
                    candidateBadges = mapOf(40 to listOf(4, 9))
                ),
                LessonStep(
                    kind = LessonStepKind.QUIZ,
                    title = "Quick check",
                    body = "Ensure your forcing chain never relies on guessing.",
                    highlightCells = listOf(0, 40)
                )
            ),
            tryTask = LessonTryTask(
                prompt = "Tap R5C5 and place the forced digit 9.",
                targetCells = setOf(40),
                targetDigit = 9,
                candidateChoices = listOf(1, 2, 4, 9),
                hintText = "Both branches agree on 9 in R5C5.",
                successText = "Confirmed! Both possibilities agree on 9."
            ),
            quiz = LessonQuizQuestion(
                prompt = "When does a Forcing Chain justify placing a digit D in cell X?",
                options = listOf(
                    "When EVERY candidate in the starting cell (or house) independently forces X = D",
                    "When one branch looks lucky",
                    "Whenever a row has 5 blanks"
                ),
                correctIndex = 0,
                explanation = "Exhausting all branches with the same consequence is a pure logical proof."
            )
        )
    )
}
