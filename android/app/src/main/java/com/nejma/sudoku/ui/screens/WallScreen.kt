package com.nejma.sudoku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.nejma.sudoku.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nejma.sudoku.R
import com.nejma.sudoku.data.AchievementDef
import com.nejma.sudoku.data.NejmaAchievements
import com.nejma.sudoku.data.NejmaProfile
import com.nejma.sudoku.data.NejmaProgressionConstants
import com.nejma.sudoku.ui.components.ALGERIAN_WALL_PLACES
import com.nejma.sudoku.ui.components.AlgerianWallTileCanvas
import com.nejma.sudoku.ui.components.KhatamIcon
import com.nejma.sudoku.ui.components.TileStyleId
import com.nejma.sudoku.ui.components.prewarmWallTileBitmaps
import com.nejma.sudoku.ui.components.prewarmWallTileGeometryCache
import com.nejma.sudoku.ui.theme.NejmaTheme
import com.nejma.sudoku.ui.theme.TabularDigitStyle
import com.nejma.sudoku.ui.theme.ThemePrizeId
import com.nejma.sudoku.viewmodel.NejmaUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class WallGridRow(val rowIndex: Int, val indices: List<Int>)
private data class AchievementPairRow(val rowIndex: Int, val items: List<AchievementDef>)
private data class AchievementProgressSnapshot(
    val cur: Int,
    val fraction: Float
)

private val WALL_GRID_COLS: Int = NejmaProgressionConstants.WALL_GRID_COLUMNS
private val WALL_GRID_ROWS: List<WallGridRow> =
    ALGERIAN_WALL_PLACES.indices.toList().chunked(WALL_GRID_COLS).mapIndexed { idx, list ->
        WallGridRow(rowIndex = idx, indices = list)
    }
private val ACHIEVEMENT_ROWS: List<AchievementPairRow> =
    NejmaAchievements.ALL.chunked(2).mapIndexed { idx, list ->
        AchievementPairRow(rowIndex = idx, items = list)
    }

private fun computeAchievementProgressMap(profile: NejmaProfile): Map<String, AchievementProgressSnapshot> {
    val map = HashMap<String, AchievementProgressSnapshot>(NejmaAchievements.ALL.size)
    for (badge in NejmaAchievements.ALL) {
        val cur = badge.progressOf(profile).coerceAtMost(badge.target)
        val frac = (cur.toFloat() / badge.target.coerceAtLeast(1)).coerceIn(0f, 1f)
        map[badge.id] = AchievementProgressSnapshot(cur = cur, fraction = frac)
    }
    return map
}

private fun Modifier.wallCardTopBorder(
    fill: Color,
    border: Color
): Modifier = drawBehind {
    val r = 22.dp.toPx()
    val strokeW = 1.dp.toPx()
    val half = strokeW * 0.5f
    val fillPath = Path().apply {
        moveTo(0f, size.height + 1f)
        lineTo(0f, r)
        arcTo(Rect(0f, 0f, r * 2f, r * 2f), 180f, 90f, false)
        lineTo(size.width - r, 0f)
        arcTo(Rect(size.width - r * 2f, 0f, size.width, r * 2f), 270f, 90f, false)
        lineTo(size.width, size.height + 1f)
        close()
    }
    drawPath(fillPath, color = fill)
    val strokePath = Path().apply {
        moveTo(half, size.height)
        lineTo(half, r)
        arcTo(Rect(half, half, r * 2f - half, r * 2f - half), 180f, 90f, false)
        lineTo(size.width - r, half)
        arcTo(Rect(size.width - r * 2f + half, half, size.width - half, r * 2f - half), 270f, 90f, false)
        lineTo(size.width - half, size.height)
    }
    drawPath(strokePath, color = border, style = Stroke(width = strokeW))
}

