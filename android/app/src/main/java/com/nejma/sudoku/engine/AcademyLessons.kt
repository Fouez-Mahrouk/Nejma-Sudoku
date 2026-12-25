package com.nejma.sudoku.engine

/**
 * Curated Academy syllabus: 42 interactive lessons across 5 main winding-route sections
 * (Foundations, Locked Sets, Patterns, Wings & Rectangles, Chains) plus a 7-lesson Killer Track.
 * Nothing is locked — every lesson is accessible at any time with 3 states and 4 steps.
 */
object AcademyLessons {

    val MAIN_SECTIONS: List<AcademySection> = listOf(
        AcademySection.FOUNDATIONS,
        AcademySection.LOCKED_SETS,
        AcademySection.PATTERNS,
        AcademySection.WINGS_RECTANGLES,
        AcademySection.CHAINS
    )

    val ALL: List<AcademyLesson> =
        AcademyFoundationsData.LESSONS +
            AcademyPatternsData.LESSONS +
            AcademyChainsKillerData.LESSONS +
            AcademyKillerPathData.LESSONS

    val BY_SECTION: Map<AcademySection, List<AcademyLesson>> =
        ALL.groupBy { it.section }

    val KILLER_TRACK: List<AcademyLesson> =
        BY_SECTION[AcademySection.KILLER_TRACK].orEmpty()

    /** Rank title and overall mastery progress based on completed/mastered lessons. */
    fun rankFor(completedCount: Int): Pair<String, Float> {
        val total = ALL.size.coerceAtLeast(1)
        val progress = (completedCount.toFloat() / total).coerceIn(0f, 1f)
        val title = when {
            completedCount >= ALL.size -> "Architect"
            completedCount >= 24 -> "Master"
            completedCount >= 10 -> "Craftsman"
            else -> "Apprentice"
        }
        return title to progress
    }
}
