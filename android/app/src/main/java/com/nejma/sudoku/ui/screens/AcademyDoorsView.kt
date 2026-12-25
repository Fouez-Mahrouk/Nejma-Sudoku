package com.nejma.sudoku.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nejma.sudoku.R
import com.nejma.sudoku.ui.components.buildKhatamStarPath
import com.nejma.sudoku.ui.components.drawKhatamStar
import com.nejma.sudoku.ui.theme.FigtreeFontFamily
import com.nejma.sudoku.ui.theme.FrauncesFontFamily
import com.nejma.sudoku.ui.theme.NejmaTheme
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

/** Tracks exposed by the two-door Academy entrance. */
enum class AcademyTrack {
    REGULAR,
    KILLER
}

/**
 * Academy entrance displaying two stacked Algerian doors (Regular on top, Killer below),
 * with title (Fraunces 22sp) and mastered count above each door.
 * Each door is 220dp wide and up to 270dp tall, scaled proportionally so both fit without scrolling.
 * Drawn entirely with Compose Canvas; tapping a door plays a single 250ms outward leaf animation
 * before opening that track.
 */
@Composable
fun AcademyDoorsView(
    regularMastered: Int,
    regularTotal: Int,
    killerMastered: Int,
    killerTotal: Int,
    lastUsedTrack: AcademyTrack?,
    reducedMotion: Boolean,
    onOpenTrack: (AcademyTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    val scope = rememberCoroutineScope()
    val regularOpen = remember { Animatable(0f) }
    val killerOpen = remember { Animatable(0f) }
    var isOpening by remember { mutableStateOf(false) }

    fun triggerOpen(track: AcademyTrack) {
        if (isOpening) return
        isOpening = true
        val anim = if (track == AcademyTrack.REGULAR) regularOpen else killerOpen
        scope.launch {
            if (!reducedMotion) {
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                )
            }
            onOpenTrack(track)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val gapBetweenDoors = 16.dp
        val labelAndPaddingPerDoor = 58.dp
        val availableForDoors = maxHeight - gapBetweenDoors - labelAndPaddingPerDoor * 2
        val targetDoorHeight = (availableForDoors / 2f).coerceIn(100.dp, 270.dp)
        val heightScale = (targetDoorHeight / 270.dp).coerceIn(0.4f, 1f)
        val doorWidth = minOf(220.dp * heightScale, maxWidth)
        val doorHeight = targetDoorHeight

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(gapBetweenDoors, Alignment.CenterVertically)
        ) {
            AcademyDoorItem(
                label = stringResource(R.string.mode_regular),
                mastered = regularMastered,
                total = regularTotal,
                doorColor = colors.accent,
                doorWidth = doorWidth,
                doorHeight = doorHeight,
                isLastUsed = lastUsedTrack == AcademyTrack.REGULAR,
                openProgress = regularOpen.value,
                testTag = "academy_door_regular",
                onClick = { triggerOpen(AcademyTrack.REGULAR) }
            )
            AcademyDoorItem(
                label = stringResource(R.string.mode_killer),
                mastered = killerMastered,
                total = killerTotal,
                doorColor = colors.cobalt,
                doorWidth = doorWidth,
                doorHeight = doorHeight,
                isLastUsed = lastUsedTrack == AcademyTrack.KILLER,
                openProgress = killerOpen.value,
                testTag = "academy_door_killer",
                onClick = { triggerOpen(AcademyTrack.KILLER) }
            )
        }
    }
}

@Composable
private fun AcademyDoorItem(
    label: String,
    mastered: Int,
    total: Int,
    doorColor: Color,
    doorWidth: Dp,
    doorHeight: Dp,
    isLastUsed: Boolean,
    openProgress: Float,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val cdText = if (isLastUsed) {
        stringResource(R.string.cd_academy_door_last_used, label, mastered, total)
    } else {
        stringResource(R.string.cd_academy_door, label, mastered, total)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = doorColor),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = cdText }
            .testTag(testTag)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontFamily = FrauncesFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 26.sp,
            color = colors.text,
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = stringResource(R.string.academy_mastered_count, mastered, total),
            fontFamily = FigtreeFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .width(doorWidth)
                .height(doorHeight)
        ) {
            drawAlgerianDoor(
                doorColor = doorColor,
                backingColor = colors.card,
                interiorColor = colors.background,
                isHighContrast = colors.isHighContrast,
                isLastUsed = isLastUsed,
                openProgress = openProgress
            )
        }
    }
}

