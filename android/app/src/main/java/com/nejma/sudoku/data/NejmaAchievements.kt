package com.nejma.sudoku.data

import com.nejma.sudoku.engine.AcademyLessons

/**
 * Rich catalog of Nejma achievements shown on the Wall tab.
 * 7 categories in 4 tiers (Bronze, Silver, Gold, Platinum) plus 10 hidden achievements.
 * All target and reward numbers come from [NejmaProgressionConstants].
 */
object NejmaAchievements {

    private fun buildFourTiers(
        prefix: String,
        titles: List<String>,
        descriptionOf: (Int) -> String,
        targets: List<Int>,
        progressOf: (NejmaProfile) -> Int
    ): List<AchievementDef> {
        val tiers = AchievementTier.entries
        return tiers.mapIndexed { idx, tier ->
            val target = targets[idx]
            AchievementDef(
                id = "${prefix}_${tier.name.lowercase()}",
                title = titles[idx],
                description = descriptionOf(target),
                target = target,
                rewardPoints = NejmaProgressionConstants.TIER_REWARD_POINTS[idx],
                hidden = false,
                tier = tier,
                progressOf = progressOf
            )
        }
    }

    val ALL: List<AchievementDef> = buildList {
        addAll(
            buildFourTiers(
                prefix = "total_solves",
                titles = listOf("Star Apprentice", "Tile Cutter", "Mosaic Maker", "Grand Atelier"),
                descriptionOf = { "Solve $it puzzles." },
                targets = NejmaProgressionConstants.TIER_TOTAL_SOLVES,
                progressOf = { it.totalSolved }
            )
        )
        addAll(
            buildFourTiers(
                prefix = "daily_streak",
                titles = listOf("Week of Stars", "Lunar Cycle", "Hundred Suns", "Year of Light"),
                descriptionOf = { "Reach a $it-day Daily streak." },
                targets = NejmaProgressionConstants.TIER_DAILY_STREAK,
                progressOf = { it.bestStreak }
            )
        )
        addAll(
            buildFourTiers(
                prefix = "no_hint_solves",
                titles = listOf("Clear Mind", "Steady Eye", "Pure Deduction", "Silent Master"),
                descriptionOf = { "Solve $it puzzles with no hints." },
                targets = NejmaProgressionConstants.TIER_NO_HINT_SOLVES,
                progressOf = { it.noHintSolved }
            )
        )
        addAll(
            buildFourTiers(
                prefix = "killer_solves",
                titles = listOf("Cage Breaker", "Sum Sculptor", "Cage Architect", "Killer Sovereign"),
                descriptionOf = { "Solve $it Killer puzzles." },
                targets = NejmaProgressionConstants.TIER_KILLER_SOLVES,
                progressOf = { it.killerSolved }
            )
        )
        addAll(
            buildFourTiers(
                prefix = "legendary_solves",
                titles = listOf("First Legend", "Star Forger", "Mythic Artisan", "Legend Immortal"),
                descriptionOf = { "Solve $it Legendary puzzles." },
                targets = NejmaProgressionConstants.TIER_LEGENDARY_SOLVES,
                progressOf = { it.legendarySolved }
            )
        )
        addAll(
            buildFourTiers(
                prefix = "academy_mastered",
                titles = listOf("Academy Novice", "Academy Scholar", "Academy Adept", "Academy Master"),
                descriptionOf = { "Master $it Academy lessons." },
                targets = NejmaProgressionConstants.TIER_ACADEMY_MASTERED_PREFIX + AcademyLessons.ALL.size,
                progressOf = { it.completedLessonIds.size }
            )
        )
        addAll(
            buildFourTiers(
                prefix = "daily_completed",
                titles = listOf("Courtyard Regular", "Monthly Artisan", "Season Keeper", "Daily Eternal"),
                descriptionOf = { "Complete $it Daily puzzles." },
                targets = NejmaProgressionConstants.TIER_DAILY_COMPLETED,
                progressOf = { it.wallTiles.size }
            )
        )

        // 10 Hidden achievements
        add(
            AchievementDef(
                id = "hidden_first_star",
                title = "First Star",
                description = "Complete your first Nejma Sudoku puzzle.",
                target = NejmaProgressionConstants.HIDDEN_FIRST_SOLVE_TARGET,
                rewardPoints = NejmaProgressionConstants.HIDDEN_REWARD_SMALL,
                hidden = true,
                progressOf = { it.totalSolved }
            )
        )
        add(
            AchievementDef(
                id = "hidden_flawless",
                title = "Unblemished",
                description = "Solve a puzzle with zero mistakes.",
                target = NejmaProgressionConstants.HIDDEN_FLAWLESS_TARGET,
                rewardPoints = NejmaProgressionConstants.HIDDEN_REWARD_SMALL,
                hidden = true,
                progressOf = { it.perfectSolved }
            )
        )
        add(
            AchievementDef(
                id = "hidden_flawless_10",
                title = "Steady Hand",
                description = "Solve 10 puzzles with zero mistakes.",
                target = NejmaProgressionConstants.HIDDEN_FLAWLESS_TEN_TARGET,
                rewardPoints = NejmaProgressionConstants.HIDDEN_REWARD_MEDIUM,
                hidden = true,
                progressOf = { it.perfectSolved }
            )
        )
        add(
            AchievementDef(
                id = "hidden_no_hint",
                title = "Quiet Hand",
                description = "Solve a puzzle without opening a single hint.",
                target = NejmaProgressionConstants.HIDDEN_NO_HINT_FIRST_TARGET,
                rewardPoints = NejmaProgressionConstants.HIDDEN_REWARD_SMALL,
                hidden = true,
                progressOf = { it.noHintSolved }
            )
        )
        add(
            AchievementDef(
                id = "hidden_sprinter",
                title = "Swift Glaze",
                description = "Complete any puzzle in under 5 minutes.",
                target = NejmaProgressionConstants.HIDDEN_SPRINTER_TARGET,
                rewardPoints = NejmaProgressionConstants.HIDDEN_REWARD_SMALL,
                hidden = true,
                progressOf = { it.fastSolvedCount }
            )
        )
        add(
            AchievementDef(
                id = "hidden_sprinter_10",
                title = "Rapid Compass",
                description = "Complete 10 puzzles in under 5 minutes.",
                target = NejmaProgressionConstants.HIDDEN_SPRINTER_TEN_TARGET,
                rewardPoints = NejmaProgressionConstants.HIDDEN_REWARD_MEDIUM,
                hidden = true,
                progressOf = { it.fastSolvedCount }
            )
        )
        add(
            AchievementDef(
                id = "hidden_combos",
                title = "Arithmetic Eye",
                description = "Consult the Killer Combos helper 5 times.",
                target = NejmaProgressionConstants.HIDDEN_COMBOS_TARGET,
                rewardPoints = NejmaProgressionConstants.HIDDEN_REWARD_SMALL,
                hidden = true,
                progressOf = { it.killerCombosOpened }
            )
        )
        add(
            AchievementDef(
                id = "hidden_archivist",
                title = "Pattern Keeper",
                description = "Import or export a puzzle using the Workshop.",
                target = NejmaProgressionConstants.HIDDEN_ARCHIVIST_TARGET,
                rewardPoints = NejmaProgressionConstants.HIDDEN_REWARD_SMALL,
                hidden = true,
                progressOf = { it.importedCount + it.exportedCount }
            )
        )
        add(
            AchievementDef(
                id = "hidden_legend_no_hint",
                title = "Unassisted Legend",
                description = "Solve a Legendary puzzle without using hints.",
                target = NejmaProgressionConstants.HIDDEN_LEGEND_NO_HINT_TARGET,
                rewardPoints = NejmaProgressionConstants.HIDDEN_REWARD_LARGE,
                hidden = true,
                progressOf = { it.legendaryNoHintSolved }
            )
        )
        add(
            AchievementDef(
                id = "hidden_regular_century",
                title = "Pure Geometrician",
                description = "Complete 100 Regular puzzles.",
                target = NejmaProgressionConstants.HIDDEN_REGULAR_CENTURY_TARGET,
                rewardPoints = NejmaProgressionConstants.HIDDEN_REWARD_LARGE,
                hidden = true,
                progressOf = { it.regularSolved }
            )
        )
    }

    /** Checks for newly completed achievements and returns them with total bonus points. */
    fun evaluateNewUnlocks(profile: NejmaProfile): List<AchievementDef> {
        return ALL.filter { def ->
            def.id !in profile.unlockedAchievementIds && def.progressOf(profile) >= def.target
        }
    }
}
