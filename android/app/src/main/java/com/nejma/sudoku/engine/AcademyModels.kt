package com.nejma.sudoku.engine

/** Five sections on the main winding Academy route plus the separate Killer track. */
enum class AcademySection(
    val title: String,
    val subtitle: String,
    val isSeparateTrack: Boolean = false
) {
    FOUNDATIONS("Foundations", "Essential single-house deductions"),
    LOCKED_SETS("Locked Sets", "Pointing, claiming, pairs, triples & quads"),
    PATTERNS("Patterns", "Fish, skyscrapers, kites & coloring"),
    WINGS_RECTANGLES("Wings & Rectangles", "Pivot wings, unique rectangles & BUG+1"),
    CHAINS("Chains", "Strong/weak links, ALS & forcing chains"),
    KILLER_TRACK("Killer Track", "Separate track for sum-cage mastery", isSeparateTrack = true)
}

/** Four sequential interactive steps inside every Academy lesson. */
enum class LessonStepKind(val label: String) {
    EXPLAIN("Explain"),
    WATCH("Watch"),
    TRY("Try"),
    QUIZ("Quiz")
}

/** Three mastery states per lesson (plus NONE when not yet started). */
enum class LessonMasteryState(val label: String, val rank: Int) {
    NONE("New", 0),
    LEARNED("Learned", 1),
    PRACTICED("Practiced", 2),
    MASTERED("Mastered", 3)
}

/** Interactive Try challenge: the learner selects the correct cell (or picks a digit/option). */
data class LessonTryTask(
    val prompt: String,
    /** Cells the user can tap as the target solution. */
    val targetCells: Set<Int>,
    /** Optional digit the user should pick after (or directly to) solve. Null means tapping the right cell solves it. */
    val targetDigit: Int? = null,
    val candidateChoices: List<Int> = emptyList(),
    val hintText: String,
    val successText: String
)

/** Single comprehension Quiz question at step 4 of a lesson. */
data class LessonQuizQuestion(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

/** One visual step inside an interactive Academy lesson mini-board. */
data class LessonStep(
    val kind: LessonStepKind = LessonStepKind.EXPLAIN,
    val title: String,
    val body: String,
    val highlightCells: List<Int> = emptyList(),
    val secondaryCells: List<Int> = emptyList(),
    val arrows: List<HintArrow> = emptyList(),
    val placedDigits: Map<Int, Int> = emptyMap(),
    val candidateBadges: Map<Int, List<Int>> = emptyMap(),
    val eliminatedCandidates: Map<Int, List<Int>> = emptyMap()
)

/** Interactive Academy lesson definition positioned along the winding route. */
data class AcademyLesson(
    val id: String,
    val order: Int,
    val section: AcademySection,
    val title: String,
    val subtitle: String,
    val techniqueTag: String,
    val rewardPoints: Int,
    val boardSize: Int = 9,
    val baseGrid: Map<Int, Int> = emptyMap(),
    val cages: List<KillerCage> = emptyList(),
    val steps: List<LessonStep>, // Always 4 steps: EXPLAIN, WATCH, TRY, QUIZ
    val tryTask: LessonTryTask,
    val quiz: LessonQuizQuestion
)
