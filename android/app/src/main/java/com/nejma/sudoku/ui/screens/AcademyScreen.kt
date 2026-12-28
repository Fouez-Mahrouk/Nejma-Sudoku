package com.nejma.sudoku.ui.screens

import com.nejma.sudoku.ui.components.safeTopPadding
import com.nejma.sudoku.ui.components.ScrollBack
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import com.nejma.sudoku.ui.components.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nejma.sudoku.R
import com.nejma.sudoku.engine.AcademyLesson
import com.nejma.sudoku.engine.AcademyLessons
import com.nejma.sudoku.engine.AcademySection
import com.nejma.sudoku.engine.LessonMasteryState
import com.nejma.sudoku.ui.components.KhatamIcon
import com.nejma.sudoku.ui.theme.NejmaTheme
import com.nejma.sudoku.ui.theme.TabularDigitStyle

/**
 * Academy tab: opens with two Algerian horseshoe-arch doors (Regular & Killer).
 * Tapping a door enters that track only; Back returns to the doors.
 * Each track preserves its own progress and scroll position.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademyScreen(
    lessonStates: Map<String, LessonMasteryState>,
    activeLesson: AcademyLesson?,
    onSelectLesson: (AcademyLesson?) -> Unit,
    onUpdateLessonState: (AcademyLesson, LessonMasteryState) -> Unit,
    onRetakeLesson: (AcademyLesson) -> Unit,
    onResetWholeRoute: () -> Unit,
    onResetKillerTrack: () -> Unit = {},
    onCompleteLesson: (AcademyLesson) -> Unit,
    reducedMotion: Boolean = false,
    lastUsedTrack: AcademyTrack? = null,
    onLastUsedTrackChange: (AcademyTrack) -> Unit = {},
    regularScrollPos: Int = 0,
    onRegularScrollPosChange: (Int) -> Unit = {},
    killerScrollPos: Int = 0,
    onKillerScrollPosChange: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    var selectedTrackName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedTrack = selectedTrackName?.let { runCatching { AcademyTrack.valueOf(it) }.getOrNull() }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showResetKillerConfirm by remember { mutableStateOf(false) }

    val regularLessons = remember {
        AcademyLessons.MAIN_SECTIONS.flatMap { AcademyLessons.BY_SECTION[it].orEmpty() }
    }
    val killerLessons = AcademyLessons.KILLER_TRACK
    val regularMastered = regularLessons.count { lessonStates[it.id] == LessonMasteryState.MASTERED }
    val killerMastered = killerLessons.count { lessonStates[it.id] == LessonMasteryState.MASTERED }

    if (activeLesson != null) {
        ScrollBack(onBack = { onSelectLesson(null) }, modifier = Modifier.safeTopPadding()) {
            LessonDetailView(
                lesson = activeLesson,
                masteryState = lessonStates[activeLesson.id] ?: LessonMasteryState.NONE,
                onBack = { onSelectLesson(null) },
                onUpdateState = { newState -> onUpdateLessonState(activeLesson, newState) },
                onRetakeLesson = { onRetakeLesson(activeLesson) },
                onFinishLesson = { onCompleteLesson(activeLesson) }
            )
        }
        return
    }

    if (selectedTrack == null) {
        AcademyDoorsView(
            regularMastered = regularMastered,
            regularTotal = regularLessons.size,
            killerMastered = killerMastered,
            killerTotal = killerLessons.size,
            reducedMotion = reducedMotion,
            onOpenTrack = { track ->
                onLastUsedTrackChange(track)
                selectedTrackName = track.name
            },
            modifier = modifier
        )
        return
    }

    BackHandler {
        selectedTrackName = null
    }

    val scrollState = when (selectedTrack) {
        AcademyTrack.REGULAR -> rememberScrollState(initial = regularScrollPos)
        AcademyTrack.KILLER -> rememberScrollState(initial = killerScrollPos)
    }
    LaunchedEffect(scrollState, selectedTrack) {
        snapshotFlow { scrollState.value }.collect { pos ->
            when (selectedTrack) {
                AcademyTrack.REGULAR -> onRegularScrollPosChange(pos)
                AcademyTrack.KILLER -> onKillerScrollPosChange(pos)
            }
        }
    }

    ScrollBack(onBack = { selectedTrackName = null }, modifier = modifier.safeTopPadding()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { selectedTrackName = null },
                        modifier = Modifier.testTag("academy_back_to_doors_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_academy_doors),
                            tint = colors.text
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                if (selectedTrack == AcademyTrack.REGULAR) R.string.regular_track_header
                                else R.string.killer_track_header
                            ),
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.text
                        )
                        Text(
                            text = stringResource(
                                R.string.academy_mastered_count,
                                if (selectedTrack == AcademyTrack.REGULAR) regularMastered else killerMastered,
                                if (selectedTrack == AcademyTrack.REGULAR) regularLessons.size else killerLessons.size
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }

                if (selectedTrack == AcademyTrack.REGULAR) {
                    val practicedCount = regularLessons.count { lessonStates[it.id] == LessonMasteryState.PRACTICED }
                    val learnedCount = regularLessons.count { lessonStates[it.id] == LessonMasteryState.LEARNED }
                    val regularProgress = if (regularLessons.isEmpty()) 0f else regularMastered.toFloat() / regularLessons.size.toFloat()
                    val rankTitle = if (regularMastered >= regularLessons.size) {
                        "Architect"
                    } else {
                        AcademyLessons.rankFor(regularMastered).first
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.card,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    KhatamIcon(modifier = Modifier.size(22.dp), color = colors.accent, secondaryColor = colors.cobalt)
                                    Text(rankTitle, style = MaterialTheme.typography.titleLarge, color = colors.text)
                                }
                                Text(
                                    text = stringResource(R.string.academy_mastered_count, regularMastered, regularLessons.size),
                                    style = TabularDigitStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.accent)
                                )
                            }
                            LinearProgressIndicator(
                                progress = { regularProgress },
                                color = colors.accent,
                                trackColor = colors.tileEmpty,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    stringResource(R.string.academy_learned_label, learnedCount),
                                    style = TabularDigitStyle.copy(fontSize = 11.sp, color = colors.cobalt),
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Text(
                                    stringResource(R.string.academy_practiced_label, practicedCount),
                                    style = TabularDigitStyle.copy(fontSize = 11.sp, color = colors.text),
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Text(
                                    stringResource(R.string.academy_mastered_label, regularMastered),
                                    style = TabularDigitStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.accent)
                                )
                            }
                            OutlinedButton(
                                onClick = { showResetConfirm = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("reset_whole_route_button")
                            ) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.reset_whole_route))
                            }
                        }
                    }

                    var globalIdx = 0
                    AcademyLessons.MAIN_SECTIONS.forEachIndexed { secIdx, section ->
                        val lessons = AcademyLessons.BY_SECTION[section].orEmpty()
                        val secMastered = lessons.count { lessonStates[it.id] == LessonMasteryState.MASTERED }

                        SectionHeaderBanner(
                            sectionNumber = secIdx + 1,
                            section = section,
                            masteredCount = secMastered,
                            totalCount = lessons.size,
                            accentColor = colors.cobalt
                        )

                        lessons.forEachIndexed { localIdx, lesson ->
                            val state = lessonStates[lesson.id] ?: LessonMasteryState.NONE
                            val alignEnd = globalIdx % 2 == 1
                            WindingLessonNode(
                                lesson = lesson,
                                state = state,
                                showConnector = localIdx > 0,
                                alignEnd = alignEnd,
                                routeColor = colors.cobalt,
                                onClick = { onSelectLesson(lesson) }
                            )
                            globalIdx++
                        }
                    }
                } else {
                    val killerPracticed = killerLessons.count { lessonStates[it.id] == LessonMasteryState.PRACTICED }
                    val killerLearned = killerLessons.count { lessonStates[it.id] == LessonMasteryState.LEARNED }
                    val killerProgress = if (killerLessons.isEmpty()) 0f else killerMastered.toFloat() / killerLessons.size.toFloat()

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.accent.copy(alpha = 0.14f).compositeOver(colors.card),
                        border = BorderStroke(1.2.dp, colors.accent.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Outlined.GridView, contentDescription = null, tint = colors.text, modifier = Modifier.size(22.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stringResource(R.string.killer_track_header), style = MaterialTheme.typography.titleMedium, color = colors.text)
                                        Text(AcademySection.KILLER_TRACK.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.academy_mastered_count, killerMastered, killerLessons.size),
                                    style = TabularDigitStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.text)
                                )
                            }
                            LinearProgressIndicator(
                                progress = { killerProgress },
                                color = colors.accent,
                                trackColor = colors.tileEmpty,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    stringResource(R.string.academy_learned_label, killerLearned),
                                    style = TabularDigitStyle.copy(fontSize = 11.sp, color = colors.cobalt),
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Text(
                                    stringResource(R.string.academy_practiced_label, killerPracticed),
                                    style = TabularDigitStyle.copy(fontSize = 11.sp, color = colors.text),
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Text(
                                    stringResource(R.string.academy_mastered_label, killerMastered),
                                    style = TabularDigitStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.text)
                                )
                            }
                            OutlinedButton(
                                onClick = { showResetKillerConfirm = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("reset_killer_path_button")
                            ) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.reset_killer_path))
                            }
                        }
                    }

                    killerLessons.forEachIndexed { idx, lesson ->
                        val state = lessonStates[lesson.id] ?: LessonMasteryState.NONE
                        WindingLessonNode(
                            lesson = lesson,
                            state = state,
                            showConnector = idx > 0,
                            alignEnd = idx % 2 == 1,
                            routeColor = colors.accent,
                            onClick = { onSelectLesson(lesson) }
                        )
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = colors.card,
            title = { Text(stringResource(R.string.reset_route_dialog_title), style = MaterialTheme.typography.titleLarge, color = colors.text) },
            text = {
                Text(
                    stringResource(R.string.reset_route_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetWholeRoute()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                    modifier = Modifier.testTag("confirm_reset_route_button")
                ) {
                    Text(stringResource(R.string.action_reset_all))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showResetKillerConfirm) {
        AlertDialog(
            onDismissRequest = { showResetKillerConfirm = false },
            containerColor = colors.card,
            title = { Text(stringResource(R.string.reset_killer_dialog_title), style = MaterialTheme.typography.titleLarge, color = colors.text) },
            text = {
                Text(
                    stringResource(R.string.reset_killer_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetKillerConfirm = false
                        onResetKillerTrack()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                    modifier = Modifier.testTag("confirm_reset_killer_button")
                ) {
                    Text(stringResource(R.string.action_reset_killer))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetKillerConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SectionHeaderBanner(
    sectionNumber: Int,
    section: AcademySection,
    masteredCount: Int,
    totalCount: Int,
    accentColor: Color
) {
    val colors = NejmaTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = 0.10f).compositeOver(colors.card),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.section_header_format, sectionNumber, section.title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text
                )
                Text(section.subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
            Text(
                text = "$masteredCount/$totalCount",
                style = TabularDigitStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accentColor)
            )
        }
    }
}

@Composable
private fun WindingLessonNode(
    lesson: AcademyLesson,
    state: LessonMasteryState,
    showConnector: Boolean,
    alignEnd: Boolean,
    routeColor: Color,
    onClick: () -> Unit
) {
    val colors = NejmaTheme.colors
    val hasProgress = state != LessonMasteryState.NONE
    val isMastered = state == LessonMasteryState.MASTERED

    Column(modifier = Modifier.fillMaxWidth()) {
        if (showConnector) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                val startX = if (alignEnd) size.width * 0.25f else size.width * 0.75f
                val endX = if (alignEnd) size.width * 0.75f else size.width * 0.25f
                val path = Path().apply {
                    moveTo(startX, 0f)
                    cubicTo(startX, size.height * 0.6f, endX, size.height * 0.4f, endX, size.height)
                }
                drawPath(
                    path = path,
                    color = routeColor.copy(alpha = if (hasProgress) 0.85f else 0.35f),
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = if (!hasProgress) PathEffect.dashPathEffect(floatArrayOf(12f, 10f)) else null
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
        ) {
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(18.dp),
                color = when (state) {
                    LessonMasteryState.MASTERED -> routeColor.copy(alpha = 0.16f).compositeOver(colors.card)
                    LessonMasteryState.PRACTICED -> colors.accent.copy(alpha = 0.11f).compositeOver(colors.card)
                    LessonMasteryState.LEARNED -> colors.cobalt.copy(alpha = 0.08f).compositeOver(colors.card)
                    LessonMasteryState.NONE -> colors.card
                },
                border = BorderStroke(
                    width = if (colors.isHighContrast || isMastered) 1.5.dp else 1.dp,
                    color = if (hasProgress) routeColor else colors.borderSubtle
                ),
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .testTag("lesson_card_${lesson.id}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = when (state) {
                            LessonMasteryState.MASTERED -> routeColor
                            LessonMasteryState.PRACTICED -> colors.accent.copy(alpha = 0.25f).compositeOver(colors.card)
                            LessonMasteryState.LEARNED -> colors.cobalt.copy(alpha = 0.18f).compositeOver(colors.card)
                            LessonMasteryState.NONE -> colors.tileEmpty
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when (state) {
                                LessonMasteryState.MASTERED -> Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = stringResource(R.string.cd_state_mastered),
                                    tint = if (routeColor == colors.accent) colors.onAccent else colors.onCobalt,
                                    modifier = Modifier.size(19.dp)
                                )
                                LessonMasteryState.PRACTICED -> Icon(
                                    Icons.Outlined.EditNote,
                                    contentDescription = stringResource(R.string.cd_state_practiced),
                                    tint = colors.text,
                                    modifier = Modifier.size(20.dp)
                                )
                                LessonMasteryState.LEARNED -> Icon(
                                    Icons.Outlined.BookmarkAdded,
                                    contentDescription = stringResource(R.string.cd_state_learned),
                                    tint = colors.cobalt,
                                    modifier = Modifier.size(19.dp)
                                )
                                LessonMasteryState.NONE -> Text(
                                    text = lesson.order.toString(),
                                    style = TabularDigitStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(lesson.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.text)
                        Text(lesson.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        if (hasProgress) {
                            LessonStateBadge(state = state, modifier = Modifier.padding(top = 2.dp))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.background,
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Text(
                            text = lesson.techniqueTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