/**
 * Draws a mostly rectangular Algerian double door with:
 * 1. Pointed horseshoe arch confined to the top 20%, straight vertical sides (80%), flat threshold
 * 2. 8dp frame inlaid with evenly spaced 8dp eight-pointed stars along arch and sides
 * 3. Two door leaves split by a 1dp vertical line
 * 4. 4dp brass-style studs in two columns per leaf, 24dp apart
 * 5. 96dp centre medallion (closed 16-vertex path, inner radius = 0.765 * outer radius, 2dp outline)
 *    with a second half-size (48dp) star inside
 * 6. Last-used outer outline & 250ms outward swing animation
 */
private fun DrawScope.drawAlgerianDoor(
    doorColor: Color,
    backingColor: Color,
    interiorColor: Color,
    isHighContrast: Boolean,
    isLastUsed: Boolean,
    openProgress: Float
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val frameW = 8.dp.toPx()
    val outerPad = 4.dp.toPx()
    val lineStroke = if (isHighContrast) 2.dp.toPx() else 1.5.dp.toPx()
    val splitStroke = 1.dp.toPx()
    val lastUsedGap = 2.5.dp.toPx()
    val lastUsedStroke = if (isHighContrast) 2.5.dp.toPx() else 2.dp.toPx()

    val cx = w / 2f
    val maxHalfW = (w / 2f - outerPad - frameW).coerceAtLeast(10f)
    val jambHalfW = maxHalfW * 0.90f
    val apexY = outerPad + frameW
    val bottomY = (h - outerPad - frameW).coerceAtLeast(apexY + 20f)
    // Horseshoe arch occupies only the top 20% of the door opening
    val archHeight = (bottomY - apexY) * 0.20f
    val centerY = apexY + archHeight * 0.62f
    val springY = apexY + archHeight

    val innerPath = buildHorseshoeArchPath(
        cx = cx,
        maxHalfW = maxHalfW,
        jambHalfW = jambHalfW,
        apexY = apexY,
        centerY = centerY,
        springY = springY,
        bottomY = bottomY,
        closeBottom = true
    )
    val outerPath = buildHorseshoeArchPath(
        cx = cx,
        maxHalfW = maxHalfW + frameW,
        jambHalfW = jambHalfW + frameW,
        apexY = apexY - frameW,
        centerY = centerY,
        springY = springY + frameW * 0.25f,
        bottomY = bottomY + frameW,
        closeBottom = true
    )
    val midStarPath = buildHorseshoeArchPath(
        cx = cx,
        maxHalfW = maxHalfW + frameW * 0.5f,
        jambHalfW = jambHalfW + frameW * 0.5f,
        apexY = apexY - frameW * 0.5f,
        centerY = centerY,
        springY = springY + frameW * 0.12f,
        bottomY = bottomY + frameW * 0.15f,
        closeBottom = false
    )

    // Last-used door outer outline wrapping outside the 8dp frame
    if (isLastUsed) {
        val indicatorPath = buildHorseshoeArchPath(
            cx = cx,
            maxHalfW = maxHalfW + frameW + lastUsedGap,
            jambHalfW = jambHalfW + frameW + lastUsedGap,
            apexY = apexY - frameW - lastUsedGap,
            centerY = centerY,
            springY = springY + frameW * 0.25f + lastUsedGap * 0.25f,
            bottomY = bottomY + frameW + lastUsedGap,
            closeBottom = true
        )
        drawPath(
            path = indicatorPath,
            color = doorColor,
            style = Stroke(width = lastUsedStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Solid theme-aware backing behind the door frame and leaves so mosaic lines stay clean
    drawPath(path = outerPath, color = backingColor)

    // Door interior revealed behind the leaves as they swing outward
    val fillTint = doorColor.copy(alpha = 0.12f)
    drawPath(path = innerPath, color = interiorColor)

    // Medallion geometry: 96dp outer star (closed 16-vertex path, innerR = 0.765 * outerR), 48dp inside
    val medallionCenter = Offset(cx, (springY + bottomY) * 0.5f)
    val outerMedallionR = min(48.dp.toPx(), min(jambHalfW * 0.72f, (bottomY - springY) * 0.36f))
    val innerMedallionR = outerMedallionR * 0.5f
    val medallionStroke = 2.dp.toPx()

    // Brass-style studs geometry: 4dp dots, two columns per leaf, 24dp apart
    val studRadius = 2.dp.toPx()
    val studSpacing = 24.dp.toPx()
    val leftLeafMid = cx - jambHalfW * 0.5f
    val rightLeafMid = cx + jambHalfW * 0.5f
    val studCols = listOf(
        leftLeafMid - studSpacing * 0.5f,
        leftLeafMid + studSpacing * 0.5f,
        rightLeafMid - studSpacing * 0.5f,
        rightLeafMid + studSpacing * 0.5f
    )
    val medallionClearance = outerMedallionR + 7.dp.toPx()
    val minStudY = springY + 10.dp.toPx()
    val maxStudY = bottomY - 10.dp.toPx()
    val studOffsets = buildList {
        val topSteps = ((medallionCenter.y - minStudY) / studSpacing).toInt()
        val bottomSteps = ((maxStudY - medallionCenter.y) / studSpacing).toInt()
        for (rowOffset in -topSteps..bottomSteps) {
            val sy = medallionCenter.y + rowOffset * studSpacing
            if (sy < minStudY || sy > maxStudY) continue
            for (sx in studCols) {
                if (abs(sx - cx) > jambHalfW - 4.5.dp.toPx()) continue
                if (hypot(sx - medallionCenter.x, sy - medallionCenter.y) < medallionClearance) continue
                add(Offset(sx, sy))
            }
        }
    }

    // Two door leaves opening outward from left and right jamb hinges
    val leafScaleX = (1f - openProgress * 0.94f).coerceAtLeast(0.04f)
    val leftHingeX = cx - jambHalfW
    val rightHingeX = cx + jambHalfW
    val leafOuterPad = maxHalfW - jambHalfW + 2f

    clipPath(innerPath) {
        // Left door leaf
        withTransform({
            scale(scaleX = leafScaleX, scaleY = 1f, pivot = Offset(leftHingeX, medallionCenter.y))
        }) {
            clipRect(left = leftHingeX - leafOuterPad, top = apexY - 2f, right = cx, bottom = bottomY + 2f) {
                drawLeafContent(
                    fillTint = fillTint,
                    backingColor = backingColor,
                    doorColor = doorColor,
                    rect = Rect(leftHingeX - leafOuterPad, apexY - 2f, cx, bottomY + 2f),
                    studOffsets = studOffsets,
                    studRadius = studRadius,
                    medallionCenter = medallionCenter,
                    outerMedallionR = outerMedallionR,
                    innerMedallionR = innerMedallionR,
                    medallionStroke = medallionStroke
                )
                drawLine(
                    color = doorColor,
                    start = Offset(cx - splitStroke * 0.25f, apexY),
                    end = Offset(cx - splitStroke * 0.25f, bottomY),
                    strokeWidth = splitStroke
                )
            }
        }

        // Right door leaf
        withTransform({
            scale(scaleX = leafScaleX, scaleY = 1f, pivot = Offset(rightHingeX, medallionCenter.y))
        }) {
            clipRect(left = cx, top = apexY - 2f, right = rightHingeX + leafOuterPad, bottom = bottomY + 2f) {
                drawLeafContent(
                    fillTint = fillTint,
                    backingColor = backingColor,
                    doorColor = doorColor,
                    rect = Rect(cx, apexY - 2f, rightHingeX + leafOuterPad, bottomY + 2f),
                    studOffsets = studOffsets,
                    studRadius = studRadius,
                    medallionCenter = medallionCenter,
                    outerMedallionR = outerMedallionR,
                    innerMedallionR = innerMedallionR,
                    medallionStroke = medallionStroke
                )
                drawLine(
                    color = doorColor,
                    start = Offset(cx + splitStroke * 0.25f, apexY),
                    end = Offset(cx + splitStroke * 0.25f, bottomY),
                    strokeWidth = splitStroke
                )
            }
        }

        // Single crisp 1dp vertical split line when leaves are closed
        if (openProgress < 0.01f) {
            drawLine(
                color = doorColor,
                start = Offset(cx, apexY),
                end = Offset(cx, bottomY),
                strokeWidth = splitStroke
            )
        }
    }

    // 8dp Frame band filled at 12% doorColor
    val frameRing = Path().apply {
        op(outerPath, innerPath, PathOperation.Difference)
    }
    drawPath(path = frameRing, color = fillTint)

    // Outer & inner frame outlines at 100% doorColor
    drawPath(
        path = outerPath,
        color = doorColor,
        style = Stroke(width = lineStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = innerPath,
        color = doorColor,
        style = Stroke(width = lineStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Row of small 8dp eight-pointed stars evenly spaced along the arch and sides
    val starRadius = 4.dp.toPx() // 8dp diameter
    val pathMeasure = PathMeasure()
    pathMeasure.setPath(midStarPath, forceClosed = false)
    val totalLen = pathMeasure.length
    if (totalLen > starRadius * 4f) {
        val halfLen = totalLen * 0.5f
        val targetSpacing = 13.5.dp.toPx()
        val usableHalf = (halfLen - 4.dp.toPx()).coerceAtLeast(targetSpacing)
        val countPerSide = (usableHalf / targetSpacing).toInt().coerceAtLeast(1)
        val step = usableHalf / countPerSide

        // Crowning star centered precisely on the pointed apex
        drawKhatamStar(
            center = pathMeasure.getPosition(halfLen),
            radius = starRadius,
            color = doorColor,
            filled = true
        )
        for (i in 1..countPerSide) {
            val leftPos = pathMeasure.getPosition((halfLen - i * step).coerceIn(0f, totalLen))
            val rightPos = pathMeasure.getPosition((halfLen + i * step).coerceIn(0f, totalLen))
            drawKhatamStar(center = leftPos, radius = starRadius, color = doorColor, filled = true)
            drawKhatamStar(center = rightPos, radius = starRadius, color = doorColor, filled = true)
        }
    }
}

private fun DrawScope.drawLeafContent(
    fillTint: Color,
    backingColor: Color,
    doorColor: Color,
    rect: Rect,
    studOffsets: List<Offset>,
    studRadius: Float,
    medallionCenter: Offset,
    outerMedallionR: Float,
    innerMedallionR: Float,
    medallionStroke: Float
) {
    // Leaf backing + 12% theme color fill
    drawRect(color = backingColor, topLeft = rect.topLeft, size = rect.size)
    drawRect(color = fillTint, topLeft = rect.topLeft, size = rect.size)

    // Brass-style studs (4dp solid dots in 100% door color)
    studOffsets.forEach { pt ->
        if (pt.x in (rect.left - studRadius)..(rect.right + studRadius)) {
            drawCircle(color = doorColor, radius = studRadius, center = pt)
        }
    }

    // Centre medallion: 96dp closed 16-vertex star (innerR = 0.765 * outerR, 2dp outline) + 48dp inside
    val outerStarPath = buildKhatamStarPath(medallionCenter, outerMedallionR)
    val innerStarPath = buildKhatamStarPath(medallionCenter, innerMedallionR)
    drawPath(path = outerStarPath, color = backingColor)
    drawPath(path = outerStarPath, color = fillTint)
    drawPath(
        path = outerStarPath,
        color = doorColor,
        style = Stroke(width = medallionStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = innerStarPath,
        color = doorColor,
        style = Stroke(width = medallionStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Builds a symmetric, mostly rectangular Algerian pointed-horseshoe-arch silhouette:
 * straight jambs rising to [springY], curving outward in the top 20% to widest swell at [centerY],
 * and meeting at a pointed apex at (cx, [apexY]).
 */
private fun buildHorseshoeArchPath(
    cx: Float,
    maxHalfW: Float,
    jambHalfW: Float,
    apexY: Float,
    centerY: Float,
    springY: Float,
    bottomY: Float,
    closeBottom: Boolean
): Path {
    val drop = (springY - centerY).coerceAtLeast(1f)
    val rise = (centerY - apexY).coerceAtLeast(1f)
    val neckOffset = (maxHalfW - jambHalfW) * 0.72f
    return Path().apply {
        moveTo(cx - jambHalfW, bottomY)
        lineTo(cx - jambHalfW, springY)
        cubicTo(
            cx - jambHalfW - neckOffset, springY - drop * 0.25f,
            cx - maxHalfW, centerY + drop * 0.50f,
            cx - maxHalfW, centerY
        )
        cubicTo(
            cx - maxHalfW, centerY - rise * 0.58f,
            cx - maxHalfW * 0.44f, apexY + rise * 0.24f,
            cx, apexY
        )
        cubicTo(
            cx + maxHalfW * 0.44f, apexY + rise * 0.24f,
            cx + maxHalfW, centerY - rise * 0.58f,
            cx + maxHalfW, centerY
        )
        cubicTo(
            cx + maxHalfW, centerY + drop * 0.50f,
            cx + jambHalfW + neckOffset, springY - drop * 0.25f,
            cx + jambHalfW, springY
        )
        lineTo(cx + jambHalfW, bottomY)
        if (closeBottom) close()
    }
}
