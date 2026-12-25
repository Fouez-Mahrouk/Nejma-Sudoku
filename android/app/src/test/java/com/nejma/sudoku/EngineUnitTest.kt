package com.nejma.sudoku

import com.nejma.sudoku.engine.Difficulty
import com.nejma.sudoku.engine.GameMode
import com.nejma.sudoku.engine.ImportValidationResult
import com.nejma.sudoku.engine.KillerEngine
import com.nejma.sudoku.engine.PuzzleCodec
import com.nejma.sudoku.engine.PuzzleGenerator
import com.nejma.sudoku.engine.SudokuSolver
import com.nejma.sudoku.engine.TechniqueDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineUnitTest {

    @Test
    fun regularGenerator_producesUniqueSolvablePuzzle() {
        val puzzle = PuzzleGenerator.generateRegular(seed = 42L, targetDifficulty = Difficulty.EASY)
        assertEquals(GameMode.REGULAR, puzzle.mode)
        assertTrue(SudokuSolver.hasUniqueSolution(puzzle.givens))
        val solved = SudokuSolver.solveOne(puzzle.givens)
        assertNotNull(solved)
        assertTrue(SudokuSolver.isSolved(solved!!))
    }

    @Test
    fun killerGenerator_producesUniqueValidCages() {
        val puzzle = PuzzleGenerator.generateKiller(seed = 1234L, targetDifficulty = Difficulty.MEDIUM)
        assertEquals(GameMode.KILLER, puzzle.mode)
        assertTrue(puzzle.cages.isNotEmpty())
        assertTrue(SudokuSolver.isSolved(puzzle.solution, puzzle.cages))
        assertTrue(KillerEngine.hasUniqueKillerSolution(puzzle.givens, puzzle.cages))
    }

    @Test
    fun killerCombos_exactMath() {
        val combos17of2 = KillerEngine.getCombos(targetSum = 17, size = 2)
        assertEquals(listOf(listOf(8, 9)), combos17of2)
        val combos4of2 = KillerEngine.getCombos(targetSum = 4, size = 2)
        assertEquals(listOf(listOf(1, 3)), combos4of2)
    }

    @Test
    fun dailyPuzzle_isDeterministicByDate() {
        val a = PuzzleGenerator.generateDaily(2026, 12, 19)
        val b = PuzzleGenerator.generateDaily(2026, 12, 19)
        assertEquals(a.id, b.id)
        assertTrue(a.givens.contentEquals(b.givens))
    }

    @Test
    fun dailyPuzzle_regularOnlyWithWeekdayLevels() {
        // 2026-12-07 is Monday through 2026-12-13 Sunday
        val expected = listOf(
            7 to Difficulty.EASY,       // Monday: Gentle
            8 to Difficulty.MEDIUM,     // Tuesday: Crafted
            9 to Difficulty.HARD,       // Wednesday: Intricate
            10 to Difficulty.EXPERT,    // Thursday: Masterful
            11 to Difficulty.LEGENDARY, // Friday: Legendary
            12 to Difficulty.EXPERT,    // Saturday: Masterful
            13 to Difficulty.HARD       // Sunday: Intricate
        )
        for ((day, diff) in expected) {
            val pair = PuzzleGenerator.dailyPairForDate(2026, 12, day)
            assertEquals("Expected Regular for 2026-12-$day", GameMode.REGULAR, pair.first)
            assertEquals("Wrong difficulty for 2026-12-$day", diff, pair.second)
        }

        // Dec 1, 2026 is Tuesday -> Crafted
        assertEquals(GameMode.REGULAR to Difficulty.MEDIUM, PuzzleGenerator.dailyPairForDate(2026, 12, 1))
        // Dec 24, 2026 is Thursday -> Masterful
        assertEquals(GameMode.REGULAR to Difficulty.EXPERT, PuzzleGenerator.dailyPairForDate(2026, 12, 24))

        val sample = PuzzleGenerator.generateDaily(2026, 12, 20)
        assertEquals(GameMode.REGULAR, sample.mode)
        assertEquals(Difficulty.HARD, sample.difficulty) // Sunday: Intricate
    }

    @Test
    fun codec_roundTripsRegularAndRejectsInvalid() {
        val puzzle = PuzzleGenerator.generateRegular(seed = 99L, targetDifficulty = Difficulty.EASY)
        val exported = PuzzleCodec.exportRegular(puzzle.givens)
        assertEquals(81, exported.length)
        val imported = PuzzleCodec.importText(exported)
        assertTrue(imported is ImportValidationResult.Valid)
        val bad = PuzzleCodec.importText("12345")
        assertTrue(bad is ImportValidationResult.Invalid)
        val duplicate = "11" + ".".repeat(79)
        assertTrue(PuzzleCodec.importText(duplicate) is ImportValidationResult.Invalid)
    }

    @Test
    fun codec_roundTripsKiller() {
        val puzzle = PuzzleGenerator.generateKiller(seed = 777L, targetDifficulty = Difficulty.EASY)
        val exported = PuzzleCodec.exportKiller(puzzle)
        val res = PuzzleCodec.importText(exported)
        assertTrue(res is ImportValidationResult.Valid)
        assertEquals(GameMode.KILLER, (res as ImportValidationResult.Valid).puzzles.first().mode)
    }

    @Test
    fun techniqueDetector_findsHintOnFreshPuzzle() {
        val puzzle = PuzzleGenerator.generateRegular(seed = 55L, targetDifficulty = Difficulty.EASY)
        val hint = TechniqueDetector.findNextHint(puzzle.givens)
        assertNotNull(hint)
        assertFalse(hint!!.level1Nudge.isBlank())
        assertFalse(hint.level2Guidance.isBlank())
        assertFalse(hint.level3Explanation.isBlank())
    }

    @Test
    fun progressionConstants_wallPointsRanksAndAchievements() {
        val c = com.nejma.sudoku.data.NejmaProgressionConstants
        assertEquals(100, c.WILAYA_NAMES.size)
        assertEquals(100, com.nejma.sudoku.ui.components.ALGERIAN_WALL_PLACES.size)
        assertEquals("Icosium", c.WILAYA_NAMES.first())
        assertEquals("Taghit", c.WILAYA_NAMES.last())
        assertEquals(200, c.wallTileCost(1))
        assertEquals(340, c.wallTileCost(8))
        assertEquals(360, c.wallTileCost(9))
        assertEquals(1_180, c.wallTileCost(50))
        assertEquals(2_180, c.wallTileCost(100))
        assertEquals(200, c.cumulativePointsForTiles(1))
        assertEquals(2_160, c.cumulativePointsForTiles(8))
        assertEquals(2_520, c.cumulativePointsForTiles(9))
        assertEquals(119_000, c.WALL_TOTAL_POINTS)
        assertEquals(0, c.unlockedWallTileCount(199))
        assertEquals(1, c.unlockedWallTileCount(200))
        assertEquals(100, c.unlockedWallTileCount(119_000))
        // Old formula helper initializes grandfathered counts accurately
        assertEquals(10, c.oldUnlockedWallTileCount(1_450))
        assertEquals(100, c.oldUnlockedWallTileCount(59_500))
        val grandfathered = c.wallNextTileProgress(lifetimePoints = 1_450, storedUnlockedCount = 10)
        assertEquals(10, grandfathered.unlockedCount)
        assertEquals(1_850, grandfathered.pointsNeeded)
        assertEquals(0f, grandfathered.fraction, 0.0001f)

        // Points math
        assertEquals(110, c.calculateSolvePoints(Difficulty.EASY, 0, 0, false, false, com.nejma.sudoku.data.GameOutcome.SOLVED))
        assertEquals(80, c.calculateSolvePoints(Difficulty.EASY, 1, 1, false, false, com.nejma.sudoku.data.GameOutcome.SOLVED))
        assertEquals(40, c.calculateSolvePoints(Difficulty.EASY, 5, 1, false, false, com.nejma.sudoku.data.GameOutcome.SOLVED))
        assertEquals(165, c.calculateSolvePoints(Difficulty.EASY, 0, 0, true, false, com.nejma.sudoku.data.GameOutcome.SOLVED))
        assertEquals(55, c.calculateSolvePoints(Difficulty.EASY, 0, 0, true, true, com.nejma.sudoku.data.GameOutcome.SOLVED))
        assertEquals(0, c.calculateSolvePoints(Difficulty.LEGENDARY, 0, 0, true, false, com.nejma.sudoku.data.GameOutcome.REVEALED))

        // Ranks
        assertEquals("Apprentice", c.rankForLifetimePoints(0).title)
        assertEquals("Craftsman", c.rankForLifetimePoints(3_000).title)
        assertEquals("Master", c.rankForLifetimePoints(15_000).title)
        assertEquals("Architect", c.rankForLifetimePoints(50_000).title)
        assertEquals("Grand Architect", c.rankForLifetimePoints(90_000).title)

        // Achievements: 7 tracks x 4 tiers + 10 hidden = 38
        assertEquals(28, com.nejma.sudoku.data.NejmaAchievements.ALL.count { it.tier != null })
        assertEquals(10, com.nejma.sudoku.data.NejmaAchievements.ALL.count { it.hidden })
    }

    @Test
    fun academyLessons_structureSectionsAndFourStepsAreValid() {
        val all = com.nejma.sudoku.engine.AcademyLessons.ALL
        assertEquals(42, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(5, com.nejma.sudoku.engine.AcademyLessons.MAIN_SECTIONS.size)
        assertEquals(7, com.nejma.sudoku.engine.AcademyLessons.KILLER_TRACK.size)

        val expectedKinds = listOf(
            com.nejma.sudoku.engine.LessonStepKind.EXPLAIN,
            com.nejma.sudoku.engine.LessonStepKind.WATCH,
            com.nejma.sudoku.engine.LessonStepKind.TRY,
            com.nejma.sudoku.engine.LessonStepKind.QUIZ
        )
        all.forEachIndexed { idx, lesson ->
            assertEquals("Lesson ${lesson.id} order mismatch", idx + 1, lesson.order)
            assertEquals("Lesson ${lesson.id} step kinds", expectedKinds, lesson.steps.map { it.kind })
            assertTrue("Lesson ${lesson.id} must have target try cells", lesson.tryTask.targetCells.isNotEmpty())
            assertTrue(
                "Lesson ${lesson.id} try targetCells must be 0..80",
                lesson.tryTask.targetCells.all { it in 0..80 }
            )
            assertTrue(
                "Lesson ${lesson.id} quiz index valid",
                lesson.quiz.correctIndex in lesson.quiz.options.indices
            )
        }
    }

    @Test
    fun digitStyles_allFourSetsDistinctAndValid() {
        val styles = com.nejma.sudoku.data.DigitStyle.entries
        assertEquals(4, styles.size)
        styles.forEach { ds ->
            assertEquals("Style ${ds.name} must have 9 glyphs", 9, ds.glyphs.size)
            assertEquals("Style ${ds.name} glyphs must be unique", 9, ds.glyphs.toSet().size)
        }
        val fa = com.nejma.sudoku.data.DigitStyle.PERSIAN
        assertEquals("۴", fa.formatDigit(4))
        assertEquals("۵", fa.formatDigit(5))
        assertEquals("۶", fa.formatDigit(6))
        assertEquals("A", com.nejma.sudoku.data.DigitStyle.LETTERS.formatDigit(1))
        assertEquals("I", com.nejma.sudoku.data.DigitStyle.LETTERS.formatDigit(9))
    }

    @Test
    fun hintFlow_usesPlayerNotesRejectsAppliedAndTracksEffects() {
        // 1. Naked Pair in Row 1 using player notes: R1C1={1,2}, R1C2={1,2}, R1C3={1,2,3}
        val grid = IntArray(81)
        val notes = Array(81) { 0 }
        val bit1 = SudokuSolver.digitBit(1)
        val bit2 = SudokuSolver.digitBit(2)
        val bit3 = SudokuSolver.digitBit(3)
        notes[0] = bit1 or bit2
        notes[1] = bit1 or bit2
        notes[2] = bit1 or bit2 or bit3

        val hint = TechniqueDetector.findNextHintForPlayer(grid, notes)
        assertNotNull(hint)
        assertEquals(com.nejma.sudoku.engine.Technique.NAKED_PAIR, hint!!.technique)
        assertEquals("Naked Pair", hint.techniqueName)
        assertFalse(hint.usesEngineCandidates)
        assertTrue(hint.cellsInvolved.containsAll(listOf(0, 1, 2)))
        assertTrue(hint.placements.isEmpty())
        assertEquals(listOf(1, 2), hint.eliminations[2])
        assertTrue(hint.hasEffect(grid, IntArray(81) { notes[it] }))

        // Apply eliminations to player notes; same step now has no effect and is not offered again
        hint.eliminations.forEach { (cell, digits) ->
            digits.forEach { d ->
                notes[cell] = notes[cell] and SudokuSolver.digitBit(d).inv()
            }
        }
        assertFalse(hint.hasEffect(grid, IntArray(81) { notes[it] }))
        val next = TechniqueDetector.findNextHintForPlayer(grid, notes)
        assertTrue(next == null || next.stepKey != hint.stepKey)

        // 2. No player notes -> engine candidates flag is set
        val puzzle = PuzzleGenerator.generateRegular(seed = 55L, targetDifficulty = Difficulty.EASY)
        val engineHint = TechniqueDetector.findNextHintForPlayer(puzzle.givens, Array(81) { 0 })
        assertNotNull(engineHint)
        assertTrue(engineHint!!.usesEngineCandidates)
        assertTrue(engineHint.placements.isNotEmpty() || engineHint.eliminations.isNotEmpty())
        val resolved = TechniqueDetector.resolveCandidates(puzzle.givens, Array(81) { 0 }).first
        assertTrue(engineHint.hasEffect(puzzle.givens, resolved))

        // Already-placed step must report hasEffect == false
        val afterPlace = puzzle.givens.clone()
        engineHint.placements.forEach { (cell, digit) -> afterPlace[cell] = digit }
        if (engineHint.eliminations.isEmpty()) {
            assertFalse(engineHint.hasEffect(afterPlace, resolved))
        }

        // 3. Partial notes with a single cell noted must not fabricate a Hidden Single in Row 1
        val partialGrid = IntArray(81)
        val partialNotes = Array(81) { 0 }
        partialNotes[0] = bit1 or bit2
        val partialHint = TechniqueDetector.findNextHintForPlayer(partialGrid, partialNotes)
        assertTrue(partialHint == null || partialHint.technique != com.nejma.sudoku.engine.Technique.HIDDEN_SINGLE)
    }

    @Test
    fun regularGenerator_fivePuzzlesPerLevelCumulativeGrading() {
        for (diff in Difficulty.entries) {
            for (i in 1..5) {
                val seed = 10_000L + diff.ordinal * 1_000L + i * 73L
                val startNs = System.nanoTime()
                val puzzle = PuzzleGenerator.generateRegularOrNull(
                    seed = seed,
                    targetDifficulty = diff,
                    maxAttempts = 2000
                )
                val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                assertNotNull("Expected Regular ${diff.displayName} #$i", puzzle)
                val p = puzzle!!
                assertEquals(GameMode.REGULAR, p.mode)
                assertTrue("Unique check failed for ${diff.displayName} #$i", SudokuSolver.hasUniqueSolution(p.givens))
                val analysis = TechniqueDetector.analyzePuzzle(p)
                assertTrue("Logical solve failed for ${diff.displayName} #$i", analysis.solvedLogically)
                assertTrue(
                    "Cumulative rule failed for ${diff.displayName} #$i: counts=${analysis.techniqueCounts}",
                    TechniqueDetector.matchesCumulativeRule(analysis, diff)
                )
                val countsSummary = analysis.techniqueCounts.entries
                    .filter { it.value > 0 }
                    .sortedWith(compareBy({ TechniqueDetector.REGULAR_TECHNIQUE_TIER[it.key] ?: 99 }, { it.key.ordinal }))
                    .joinToString(", ") { "${it.key.title}=${it.value}" }
                println("REPORT|${diff.displayName}|#$i|${elapsedMs}ms|hardest=${analysis.hardestTechnique.title}|$countsSummary")
            }
        }
    }

    @Test
    fun regularPuzzleCache_fillsFiveVerifiedPuzzlesPerEasyLevel() {
        kotlinx.coroutines.runBlocking {
            com.nejma.sudoku.engine.RegularPuzzleCache.clear()
            com.nejma.sudoku.engine.RegularPuzzleCache.fillLevel(Difficulty.EASY)
            assertEquals(5, com.nejma.sudoku.engine.RegularPuzzleCache.count(Difficulty.EASY))
            repeat(5) {
                val p = com.nejma.sudoku.engine.RegularPuzzleCache.takeOrNull(Difficulty.EASY)
                assertNotNull(p)
                assertEquals(Difficulty.EASY, p!!.difficulty)
                assertTrue(SudokuSolver.hasUniqueSolution(p.givens))
                val analysis = TechniqueDetector.analyzePuzzle(p)
                assertTrue(analysis.solvedLogically)
                assertEquals(Difficulty.EASY, analysis.difficulty)
            }
            assertEquals(0, com.nejma.sudoku.engine.RegularPuzzleCache.count(Difficulty.EASY))
        }
    }

    @Test
    fun killerAcademyLessons_allBoardsValidAndUnique() {
        val solution = com.nejma.sudoku.engine.AcademyKillerPathData.SOLUTION
        val killer = com.nejma.sudoku.engine.AcademyLessons.KILLER_TRACK
        val expectedIds = listOf(
            "killer_cage_rules",
            "killer_single_cell",
            "killer_unique_combos",
            "killer_combo_elim",
            "killer_rule_of_45",
            "killer_innies_outies",
            "killer_cage_box"
        )
        assertEquals(expectedIds, killer.map { it.id })
        assertEquals(listOf(36, 37, 38, 39, 40, 41, 42), killer.map { it.order })
        assertTrue("Solution must be valid solved Sudoku", SudokuSolver.isSolved(solution))

        killer.forEach { lesson ->
            val cages = lesson.cages
            assertTrue("Lesson ${lesson.id} must have cages", cages.isNotEmpty())

            // 1. All 81 cells covered exactly once
            val covered = IntArray(81)
            cages.forEach { cage ->
                assertTrue("Cage ${cage.id} in ${lesson.id} must be non-empty", cage.cells.isNotEmpty())
                // Distinct digits & exact sum arithmetic against SOLUTION
                val digits = cage.cells.map { solution[it] }
                assertEquals("Duplicate digit in cage ${cage.id} of ${lesson.id}", digits.size, digits.toSet().size)
                assertEquals("Sum mismatch in cage ${cage.id} of ${lesson.id}", digits.sum(), cage.sum)

                // Orthogonal connectivity BFS
                val cellSet = cage.cells.toSet()
                val queue = ArrayDeque<Int>()
                val visited = mutableSetOf<Int>()
                val first = cage.cells.first()
                queue.add(first)
                visited.add(first)
                while (queue.isNotEmpty()) {
                    val cur = queue.removeFirst()
                    val r = cur / 9
                    val c = cur % 9
                    listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1).forEach { (nr, nc) ->
                        if (nr in 0..8 && nc in 0..8) {
                            val nIdx = nr * 9 + nc
                            if (nIdx in cellSet && visited.add(nIdx)) queue.add(nIdx)
                        }
                    }
                }
                assertEquals("Cage ${cage.id} in ${lesson.id} is disconnected", cellSet.size, visited.size)

                cage.cells.forEach { idx ->
                    assertTrue("Cell $idx out of range in ${lesson.id}", idx in 0..80)
                    covered[idx]++
                }
            }
            assertTrue("Lesson ${lesson.id} cages must cover every cell once", covered.all { it == 1 })

            // 2. Givens grid matches SOLUTION and is unique & solvable
            val givens = IntArray(81)
            lesson.baseGrid.forEach { (idx, d) ->
                assertEquals("baseGrid[$idx] mismatch in ${lesson.id}", solution[idx], d)
                givens[idx] = d
            }
            assertTrue("Lesson ${lesson.id} not consistent", SudokuSolver.isConsistent(givens, cages))
            assertEquals("Lesson ${lesson.id} must have exactly 1 solution", 1, SudokuSolver.countSolutions(givens, cages, limit = 2))
            val solved = SudokuSolver.solveOne(givens, cages)
            assertNotNull("Lesson ${lesson.id} unsolvable", solved)
            org.junit.Assert.assertArrayEquals("Lesson ${lesson.id} solver output differs from SOLUTION", solution, solved)

            // 3. Step placements & try task match SOLUTION
            lesson.steps.forEach { step ->
                step.placedDigits.forEach { (idx, d) ->
                    assertEquals("step ${step.kind} placedDigits[$idx] mismatch in ${lesson.id}", solution[idx], d)
                }
            }
            val tryTarget = lesson.tryTask
            tryTarget.targetCells.forEach { cell ->
                assertTrue("try target cell $cell must start empty in ${lesson.id}", cell !in lesson.baseGrid)
                if (tryTarget.targetDigit != null) {
                    assertEquals("try targetDigit mismatch at $cell in ${lesson.id}", solution[cell], tryTarget.targetDigit)
                }
            }
            println("KILLER_LESSON_OK|${lesson.id}|order=${lesson.order}|cages=${cages.size}|givens=${lesson.baseGrid.size}|pts=${lesson.rewardPoints}")
        }
    }
}
