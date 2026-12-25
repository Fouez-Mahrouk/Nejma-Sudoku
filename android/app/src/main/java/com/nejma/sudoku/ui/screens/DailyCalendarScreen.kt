package com.nejma.sudoku.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nejma.sudoku.R
import com.nejma.sudoku.engine.Difficulty
import com.nejma.sudoku.engine.PuzzleGenerator
import com.nejma.sudoku.engine.SeededRandom
import com.nejma.sudoku.ui.components.DifficultyDotMeter
import com.nejma.sudoku.ui.components.MosaicWallBackground
import com.nejma.sudoku.ui.theme.NejmaTheme
import com.nejma.sudoku.ui.theme.TabularDigitStyle

private const val CALENDAR_START_YEAR = 2026
private const val CALENDAR_START_MONTH = 12
private const val CALENDAR_START_DAY = 1
private const val CALENDAR_START_DATE_KEY = "2026-12-01"

private val WEEKDAY_SHORT_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val WEEKDAY_FULL_LABELS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
private val WEEKDAY_SCHEDULE = listOf(
    Difficulty.EASY,      // Monday: Gentle
    Difficulty.MEDIUM,    // Tuesday: Crafted
    Difficulty.HARD,      // Wednesday: Intricate
    Difficulty.EXPERT,    // Thursday: Masterful
    Difficulty.LEGENDARY, // Friday: Legendary
    Difficulty.EXPERT,    // Saturday: Masterful
    Difficulty.HARD       // Sunday: Intricate
)

private val MONTH_NAMES = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

/**
 * Daily puzzle calendar opened from the big hero tile on the Courtyard screen.
 * Spans from 1 December 2026 through today (future days locked). Regular mode only.
 */
