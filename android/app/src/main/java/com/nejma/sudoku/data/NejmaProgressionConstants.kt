package com.nejma.sudoku.data

import com.nejma.sudoku.engine.Difficulty
import kotlin.math.roundToInt

/**
 * Single source of truth for all Nejma scoring, Wall tile unlock thresholds,
 * lifetime-point ranks, and achievement tier targets.
 */
object NejmaProgressionConstants {

    // -------------------------------------------------------------------------
    // Points per solve
    // -------------------------------------------------------------------------
    const val POINTS_EASY: Int = 100
    const val POINTS_MEDIUM: Int = 180
    const val POINTS_HARD: Int = 280
    const val POINTS_EXPERT: Int = 420
    const val POINTS_LEGENDARY: Int = 600

    const val HINT_PENALTY_FRACTION: Float = 0.20f
    const val MIN_HINT_BASE_FRACTION: Float = 0.40f
    const val NO_MISTAKES_MULTIPLIER: Float = 1.10f
    const val DAILY_MULTIPLIER: Float = 1.50f
    const val REPLAY_DAILY_MULTIPLIER: Float = 0.50f
    const val REVEALED_POINTS: Int = 0
    const val FAST_SOLVE_MAX_SECONDS: Long = 300L

    fun basePointsFor(difficulty: Difficulty): Int = when (difficulty) {
        Difficulty.EASY -> POINTS_EASY
        Difficulty.MEDIUM -> POINTS_MEDIUM
        Difficulty.HARD -> POINTS_HARD
        Difficulty.EXPERT -> POINTS_EXPERT
        Difficulty.LEGENDARY -> POINTS_LEGENDARY
    }

    /**
     * Computes points awarded for a finished game:
     * - Revealed: 0
     * - Hints: -20% each, minimum 40% of base
     * - No mistakes: +10%
     * - Daily: x1.5 (replay of a past, revealed, or already-solved daily: x0.5)
     */
    fun calculateSolvePoints(
        difficulty: Difficulty,
        hintsUsed: Int,
        mistakes: Int,
        isDaily: Boolean,
        isReplayOrPastDaily: Boolean,
        outcome: GameOutcome
    ): Int {
        if (outcome == GameOutcome.REVEALED) return REVEALED_POINTS
        val base = basePointsFor(difficulty).toFloat()
        val hintFactor = (1f - hintsUsed.coerceAtLeast(0) * HINT_PENALTY_FRACTION)
            .coerceAtLeast(MIN_HINT_BASE_FRACTION)
        var pts = base * hintFactor
        if (mistakes == 0) pts *= NO_MISTAKES_MULTIPLIER
        if (isDaily) {
            pts *= if (isReplayOrPastDaily) REPLAY_DAILY_MULTIPLIER else DAILY_MULTIPLIER
        }
        return pts.roundToInt()
    }

    // -------------------------------------------------------------------------
    // Wall: 100 ancient city tiles unlocked in order by lifetime points
    // Tile n (1-based) costs 200 + 20 * (n - 1).
    // Tile 1 = 200, Tile 50 = 1,180, Tile 100 = 2,180, all 100 = 119,000.
    // -------------------------------------------------------------------------
    const val MAX_UNPENALISED_MISTAKES: Int = 3
    const val WALL_TILE_COUNT: Int = 100
    const val WALL_FIRST_TILE_COST: Int = 200
    const val WALL_TILE_STEP_COST: Int = 20
    const val OLD_WALL_FIRST_TILE_COST: Int = 100
    const val OLD_WALL_TILE_STEP_COST: Int = 10
    const val WALL_GRID_COLUMNS: Int = 5

