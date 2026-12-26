package com.nejma.sudoku.engine

import java.util.ArrayDeque
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Thread-safe in-memory cache keeping up to [CACHE_PER_LEVEL] verified Regular Sudoku puzzles
 * for each [Difficulty]. Every cached puzzle is strictly unique and logically graded to match
 * its bucket without relying on clue count.
 */
object RegularPuzzleCache {
    const val CACHE_PER_LEVEL = 5

    private val lock = Any()
    private val buckets: Map<Difficulty, ArrayDeque<SudokuPuzzle>> =
        Difficulty.entries.associateWith { ArrayDeque() }
    private val seedCounter = AtomicLong(System.nanoTime())

    fun count(difficulty: Difficulty): Int = synchronized(lock) {
        buckets[difficulty]?.size ?: 0
    }

    fun takeOrNull(difficulty: Difficulty): SudokuPuzzle? = synchronized(lock) {
        val q = buckets[difficulty] ?: return@synchronized null
        if (q.isEmpty()) null else q.removeFirst()
    }

    fun putIfNeeded(puzzle: SudokuPuzzle): Boolean {
        if (puzzle.mode != GameMode.REGULAR) return false
        return synchronized(lock) {
            val q = buckets[puzzle.difficulty] ?: return@synchronized false
            if (q.size >= CACHE_PER_LEVEL) {
                false
            } else {
                q.addLast(puzzle)
                true
            }
        }
    }

    /** Every ready puzzle, so the app can keep them across restarts. */
    fun snapshot(): List<SudokuPuzzle> = synchronized(lock) { buckets.values.flatMap { it.toList() } }

    fun clear() = synchronized(lock) {
        buckets.values.forEach { it.clear() }
    }

    /**
     * Generates and caches Regular puzzles on the caller's background coroutine until [difficulty]
     * holds [CACHE_PER_LEVEL] verified puzzles (or the coroutine is cancelled).
     */
    suspend fun fillLevel(difficulty: Difficulty, onAdded: () -> Unit = {}) {
        while (count(difficulty) < CACHE_PER_LEVEL) {
            currentCoroutineContext().ensureActive()
            val seed = seedCounter.incrementAndGet() * 0x9E3779B97F4A7C15UL.toLong()
            val puzzle = PuzzleGenerator.generateRegularOrNull(
                seed = seed,
                targetDifficulty = difficulty,
                maxAttempts = 12
            )
            if (puzzle != null && putIfNeeded(puzzle)) {
                onAdded()
            }
        }
    }

    /** Fills all 5 levels in order from Gentle to Legendary. */
    suspend fun fillAllLevels(onAdded: () -> Unit = {}) {
        for (diff in Difficulty.entries) {
            fillLevel(diff, onAdded)
        }
    }
}
