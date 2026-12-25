package com.nejma.sudoku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.ViewQuilt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nejma.sudoku.R
import com.nejma.sudoku.viewmodel.NejmaUiState
import com.nejma.sudoku.engine.GameMode
import com.nejma.sudoku.ui.components.CourtyardHeroTile
import com.nejma.sudoku.ui.components.KhatamIcon
import com.nejma.sudoku.ui.theme.NejmaTheme
import com.nejma.sudoku.ui.theme.TabularDigitStyle

/**
 * Courtyard (home) tab: big zellige hero tile filling in with today's daily puzzle,
 * Continue action, Regular/Killer quick starts, and current streak.
 */
@Composable
fun CourtyardScreen(
    state: NejmaUiState,
    onOpenDailyCalendar: () -> Unit,
    onContinue: () -> Unit,
    onQuickStart: (GameMode) -> Unit,
    onSurpriseMe: () -> Unit,
    onOpenMyPuzzles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    val pct = (state.todayDailyProgress * 100).toInt()
    val dailyPuzzle = state.todayDailyPuzzle

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val extraTopPadding = (statusBarTop - 28.dp + 4.dp).coerceAtLeast(4.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = extraTopPadding, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row: Fraunces wordmark + streak badge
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
                    KhatamIcon(modifier = Modifier.size(28.dp), color = colors.accent, secondaryColor = colors.cobalt)
                    Column {
                        val titleStyle = MaterialTheme.typography.displaySmall
                        var titleFontSize by remember(titleStyle.fontSize) { mutableStateOf(titleStyle.fontSize) }
                        Text(
                            text = stringResource(R.string.app_name),
                            style = titleStyle.copy(fontSize = titleFontSize),
                            color = colors.text,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { result ->
                                if (result.didOverflowWidth && titleFontSize > 16.sp) {
                                    titleFontSize = (titleFontSize.value * 0.9f).coerceAtLeast(16f).sp
                                }
                            }
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }

                // Streak chip
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = stringResource(R.string.daily_streak_cd),
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${state.profile.currentStreak}",
                            style = TabularDigitStyle.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.text
                            )
                        )
                        Text(
                            text = pluralStringResource(R.plurals.streak_days, state.profile.currentStreak),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // Hero Zellige Tile representing today's daily puzzle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 120.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenDailyCalendar)
                    .testTag("daily_hero_tile"),
                contentAlignment = Alignment.Center
            ) {
                CourtyardHeroTile(
                    progress = state.todayDailyProgress,
                    isComplete = state.todayDailyCompleted,
                    tileStyle = state.settings.activeTileStyle,
                    reducedMotion = state.reducedMotion,
                    modifier = Modifier.fillMaxSize()
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.background.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val todayModeLabel = stringResource(
                                if (state.todayDailyMode == GameMode.KILLER) R.string.mode_killer else R.string.mode_regular
                            )
                            val todayDiffLabel = state.todayDailyDifficulty.displayName
                            Text(
                                text = when {
                                    state.todayDailyCompleted -> stringResource(R.string.today_label_done, todayModeLabel, todayDiffLabel)
                                    state.todayDailyRevealed -> stringResource(R.string.today_label_revealed, todayModeLabel, todayDiffLabel)
                                    pct > 0 -> stringResource(R.string.today_label_percent, todayModeLabel, todayDiffLabel, pct)
                                    else -> stringResource(R.string.today_label, todayModeLabel, todayDiffLabel)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.text
                            )
                            Text(
                                text = state.todayDateKey,
                                style = TabularDigitStyle.copy(fontSize = 11.sp, color = colors.textSecondary)
                            )
                        }
                    }
                }
            }

            // Continue primary button
            val saved = state.savedContinueGame?.takeIf { !it.isCompleted }
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("continue_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                when {
                                    saved != null -> R.string.continue_game
                                    state.todayDailyCompleted -> R.string.replay_daily
                                    else -> R.string.begin_today_tile
                                }
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onAccent
                        )
                        Text(
                            text = if (saved != null) {
                                stringResource(
                                    R.string.continue_subtitle,
                                    stringResource(if (saved.puzzle.mode == GameMode.KILLER) R.string.mode_killer else R.string.mode_regular),
                                    saved.puzzle.levelLabel,
                                    if (saved.puzzle.isUnrated) saved.puzzle.levelLabel else saved.puzzle.difficulty.hardestTechniqueLabel,
                                    (saved.progressFraction * 100).toInt()
                                )
                            } else {
                                dailyPuzzle?.let {
                                    stringResource(R.string.daily_subtitle, it.difficulty.displayName, it.difficulty.hardestTechniqueLabel)
                                } ?: stringResource(R.string.seeded_from_today)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onAccent.copy(alpha = 0.86f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Quick starts: Regular & Killer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickStartCard(
                    title = stringResource(R.string.mode_regular),
                    subtitle = stringResource(R.string.quick_regular_subtitle),
                    icon = Icons.Outlined.GridOn,
                    accentTint = colors.cobalt,
                    tag = "quick_start_regular",
                    onClick = { onQuickStart(GameMode.REGULAR) },
                    modifier = Modifier.weight(1f)
                )
                QuickStartCard(
                    title = stringResource(R.string.mode_killer),
                    subtitle = stringResource(R.string.quick_killer_subtitle),
                    icon = Icons.Outlined.ViewQuilt,
                    accentTint = colors.accent,
                    tag = "quick_start_killer",
                    onClick = { onQuickStart(GameMode.KILLER) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Surprise me + My Puzzles row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onSurpriseMe,
                    shape = RoundedCornerShape(16.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("surprise_me_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Shuffle,
                            contentDescription = stringResource(R.string.surprise_me_title),
                            tint = colors.cobalt,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(stringResource(R.string.surprise_me_title), style = MaterialTheme.typography.labelLarge, color = colors.text)
                            Text(stringResource(R.string.surprise_me_subtitle), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                    }
                }

                Surface(
                    onClick = onOpenMyPuzzles,
                    shape = RoundedCornerShape(16.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("my_puzzles_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.FolderOpen,
                            contentDescription = stringResource(R.string.my_puzzles_title),
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(stringResource(R.string.my_puzzles_title), style = MaterialTheme.typography.labelLarge, color = colors.text)
                            Text(
                                stringResource(R.string.my_puzzles_count, state.myPuzzles.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Quiet craftsman summary strip
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MiniStat("${state.profile.points}", stringResource(R.string.stat_points))
                        MiniStat("${state.profile.totalSolved}", stringResource(R.string.stat_solved))
                        MiniStat("${state.profile.bestStreak}", stringResource(R.string.stat_best_streak))
                    }
                    val dailyPct = state.todayDailyProgress
                    if (dailyPct in 0.01f..0.99f) {
                        LinearProgressIndicator(
                            progress = { dailyPct },
                            color = colors.cobalt,
                            trackColor = colors.tileEmpty,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStartCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentTint: androidx.compose.ui.graphics.Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = modifier
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentTint.copy(alpha = 0.16f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = accentTint, modifier = Modifier.size(22.dp))
                }
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.text)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun MiniStat(value: String, label: String) {
    val colors = NejmaTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = TabularDigitStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.text)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
    }
}