    val WILAYA_NAMES: List<String> = listOf(
        "Icosium",
        "Caesarea",
        "Hippo",
        "Cirta",
        "Saldae",
        "Rusicade",
        "Igilgili",
        "Rusguniae",
        "Rusuccuru",
        "Siga",
        "Bethioua",
        "Gunugu",
        "Quiza",
        "Rusazus",
        "Rusippisir",
        "Calama",
        "Thagaste",
        "Madaura",
        "Thagura",
        "Thibilis",
        "Tipasa",
        "Thamugadi",
        "Cuicul",
        "Lambaesis",
        "Altava",
        "Sitifis",
        "Zana",
        "Thubursicu",
        "Tiddis",
        "Milev",
        "Lamasba",
        "Lambiridi",
        "Bagai",
        "Gadiaufala",
        "Nicives",
        "Timici",
        "Paratianis",
        "Petra",
        "Thamalla",
        "Tabouda",
        "Tamanouna",
        "Macomades",
        "Mascula",
        "Vescera",
        "Calceus",
        "Rusubbicari",
        "Chullu",
        "Iomnium",
        "Cartennae",
        "Mersa",
        "Maghnia",
        "Albulae",
        "Bouhanifia",
        "Tassacora",
        "Ghardaia",
        "Regiae",
        "Timimoun",
        "Columnata",
        "Mina",
        "Djanet",
        "Popthensis",
        "Tagremaret",
        "Tamanrasset",
        "Gemellae",
        "Tubusuctu",
        "Auzia",
        "Rapidum",
        "Zucchabar",
        "Malliana",
        "Tingitanum",
        "Righa",
        "Elhamma",
        "Hoggar",
        "Theveste",
        "Besseriani",
        "Badias",
        "Thabudeos",
        "Tobna",
        "Zarai",
        "Cellas",
        "Verecunda",
        "Tigisis",
        "Sila",
        "Sigus",
        "Vanariona",
        "Horrea",
        "Mons",
        "Cissi",
        "Bida",
        "Tigava",
        "Lucu",
        "Pomaria",
        "Tassili",
        "Miliaria",
        "Tahert",
        "Qalaa",
        "Achir",
        "Sedrata",
        "Tamentit",
        "Taghit"
    )

    fun wallTileCost(tileNumber1Based: Int): Int =
        WALL_FIRST_TILE_COST + WALL_TILE_STEP_COST * (tileNumber1Based - 1)

    fun cumulativePointsForTiles(tileCount: Int): Int {
        val n = tileCount.coerceIn(0, WALL_TILE_COUNT)
        return n * WALL_FIRST_TILE_COST + (WALL_TILE_STEP_COST * n * (n - 1)) / 2
    }

    val WALL_TOTAL_POINTS: Int = cumulativePointsForTiles(WALL_TILE_COUNT) // 119,000

    fun oldCumulativePointsForTiles(tileCount: Int): Int {
        val n = tileCount.coerceIn(0, WALL_TILE_COUNT)
        return n * OLD_WALL_FIRST_TILE_COST + (OLD_WALL_TILE_STEP_COST * n * (n - 1)) / 2
    }

    fun oldUnlockedWallTileCount(lifetimePoints: Int): Int {
        var count = 0
        while (count < WALL_TILE_COUNT && lifetimePoints >= oldCumulativePointsForTiles(count + 1)) {
            count++
        }
        return count
    }

    fun unlockedWallTileCount(lifetimePoints: Int): Int {
        var count = 0
        while (count < WALL_TILE_COUNT && lifetimePoints >= cumulativePointsForTiles(count + 1)) {
            count++
        }
        return count
    }

    data class WallNextTileProgress(
        val unlockedCount: Int,
        val totalCount: Int,
        val nextTileName: String?,
        val currentTowardNext: Int,
        val costOfNext: Int,
        val pointsNeeded: Int,
        val fraction: Float
    )