private fun Modifier.wallCardSideBorder(
    fill: Color,
    border: Color
): Modifier = drawBehind {
    val strokeW = 1.dp.toPx()
    val half = strokeW * 0.5f
    drawRect(
        color = fill,
        topLeft = Offset(0f, -1f),
        size = Size(size.width, size.height + 2f)
    )
    drawLine(
        color = border,
        start = Offset(half, -1f),
        end = Offset(half, size.height + 1f),
        strokeWidth = strokeW
    )
    drawLine(
        color = border,
        start = Offset(size.width - half, -1f),
        end = Offset(size.width - half, size.height + 1f),
        strokeWidth = strokeW
    )
}

private fun Modifier.wallCardBottomBorder(
    fill: Color,
    border: Color
): Modifier = drawBehind {
    val r = 22.dp.toPx()
    val strokeW = 1.dp.toPx()
    val half = strokeW * 0.5f
    val fillPath = Path().apply {
        moveTo(0f, -1f)
        lineTo(0f, size.height - r)
        arcTo(Rect(0f, size.height - r * 2f, r * 2f, size.height), 180f, -90f, false)
        lineTo(size.width - r, size.height)
        arcTo(Rect(size.width - r * 2f, size.height - r * 2f, size.width, size.height), 90f, -90f, false)
        lineTo(size.width, -1f)
        close()
    }
    drawPath(fillPath, color = fill)
    val strokePath = Path().apply {
        moveTo(half, 0f)
        lineTo(half, size.height - r)
        arcTo(Rect(half, size.height - r * 2f + half, r * 2f - half, size.height - half), 180f, -90f, false)
        lineTo(size.width - r, size.height - half)
        arcTo(Rect(size.width - r * 2f + half, size.height - r * 2f + half, size.width - half, size.height - half), 90f, -90f, false)
        lineTo(size.width - half, 0f)
    }
    drawPath(strokePath, color = border, style = Stroke(width = strokeW))
}

/**
 * Wall tab: lazy-rendered mosaic panel with 100 ancient city tiles unlocked by lifetime points,
 * unlockable prizes (themes & tile styles), and lazy achievement badges grid.
 */
