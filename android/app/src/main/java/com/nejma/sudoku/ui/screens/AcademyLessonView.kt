package com.nejma.sudoku.ui.screens

import com.nejma.sudoku.ui.components.Translator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import com.nejma.sudoku.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nejma.sudoku.R
import com.nejma.sudoku.engine.AcademyLesson
import com.nejma.sudoku.engine.KillerEngine
import com.nejma.sudoku.engine.LessonMasteryState
import com.nejma.sudoku.engine.LessonStep
import com.nejma.sudoku.engine.LessonStepKind
import com.nejma.sudoku.ui.theme.FigtreeFontFamily
import com.nejma.sudoku.ui.theme.NejmaTheme
import com.nejma.sudoku.ui.theme.TabularDigitStyle
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Interactive 4-step Academy lesson screen (Explain, Watch, Try, Quiz).
 * Includes a "Reset step" button on every step and a "Retake lesson" button on every lesson.
 */
@Composable
fun LessonDetailView(
    lesson: AcademyLesson,
    masteryState: LessonMasteryState,
    onBack: () -> Unit,
    onUpdateState: (LessonMasteryState) -> Unit,
    onRetakeLesson: () -> Unit,
    onFinishLesson: () -> Unit
) {
    val colors = NejmaTheme.colors
    BackHandler(onBack = onBack)

    var stepIndex by remember(lesson.id) { mutableIntStateOf(0) }
    var resetEpoch by remember(lesson.id) { mutableIntStateOf(0) }

    // Per-step interactive state (cleared by "Reset step" or "Retake lesson")
    var watchCuePlaying by remember(lesson.id, resetEpoch) { mutableStateOf(true) }
    var explainHighlighted by remember(lesson.id, resetEpoch) { mutableStateOf(true) }
    var trySelectedCell by remember(lesson.id, resetEpoch) { mutableStateOf<Int?>(null) }
    var trySolved by remember(lesson.id, resetEpoch) { mutableStateOf(false) }
    var tryFeedback by remember(lesson.id, resetEpoch) { mutableStateOf<String?>(null) }
    var tryShowHint by remember(lesson.id, resetEpoch) { mutableStateOf(false) }
    var quizSelectedIdx by remember(lesson.id, resetEpoch) { mutableStateOf<Int?>(null) }
    var quizSolved by remember(lesson.id, resetEpoch) { mutableStateOf(false) }

    val step = lesson.steps[stepIndex]
    val isLast = stepIndex == lesson.steps.lastIndex

    val tryRightSquareMsg = stringResource(R.string.try_right_square)
    val tryWrongSquareFmt = stringResource(R.string.try_wrong_square, "%1\$s")
    val tryTapCellFirstFmt = stringResource(R.string.try_tap_cell_first, "%1\$s")
    val tryWrongDigitFmt = stringResource(R.string.try_wrong_digit, "%1\$s", "%2\$s")

    fun resetCurrentStep() {
        when (step.kind) {
            LessonStepKind.EXPLAIN -> explainHighlighted = !explainHighlighted.also { explainHighlighted = true }
            LessonStepKind.WATCH -> watchCuePlaying = true
            LessonStepKind.TRY -> {
                trySelectedCell = null
                trySolved = false
                tryFeedback = null
                tryShowHint = false
            }
            LessonStepKind.QUIZ -> {
                quizSelectedIdx = null
                quizSolved = false
            }
        }
    }

    fun retakeWholeLesson() {
        onRetakeLesson()
        stepIndex = 0
        resetEpoch++
    }

    val pulse = if (step.kind == LessonStepKind.WATCH && watchCuePlaying) {
        val inf = rememberInfiniteTransition(label = "watch_cue")
        val v by inf.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "watch_alpha"
        )
        v
    } else 0.7f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("lesson_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_academy),
                            tint = colors.text
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lesson.title, style = MaterialTheme.typography.titleLarge, color = colors.text)
                        Text(
                            text = stringResource(R.string.lesson_step_progress, lesson.section.title, stepIndex + 1),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }
                LessonStateBadge(state = masteryState)
            }

            // 4 clickable step tabs: Explain, Watch, Try, Quiz
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                lesson.steps.forEachIndexed { idx, s ->
                    val selected = idx == stepIndex
                    val stepDone = when (s.kind) {
                        LessonStepKind.EXPLAIN -> masteryState.rank >= LessonMasteryState.LEARNED.rank || stepIndex > 0
                        LessonStepKind.WATCH -> masteryState.rank >= LessonMasteryState.LEARNED.rank
                        LessonStepKind.TRY -> trySolved || masteryState.rank >= LessonMasteryState.PRACTICED.rank
                        LessonStepKind.QUIZ -> quizSolved || masteryState == LessonMasteryState.MASTERED
                    }
                    Surface(
                        onClick = { stepIndex = idx },
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            selected -> colors.cobalt
                            stepDone -> colors.cobalt.copy(alpha = 0.14f).compositeOver(colors.card)
                            else -> colors.card
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected || stepDone) colors.cobalt else colors.borderSubtle
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("lesson_tab_${s.kind.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (stepDone && !selected) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.cobalt,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                            }
                            Text(
                                text = s.kind.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = if (selected) colors.onCobalt else colors.text,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            // Interactive mini-board
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.boardSurface,
                border = BorderStroke(1.5.dp, colors.cobalt.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                KeepLeftToRight {
                    LessonMiniBoard(
                        lesson = lesson,
                        step = step,
                        pulseAlpha = if (step.kind == LessonStepKind.WATCH) pulse else 1f,
                        interactive = step.kind == LessonStepKind.TRY && !trySolved,
                        selectedCell = if (step.kind == LessonStepKind.TRY) trySelectedCell else null,
                        solvedTryCells = if (step.kind == LessonStepKind.TRY && trySolved) lesson.tryTask.targetCells else emptySet(),
                        placedOverride = if (step.kind == LessonStepKind.TRY && trySolved && lesson.tryTask.targetDigit != null) {
                            lesson.tryTask.targetCells.firstOrNull()?.let { mapOf(it to lesson.tryTask.targetDigit) }.orEmpty()
                        } else emptyMap(),
                        onCellTap = { cellIdx ->
                            if (step.kind != LessonStepKind.TRY || trySolved) return@LessonMiniBoard
                            trySelectedCell = cellIdx
                            val task = lesson.tryTask
                            if (cellIdx in task.targetCells) {
                                if (task.targetDigit == null) {
                                    trySolved = true
                                    tryFeedback = task.successText
                                    onUpdateState(LessonMasteryState.PRACTICED)
                                } else {
                                    tryFeedback = tryRightSquareMsg
                                }
                            } else {
                                tryFeedback = tryWrongSquareFmt.format(Translator.translate(task.hintText))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
            }

            // Active step panel
            AnimatedContent(targetState = step, label = "lesson_step_card") { current ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = current.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.cobalt,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.cobalt.copy(alpha = 0.12f).compositeOver(colors.card)
                            ) {
                                Text(
                                    text = current.kind.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.cobalt,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(current.body, style = MaterialTheme.typography.bodyMedium, color = colors.text)

                        // Step-specific controls
                        when (current.kind) {
                            LessonStepKind.WATCH -> {
                                OutlinedButton(
                                    onClick = { watchCuePlaying = !watchCuePlaying },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        stringResource(
                                            if (watchCuePlaying) R.string.watch_pause_cue else R.string.watch_play_cue
                                        )
                                    )
                                }
                            }

                            LessonStepKind.TRY -> {
                                val task = lesson.tryTask
                                Text(task.prompt, style = MaterialTheme.typography.labelLarge, color = colors.text)
                                if (task.targetDigit != null && task.candidateChoices.isNotEmpty() && !trySolved) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        task.candidateChoices.forEach { d ->
                                            OutlinedButton(
                                                onClick = {
                                                    val cellOk = trySelectedCell in task.targetCells
                                                    if (!cellOk) {
                                                        tryFeedback = tryTapCellFirstFmt.format(d.toString())
                                                    } else if (d == task.targetDigit) {
                                                        trySolved = true
                                                        tryFeedback = task.successText
                                                        onUpdateState(LessonMasteryState.PRACTICED)
                                                    } else {
                                                        tryFeedback = tryWrongDigitFmt.format(d.toString(), Translator.translate(task.hintText))
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("try_digit_$d")
                                            ) {
                                                Text(
                                                    text = d.toString(),
                                                    style = TabularDigitStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (tryFeedback != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = (if (trySolved) colors.cobalt else colors.accent).copy(alpha = 0.14f).compositeOver(colors.card),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = tryFeedback!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.text,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                                if (!trySolved && !tryShowHint) {
                                    OutlinedButton(
                                        onClick = { tryShowHint = true },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(stringResource(R.string.try_show_hint))
                                    }
                                } else if (tryShowHint && !trySolved) {
                                    Text(
                                        text = stringResource(R.string.try_hint_prefix, Translator.translate(task.hintText)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }

                            LessonStepKind.QUIZ -> {
                                val q = lesson.quiz
                                Text(q.prompt, style = MaterialTheme.typography.labelLarge, color = colors.text)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    q.options.forEachIndexed { optIdx, optText ->
                                        val chosen = quizSelectedIdx == optIdx
                                        val isRight = optIdx == q.correctIndex
                                        Surface(
                                            onClick = {
                                                quizSelectedIdx = optIdx
                                                if (isRight) {
                                                    quizSolved = true
                                                    onUpdateState(LessonMasteryState.MASTERED)
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = when {
                                                chosen && isRight -> colors.cobalt.copy(alpha = 0.16f).compositeOver(colors.card)
                                                chosen && !isRight -> colors.errorContainer
                                                else -> colors.background
                                            },
                                            border = BorderStroke(
                                                width = if (chosen) 1.8.dp else 1.dp,
                                                color = when {
                                                    chosen && isRight -> colors.cobalt
                                                    chosen && !isRight -> colors.error
                                                    else -> colors.borderSubtle
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("quiz_opt_$optIdx")
                                        ) {
                                            Text(
                                                text = optText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.text,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                            )
                                        }
                                    }
                                }
                                if (quizSelectedIdx != null) {
                                    val correct = quizSelectedIdx == q.correctIndex
                                    Text(
                                        text = stringResource(
                                            if (correct) R.string.quiz_mastered_feedback else R.string.quiz_retry_feedback,
                                            Translator.translate(q.explanation)
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (correct) colors.cobalt else colors.error
                                    )
                                }
                            }

                            LessonStepKind.EXPLAIN -> Unit
                        }
                    }
                }
            }

            // Navigation row: Previous & Next / Finish
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { if (stepIndex > 0) stepIndex-- },
                    enabled = stepIndex > 0,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.action_previous))
                }
                Button(
                    onClick = {
                        when (step.kind) {
                            LessonStepKind.EXPLAIN -> {
                                stepIndex++
                            }
                            LessonStepKind.WATCH -> {
                                onUpdateState(LessonMasteryState.LEARNED)
                                stepIndex++
                            }
                            LessonStepKind.TRY -> {
                                stepIndex++
                            }
                            LessonStepKind.QUIZ -> {
                                onFinishLesson()
                            }
                        }
                    },
                    // Finishing needs the quiz answered correctly (or already mastered).
                    enabled = step.kind != LessonStepKind.QUIZ || quizSolved ||
                        masteryState == LessonMasteryState.MASTERED,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("lesson_next_button")
                ) {
                    Text(
                        stringResource(
                            if (isLast) {
                                if (masteryState == LessonMasteryState.MASTERED) R.string.action_finish else R.string.action_done
                            } else {
                                R.string.action_next_step
                            }
                        )
                    )
                }
            }

            // Required utility buttons: "Reset step" (on every step) & "Retake lesson" (on every lesson)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { resetCurrentStep() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("reset_step_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.reset_step))
                }
                OutlinedButton(
                    onClick = { retakeWholeLesson() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("retake_lesson_button")
                ) {
                    Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.retake_lesson))
                }
            }
        }
    }
}

/** Accessible icon + text badge for the 3 lesson states (Learned, Practiced, Mastered). */
@Composable
fun LessonStateBadge(state: LessonMasteryState, modifier: Modifier = Modifier) {
    val colors = NejmaTheme.colors
    if (state == LessonMasteryState.NONE) return
    val (bg, fg, icon) = when (state) {
        LessonMasteryState.LEARNED -> Triple(colors.cobalt.copy(alpha = 0.14f).compositeOver(colors.card), colors.cobalt, Icons.Outlined.BookmarkAdded)
        LessonMasteryState.PRACTICED -> Triple(colors.accent.copy(alpha = 0.22f).compositeOver(colors.card), colors.text, Icons.Outlined.EditNote)
        LessonMasteryState.MASTERED -> Triple(colors.cobalt, colors.onCobalt, Icons.Outlined.AutoAwesome)
        LessonMasteryState.NONE -> Triple(colors.tileEmpty, colors.textSecondary, Icons.Outlined.BookmarkAdded)
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
            Text(
                text = state.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = fg
            )
        }
    }
}

@Composable
private fun LessonMiniBoard(
    lesson: AcademyLesson,
    step: LessonStep,
    pulseAlpha: Float,
    interactive: Boolean,
    selectedCell: Int?,
    solvedTryCells: Set<Int>,
    placedOverride: Map<Int, Int>,
    onCellTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .background(colors.boardSurface)
            .pointerInput(interactive, lesson.id, step.kind) {
                if (interactive) {
                    detectTapGestures { offset ->
                        val cs = size.width / 9f
                        val c = (offset.x / cs).toInt().coerceIn(0, 8)
                        val r = (offset.y / cs).toInt().coerceIn(0, 8)
                        onCellTap(r * 9 + c)
                    }
                }
            }
    ) {
        val cs = size.width / 9f
        val bw = cs * 9f

        // Highlights
        step.secondaryCells.forEach { idx ->
            drawRect(
                color = colors.cobalt.copy(alpha = 0.14f),
                topLeft = Offset((idx % 9) * cs, (idx / 9) * cs),
                size = Size(cs, cs)
            )
        }
        step.highlightCells.forEach { idx ->
            drawRect(
                color = colors.accent.copy(alpha = 0.28f * pulseAlpha),
                topLeft = Offset((idx % 9) * cs, (idx / 9) * cs),
                size = Size(cs, cs)
            )
        }
        solvedTryCells.forEach { idx ->
            drawRect(
                color = colors.cobalt.copy(alpha = 0.28f),
                topLeft = Offset((idx % 9) * cs, (idx / 9) * cs),
                size = Size(cs, cs)
            )
        }
        if (selectedCell != null) {
            drawRect(
                color = colors.cobalt,
                topLeft = Offset((selectedCell % 9) * cs + 1.5f, (selectedCell / 9) * cs + 1.5f),
                size = Size(cs - 3f, cs - 3f),
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        // Plain grid
        for (i in 0..9) {
            val pos = i * cs
            val isBox = i % 3 == 0
            val w = if (isBox) 2.dp.toPx() else 0.8.dp.toPx()
            val c = if (isBox) colors.boxLine else colors.gridLine
            drawLine(c, Offset(pos, 0f), Offset(pos, bw), w)
            drawLine(c, Offset(0f, pos), Offset(bw, pos), w)
        }

        // Killer cage demo borders when present
        lesson.cages.forEach { cage ->
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
            val inset = cs * 0.08f
            cage.cells.forEach { idx ->
                val x0 = (idx % 9) * cs
                val y0 = (idx / 9) * cs
                val e = KillerEngine.cageEdgeMask(cage, idx)
                if (e.top) drawLine(colors.cobalt, Offset(x0 + inset, y0 + inset), Offset(x0 + cs - inset, y0 + inset), 1.6.dp.toPx(), pathEffect = dash)
                if (e.bottom) drawLine(colors.cobalt, Offset(x0 + inset, y0 + cs - inset), Offset(x0 + cs - inset, y0 + cs - inset), 1.6.dp.toPx(), pathEffect = dash)
                if (e.left) drawLine(colors.cobalt, Offset(x0 + inset, y0 + inset), Offset(x0 + inset, y0 + cs - inset), 1.6.dp.toPx(), pathEffect = dash)
                if (e.right) drawLine(colors.cobalt, Offset(x0 + cs - inset, y0 + inset), Offset(x0 + cs - inset, y0 + cs - inset), 1.6.dp.toPx(), pathEffect = dash)
            }
            val tl = cage.topLeftCell
            val lbl = textMeasurer.measure(
                cage.sum.toString(),
                TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = colors.text, fontFeatureSettings = "tnum")
            )
            drawText(lbl, topLeft = Offset((tl % 9) * cs + 3.dp.toPx(), (tl / 9) * cs + 2.dp.toPx()))
        }

        // Base + step + Try-solved digits
        val combined = lesson.baseGrid + step.placedDigits + placedOverride
        combined.forEach { (idx, d) ->
            val isNew = idx in step.placedDigits || idx in placedOverride
            val layout = textMeasurer.measure(
                d.toString(),
                TextStyle(
                    fontFamily = FigtreeFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (cs / density * 0.54f).coerceIn(13f, 22f).sp,
                    color = if (isNew) colors.cobalt else colors.text,
                    fontFeatureSettings = "tnum"
                )
            )
            drawText(
                layout,
                topLeft = Offset((idx % 9) * cs + (cs - layout.size.width) / 2f, (idx / 9) * cs + (cs - layout.size.height) / 2f)
            )
        }

        // Candidate badges & eliminations
        val allCands = (step.candidateBadges.keys + step.eliminatedCandidates.keys)
        allCands.forEach { idx ->
            if (idx in placedOverride) return@forEach
            val show = step.candidateBadges[idx].orEmpty()
            val elim = step.eliminatedCandidates[idx].orEmpty()
            val items = (show + elim).distinct()
            val topX = (idx % 9) * cs
            val topY = (idx / 9) * cs
            items.forEachIndexed { pos, d ->
                val isElim = d in elim
                val cx = topX + cs * (0.28f + (pos % 2) * 0.44f)
                val cy = topY + cs * (0.34f + (pos / 2) * 0.36f)
                drawCircle(
                    color = if (isElim) colors.error.copy(alpha = 0.25f) else colors.cobalt.copy(alpha = 0.2f),
                    radius = min(cs * 0.19f, 9.dp.toPx()),
                    center = Offset(cx, cy)
                )
                val l = textMeasurer.measure(
                    d.toString(),
                    TextStyle(
                        fontFamily = FigtreeFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        color = if (isElim) colors.error else colors.text,
                        fontFeatureSettings = "tnum"
                    )
                )
                drawText(l, topLeft = Offset(cx - l.size.width / 2f, cy - l.size.height / 2f))
            }
        }

        // Arrows
        step.arrows.forEach { arrow ->
            val s = Offset((arrow.from % 9) * cs + cs / 2f, (arrow.from / 9) * cs + cs / 2f)
            val e = Offset((arrow.to % 9) * cs + cs / 2f, (arrow.to / 9) * cs + cs / 2f)
            val col = if (arrow.isElimination) colors.error else colors.cobalt
            drawLine(
                col,
                s,
                e,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = if (arrow.isElimination) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null
            )
            val a = atan2(e.y - s.y, e.x - s.x)
            val hl = 7.dp.toPx()
            drawLine(col, e, Offset(e.x - hl * cos(a - 0.5f), e.y - hl * sin(a - 0.5f)), 2.dp.toPx())
            drawLine(col, e, Offset(e.x - hl * cos(a + 0.5f), e.y - hl * sin(a + 0.5f)), 2.dp.toPx())
        }
    }
}