    fun wallNextTileProgress(
        lifetimePoints: Int,
        storedUnlockedCount: Int = 0
    ): WallNextTileProgress {
        val unlocked = maxOf(
            storedUnlockedCount,
            unlockedWallTileCount(lifetimePoints)
        ).coerceIn(0, WALL_TILE_COUNT)
        if (unlocked >= WALL_TILE_COUNT) {
            return WallNextTileProgress(
                unlockedCount = WALL_TILE_COUNT,
                totalCount = WALL_TILE_COUNT,
                nextTileName = null,
                currentTowardNext = 0,
                costOfNext = 0,
                pointsNeeded = 0,
                fraction = 1f
            )
        }
        val prevTotal = cumulativePointsForTiles(unlocked)
        val nextTotal = cumulativePointsForTiles(unlocked + 1)
        val costNext = wallTileCost(unlocked + 1)
        val current = (lifetimePoints - prevTotal).coerceIn(0, costNext)
        val needed = (nextTotal - lifetimePoints).coerceAtLeast(0)
        return WallNextTileProgress(
            unlockedCount = unlocked,
            totalCount = WALL_TILE_COUNT,
            nextTileName = WILAYA_NAMES[unlocked],
            currentTowardNext = current,
            costOfNext = costNext,
            pointsNeeded = needed,
            fraction = (current.toFloat() / costNext.coerceAtLeast(1)).coerceIn(0f, 1f)
        )
    }

    // -------------------------------------------------------------------------
    // Ranks by lifetime points
    // -------------------------------------------------------------------------
    const val RANK_APPRENTICE_POINTS: Int = 0
    const val RANK_CRAFTSMAN_POINTS: Int = 3_000
    const val RANK_MASTER_POINTS: Int = 15_000
    const val RANK_ARCHITECT_POINTS: Int = 50_000
    const val RANK_GRAND_ARCHITECT_POINTS: Int = 90_000

    data class RankDef(val title: String, val minLifetimePoints: Int)

    val RANKS: List<RankDef> = listOf(
        RankDef("Apprentice", RANK_APPRENTICE_POINTS),
        RankDef("Craftsman", RANK_CRAFTSMAN_POINTS),
        RankDef("Master", RANK_MASTER_POINTS),
        RankDef("Architect", RANK_ARCHITECT_POINTS),
        RankDef("Grand Architect", RANK_GRAND_ARCHITECT_POINTS)
    )

    fun rankForLifetimePoints(lifetimePoints: Int): RankDef =
        RANKS.lastOrNull { lifetimePoints >= it.minLifetimePoints } ?: RANKS.first()

    // -------------------------------------------------------------------------
    // Achievement tier targets (Bronze, Silver, Gold, Platinum)
    // -------------------------------------------------------------------------
    val TIER_TOTAL_SOLVES: List<Int> = listOf(10, 100, 500, 2_000)
    val TIER_DAILY_STREAK: List<Int> = listOf(7, 30, 100, 365)
    val TIER_NO_HINT_SOLVES: List<Int> = listOf(10, 50, 250, 1_000)
    val TIER_KILLER_SOLVES: List<Int> = listOf(10, 50, 250, 1_000)
    val TIER_LEGENDARY_SOLVES: List<Int> = listOf(1, 10, 50, 200)
    val TIER_ACADEMY_MASTERED_PREFIX: List<Int> = listOf(5, 15, 30)
    val TIER_DAILY_COMPLETED: List<Int> = listOf(7, 30, 100, 365)

    // Tier reward points (Bronze, Silver, Gold, Platinum)
    val TIER_REWARD_POINTS: List<Int> = listOf(50, 150, 400, 1_000)

    // Hidden achievement targets & rewards
    const val HIDDEN_FIRST_SOLVE_TARGET: Int = 1
    const val HIDDEN_FLAWLESS_TARGET: Int = 1
    const val HIDDEN_FLAWLESS_TEN_TARGET: Int = 10
    const val HIDDEN_NO_HINT_FIRST_TARGET: Int = 1
    const val HIDDEN_SPRINTER_TARGET: Int = 1
    const val HIDDEN_SPRINTER_TEN_TARGET: Int = 10
    const val HIDDEN_COMBOS_TARGET: Int = 5
    const val HIDDEN_ARCHIVIST_TARGET: Int = 1
    const val HIDDEN_LEGEND_NO_HINT_TARGET: Int = 1
    const val HIDDEN_REGULAR_CENTURY_TARGET: Int = 100

    const val HIDDEN_REWARD_SMALL: Int = 60
    const val HIDDEN_REWARD_MEDIUM: Int = 120
    const val HIDDEN_REWARD_LARGE: Int = 250
}