@Composable
fun WallScreen(
    state: NejmaUiState,
    onPlayWallDate: (String) -> Unit,
    onSelectThemePrize: (ThemePrizeId) -> Unit,
    onSelectTileStyle: (TileStyleId) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    val profile = state.profile
    val density = LocalDensity.current

    val rank = remember(profile.lifetimePoints) {
        NejmaProgressionConstants.rankForLifetimePoints(profile.lifetimePoints)
    }
    val nextTile = remember(profile.lifetimePoints, profile.unlockedWallTileCount) {
        NejmaProgressionConstants.wallNextTileProgress(
            lifetimePoints = profile.lifetimePoints,
            storedUnlockedCount = profile.unlockedWallTileCount
        )
    }

    var achievementProgress by remember {
        mutableStateOf<Map<String, AchievementProgressSnapshot>>(emptyMap())
    }
    LaunchedEffect(profile) {
        achievementProgress = withContext(Dispatchers.Default) {
            computeAchievementProgressMap(profile)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val contentMaxW = minOf(maxWidth - 40.dp, 520.dp).coerceAtLeast(160.dp)
        val estimatedTilePx = with(density) {
            ((contentMaxW - 24.dp - 28.dp) / WALL_GRID_COLS.toFloat()).toPx().toInt().coerceAtLeast(1)
        }
        val previewTilePx = with(density) { 44.dp.toPx().toInt().coerceAtLeast(1) }

        LaunchedEffect(estimatedTilePx, previewTilePx, nextTile.unlockedCount, state.settings.activeTileStyle) {
            withContext(Dispatchers.Default) {
                prewarmWallTileGeometryCache(estimatedTilePx, estimatedTilePx)
                prewarmWallTileGeometryCache(previewTilePx, previewTilePx)
                val warmCount = minOf(nextTile.unlockedCount, 25)
                if (warmCount > 0) {
                    prewarmWallTileBitmaps(
                        widthPx = estimatedTilePx,
                        heightPx = estimatedTilePx,
                        density = density,
                        tileStyle = state.settings.activeTileStyle,
                        variantIndices = 0 until warmCount
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = 28.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            item(key = "wall_header", contentType = "wall_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(stringResource(R.string.wall_title), style = MaterialTheme.typography.displaySmall, color = colors.text)
                        Text(
                            stringResource(R.string.wall_rank_format, rank.title, profile.lifetimePoints),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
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
                            KhatamIcon(modifier = Modifier.size(16.dp), color = colors.accent, secondaryColor = null)
                            Text(
                                text = stringResource(R.string.pts_value, profile.points),
                                style = TabularDigitStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // 100-tile Ancient Cities card top cap
            item(key = "wall_grid_header", contentType = "wall_grid_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .wallCardTopBorder(fill = colors.card, border = colors.borderSubtle)
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.wall_mosaic_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.text,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.wall_glazed_count, nextTile.unlockedCount, ALGERIAN_WALL_PLACES.size),
                        style = TabularDigitStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.cobalt)
                    )
                }
            }

            // Lazy rows: only visible 5-tile rows are composed, laid out, and drawn
            items(
                items = WALL_GRID_ROWS,
                key = { "wall_row_${it.rowIndex}" },
                contentType = { "wall_row" }
            ) { rowData ->
                val isLastRow = rowData.rowIndex == WALL_GRID_ROWS.lastIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .wallCardSideBorder(fill = colors.card, border = colors.borderSubtle)
                        .padding(
                            start = 12.dp,
                            end = 12.dp,
                            bottom = if (isLastRow) 12.dp else 10.dp
                        ),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    rowData.indices.forEach { variantIdx ->
                        val isUnlocked = variantIdx < nextTile.unlockedCount
                        val placeName = ALGERIAN_WALL_PLACES[variantIdx]
                        val tileDesc = if (isUnlocked) {
                            stringResource(R.string.cd_wall_tile_solved, placeName)
                        } else {
                            stringResource(R.string.cd_wall_tile_empty)
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .semantics { contentDescription = tileDesc }
                                .testTag("wall_tile_$variantIdx"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                AlgerianWallTileCanvas(
                                    variantIndex = variantIdx,
                                    solved = isUnlocked,
                                    isToday = false,
                                    tileStyle = state.settings.activeTileStyle,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Text(
                                text = if (isUnlocked) placeName else "?",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = if (isUnlocked) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isUnlocked) colors.text else colors.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp)
                            )
                        }
                    }
                    repeat(WALL_GRID_COLS - rowData.indices.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Ancient Cities card bottom cap: next-tile progress bar
            item(key = "wall_grid_footer", contentType = "wall_grid_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .wallCardBottomBorder(fill = colors.card, border = colors.borderSubtle)
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { nextTile.fraction },
                        color = colors.accent,
                        trackColor = colors.tileEmpty,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .testTag("wall_next_tile_progress")
                    )
                    Text(
                        text = if (nextTile.nextTileName != null) {
                            stringResource(
                                R.string.wall_next_tile_progress,
                                nextTile.nextTileName,
                                nextTile.pointsNeeded
                            )
                        } else {
                            stringResource(R.string.wall_all_tiles_unlocked, nextTile.totalCount)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // Unlockable Prizes: Themes
            item(key = "wall_themes", contentType = "wall_themes") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.wall_themes_title), style = MaterialTheme.typography.titleLarge, color = colors.text)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        items(ThemePrizeId.entries, key = { it.name }) { prize ->
                            val owned = prize in profile.unlockedThemeIds
                            val equipped = state.settings.activePrizeTheme == prize
                            Surface(
                                onClick = { onSelectThemePrize(prize) },
                                shape = RoundedCornerShape(16.dp),
                                color = colors.card,
                                border = BorderStroke(
                                    width = if (equipped) 2.dp else 1.dp,
                                    color = if (equipped) colors.accent else colors.borderSubtle
                                ),
                                modifier = Modifier.widthIn(min = 136.dp).testTag("prize_theme_${prize.name}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(if (colors.isDark) prize.darkAccent else prize.lightAccent))
                                        Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(if (colors.isDark) prize.darkCobalt else prize.lightCobalt))
                                    }
                                    Text(prize.title, style = MaterialTheme.typography.labelLarge, color = colors.text)
                                    Text(
                                        text = when {
                                            equipped -> stringResource(R.string.prize_equipped)
                                            owned -> stringResource(R.string.prize_owned)
                                            else -> stringResource(R.string.pts_value, prize.cost)
                                        },
                                        style = TabularDigitStyle.copy(fontSize = 12.sp, color = if (equipped) colors.cobalt else colors.textSecondary)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // Unlockable Prizes: Tile Styles
            item(key = "wall_tile_styles", contentType = "wall_tile_styles") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.wall_tile_styles_title), style = MaterialTheme.typography.titleLarge, color = colors.text)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TileStyleId.entries.forEach { style ->
                            val owned = style in profile.unlockedTileStyleIds
                            val equipped = state.settings.activeTileStyle == style
                            Surface(
                                onClick = { onSelectTileStyle(style) },
                                shape = RoundedCornerShape(16.dp),
                                color = colors.card,
                                border = BorderStroke(
                                    width = if (equipped) 2.dp else 1.dp,
                                    color = if (equipped) colors.cobalt else colors.borderSubtle
                                ),
                                modifier = Modifier.weight(1f).testTag("prize_style_${style.name}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AlgerianWallTileCanvas(
                                        variantIndex = style.ordinal,
                                        solved = true,
                                        isToday = false,
                                        tileStyle = style,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(style.title, style = MaterialTheme.typography.labelMedium, color = colors.text, textAlign = TextAlign.Center)
                                    Text(
                                        text = when {
                                            equipped -> stringResource(R.string.prize_active)
                                            owned -> stringResource(R.string.prize_use)
                                            else -> stringResource(R.string.pts_value, style.cost)
                                        },
                                        style = TabularDigitStyle.copy(fontSize = 11.sp, color = colors.textSecondary)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // Achievements section header
            item(key = "wall_achievements_header", contentType = "wall_achievements_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.wall_achievements_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.text,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${profile.unlockedAchievementIds.size}/${NejmaAchievements.ALL.size}",
                        style = TabularDigitStyle.copy(fontSize = 13.sp, color = colors.textSecondary)
                    )
                }
            }

            // Lazy achievement rows (2 columns per row)
            items(
                items = ACHIEVEMENT_ROWS,
                key = { "ach_row_${it.rowIndex}" },
                contentType = { "ach_row" }
            ) { pairRow ->
                val isLast = pairRow.rowIndex == ACHIEVEMENT_ROWS.lastIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .padding(bottom = if (isLast) 0.dp else 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pairRow.items.forEach { badge ->
                        val unlocked = badge.id in profile.unlockedAchievementIds
                        val isMaskedHidden = badge.hidden && !unlocked
                        val snap = achievementProgress[badge.id]
                        val cur = snap?.cur ?: 0
                        val frac = snap?.fraction ?: 0f

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (unlocked) colors.cobalt.copy(alpha = 0.12f) else colors.card,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (unlocked) colors.cobalt.copy(alpha = 0.5f) else colors.borderSubtle
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isMaskedHidden) Icons.Outlined.Lock else Icons.Outlined.Star,
                                        contentDescription = null,
                                        tint = if (unlocked) colors.accent else colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (badge.tier != null && !isMaskedHidden) {
                                            "${badge.tier.label} · ${stringResource(R.string.pts_plus, badge.rewardPoints)}"
                                        } else {
                                            stringResource(R.string.pts_plus, badge.rewardPoints)
                                        },
                                        style = TabularDigitStyle.copy(fontSize = 11.sp, color = colors.textSecondary)
                                    )
                                }
                                Text(
                                    text = if (isMaskedHidden) stringResource(R.string.hidden_tile_title) else badge.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.text
                                )
                                Text(
                                    text = if (isMaskedHidden) stringResource(R.string.hidden_tile_desc) else badge.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                                if (!isMaskedHidden) {
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        color = if (unlocked) colors.accent else colors.cobalt,
                                        trackColor = colors.tileEmpty,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                    Text(
                                        text = "$cur / ${badge.target}",
                                        style = TabularDigitStyle.copy(fontSize = 10.sp, color = colors.textSecondary)
                                    )
                                }
                            }
                        }
                    }
                    if (pairRow.items.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