@Composable
fun DailyCalendarScreen(
    todayDateKey: String,
    solvedDateKeys: Set<String>,
    inProgressDateKeys: Set<String>,
    showMosaicBackground: Boolean = true,
    onBack: () -> Unit,
    onSelectDate: (String) -> Unit
) {
    val colors = NejmaTheme.colors
    BackHandler(onBack = onBack)

    val (todayYear, todayMonth, todayDay) = remember(todayDateKey) {
        val parts = todayDateKey.split("-")
        Triple(
            parts.getOrNull(0)?.toIntOrNull() ?: CALENDAR_START_YEAR,
            parts.getOrNull(1)?.toIntOrNull() ?: CALENDAR_START_MONTH,
            parts.getOrNull(2)?.toIntOrNull() ?: CALENDAR_START_DAY
        )
    }

    val startMonthIndex = CALENDAR_START_YEAR * 12 + (CALENDAR_START_MONTH - 1)
    val todayMonthIndex = todayYear * 12 + (todayMonth - 1)
    val maxMonthIndex = maxOf(startMonthIndex, todayMonthIndex)

    var displayedMonthIndex by rememberSaveable(maxMonthIndex) {
        mutableIntStateOf(maxMonthIndex)
    }

    val displayYear = displayedMonthIndex / 12
    val displayMonth = (displayedMonthIndex % 12) + 1
    val daysInDisplayMonth = remember(displayYear, displayMonth) {
        daysInMonth(displayYear, displayMonth)
    }
    val leadingBlanks = remember(displayYear, displayMonth) {
        val epochDay = PuzzleGenerator.epochDayFromDate(displayYear, displayMonth, 1)
        (((epochDay + 3L) % 7L) + 7L).toInt() % 7 // 0 = Monday .. 6 = Sunday
    }

    val totalAvailableDays = remember(todayYear, todayMonth, todayDay) {
        val startEpoch = PuzzleGenerator.epochDayFromDate(CALENDAR_START_YEAR, CALENDAR_START_MONTH, CALENDAR_START_DAY)
        val todayEpoch = PuzzleGenerator.epochDayFromDate(todayYear, todayMonth, todayDay)
        if (todayEpoch < startEpoch) 0 else (todayEpoch - startEpoch + 1L).toInt()
    }
    val totalSolvedInRange = remember(solvedDateKeys, todayDateKey) {
        solvedDateKeys.count { it >= CALENDAR_START_DATE_KEY && it <= todayDateKey }
    }

    val canGoPrev = displayedMonthIndex > startMonthIndex
    val canGoNext = displayedMonthIndex < maxMonthIndex

    Box(modifier = Modifier.fillMaxSize()) {
        MosaicWallBackground(enabled = showMosaicBackground)
        Scaffold(
            containerColor = Color.Transparent,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("daily_calendar_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back_courtyard),
                                    tint = colors.text
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.daily_calendar_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colors.text
                                )
                                Text(
                                    text = stringResource(
                                        R.string.daily_calendar_subtitle,
                                        totalSolvedInRange,
                                        totalAvailableDays
                                    ),
                                    style = TabularDigitStyle.copy(fontSize = 12.sp, color = colors.textSecondary)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.cobalt.copy(alpha = 0.14f).compositeOver(colors.card),
                            border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = stringResource(R.string.daily_calendar_regular_badge),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.cobalt,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Month navigation + Calendar grid
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.card,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = { if (canGoPrev) displayedMonthIndex-- },
                                    enabled = canGoPrev,
                                    modifier = Modifier.testTag("calendar_prev_month")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = stringResource(R.string.cd_prev_month),
                                        tint = if (canGoPrev) colors.text else colors.textSecondary.copy(alpha = 0.35f)
                                    )
                                }
                                Text(
                                    text = "${MONTH_NAMES[displayMonth - 1]} $displayYear",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.text
                                )
                                IconButton(
                                    onClick = { if (canGoNext) displayedMonthIndex++ },
                                    enabled = canGoNext,
                                    modifier = Modifier.testTag("calendar_next_month")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.cd_next_month),
                                        tint = if (canGoNext) colors.text else colors.textSecondary.copy(alpha = 0.35f)
                                    )
                                }
                            }

                            // Weekday headers (Monday first)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                WEEKDAY_SHORT_LABELS.forEach { label ->
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Calendar rows
                            val totalCells = leadingBlanks + daysInDisplayMonth
                            val rowCount = (totalCells + 6) / 7
                            for (row in 0 until rowCount) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (col in 0 until 7) {
                                        val cellIdx = row * 7 + col
                                        val day = cellIdx - leadingBlanks + 1
                                        if (day < 1 || day > daysInDisplayMonth) {
                                            Spacer(modifier = Modifier.weight(1f).height(52.dp))
                                        } else {
                                            val dateKey = SeededRandom.dateKey(displayYear, displayMonth, day)
                                            val diff = PuzzleGenerator.dailyDifficultyForDate(displayYear, displayMonth, day)
                                            val isLocked = dateKey < CALENDAR_START_DATE_KEY || dateKey > todayDateKey
                                            val isSolved = !isLocked && dateKey in solvedDateKeys
                                            val isInProgress = !isLocked && !isSolved && dateKey in inProgressDateKeys
                                            val isToday = dateKey == todayDateKey

                                            val stateLabel = stringResource(
                                                when {
                                                    isLocked -> R.string.daily_calendar_locked
                                                    isSolved -> R.string.daily_calendar_solved
                                                    isInProgress -> R.string.daily_calendar_in_progress
                                                    else -> R.string.daily_calendar_playable
                                                }
                                            )
                                            val cd = stringResource(
                                                R.string.cd_daily_day_state,
                                                "${MONTH_NAMES[displayMonth - 1]} $day, $displayYear",
                                                diff.displayName,
                                                stateLabel
                                            )

                                            CalendarDayCell(
                                                day = day,
                                                isLocked = isLocked,
                                                isSolved = isSolved,
                                                isInProgress = isInProgress,
                                                isToday = isToday,
                                                dateKey = dateKey,
                                                contentDesc = cd,
                                                onClick = { onSelectDate(dateKey) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            // Compact status legend
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LegendItem(
                                    label = stringResource(R.string.daily_calendar_solved),
                                    indicator = {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                )
                                LegendItem(
                                    label = stringResource(R.string.daily_calendar_in_progress),
                                    indicator = {
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.cobalt,
                                            modifier = Modifier.size(8.dp)
                                        ) {}
                                    }
                                )
                                LegendItem(
                                    label = stringResource(R.string.daily_calendar_locked),
                                    indicator = {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // Weekday schedule card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.card,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.daily_calendar_schedule_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.text
                            )
                            WEEKDAY_FULL_LABELS.forEachIndexed { idx, dayName ->
                                val diff = WEEKDAY_SCHEDULE[idx]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = dayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = diff.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.text
                                        )
                                        DifficultyDotMeter(
                                            rankOrder = diff.rankOrder,
                                            dotSize = 4.5.dp,
                                            spacing = 2.dp,
                                            filledColor = colors.accent,
                                            emptyColor = colors.textSecondary.copy(alpha = 0.4f)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = stringResource(R.string.daily_calendar_note),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: Int,
    isLocked: Boolean,
    isSolved: Boolean,
    isInProgress: Boolean,
    isToday: Boolean,
    dateKey: String,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    val bgColor = when {
        isLocked -> colors.tileEmpty.copy(alpha = 0.55f).compositeOver(colors.card)
        isSolved -> colors.accent.copy(alpha = 0.18f).compositeOver(colors.card)
        isInProgress -> colors.cobalt.copy(alpha = 0.14f).compositeOver(colors.card)
        else -> colors.background
    }
    val borderColor = when {
        isToday -> colors.accent
        isSolved -> colors.accent.copy(alpha = 0.65f)
        isInProgress -> colors.cobalt
        isLocked -> Color.Transparent
        else -> colors.borderSubtle
    }
    val borderWidth = if (isToday) 2.dp else 1.dp

    Surface(
        onClick = onClick,
        enabled = !isLocked,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = if (borderColor != Color.Transparent) BorderStroke(borderWidth, borderColor) else null,
        modifier = modifier
            .heightIn(min = 52.dp)
            .testTag("calendar_day_$dateKey")
            .semantics { contentDescription = contentDesc }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
        ) {
            Text(
                text = day.toString(),
                style = TabularDigitStyle.copy(
                    fontSize = 14.sp,
                    fontWeight = if (isToday || isSolved) FontWeight.Bold else FontWeight.Medium,
                    color = if (isLocked) colors.textSecondary.copy(alpha = 0.5f) else colors.text
                )
            )
            when {
                isLocked -> Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = colors.textSecondary.copy(alpha = 0.45f),
                    modifier = Modifier.size(12.dp)
                )
                isSolved -> Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(13.dp)
                )
                isInProgress -> Surface(
                    shape = CircleShape,
                    color = colors.cobalt,
                    modifier = Modifier.size(6.dp)
                ) {}
                else -> Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LegendItem(
    label: String,
    indicator: @Composable () -> Unit
) {
    val colors = NejmaTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        indicator()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary
        )
    }
}

private fun daysInMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
    else -> 30
}
