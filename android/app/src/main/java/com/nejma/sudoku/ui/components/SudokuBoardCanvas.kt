package com.nejma.sudoku.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.nejma.sudoku.R
import com.nejma.sudoku.data.DigitStyle
import com.nejma.sudoku.data.RippleEvent
import com.nejma.sudoku.engine.HintStep
import com.nejma.sudoku.engine.KillerCage
import com.nejma.sudoku.engine.KillerEngine
import com.nejma.sudoku.engine.SudokuSolver
import com.nejma.sudoku.ui.theme.FigtreeFontFamily
import com.nejma.sudoku.ui.theme.NejmaTheme
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Plain 9×9 Sudoku grid (HARD RULE: zero decorative pattern behind or inside digits).
 * - Selected cell gets an OUTLINE-ONLY eight-pointed star (stroke, no fill, no pattern inside)
 *   drawn BENEATH digits and pencil notes so notes are never covered.
 * - Notes always render on top, 9sp minimum, in a fixed 3×3 layout.
 * - When tapping a filled cell (and [highlightFilledMatches] is enabled):
 *   - All cells with that digit get a strong highlight.
 *   - All empty cells where that digit is a candidate get that note outlined.
 *   - Row, column, and box get a soft highlight.
 */
@Composable
fun SudokuBoard(
    values: IntArray,
    givens: IntArray,
    notes: Array<Int>,
    cages: List<KillerCage>,
    selectedCell: Int,
    conflicts: Set<Int>,
    invalidCageCells: Set<Int>,
    gentleMismatchCell: Int?,
    activeHint: HintStep?,
    hintLevel: Int,
    rippleEvent: RippleEvent?,
    reducedMotion: Boolean,
    highlightFilledMatches: Boolean,
    digitStyle: DigitStyle = DigitStyle.LATIN,
    onCellTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    val textMeasurer = rememberTextMeasurer()

    // Ripple animation when a row, column, or box finishes
    val rippleAnim = remember { Animatable(1f) }
    LaunchedEffect(rippleEvent?.id) {
        if (rippleEvent != null && !reducedMotion) {
            rippleAnim.snapTo(0f)
            rippleAnim.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
        } else {
            rippleAnim.snapTo(1f)
        }
    }

    // Subtle pulsing for hint arrows
    val arrowPulse = if (activeHint != null && hintLevel >= 2 && !reducedMotion) {
        val inf = rememberInfiniteTransition(label = "hint_arrow")
        val v by inf.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
            label = "arrow_alpha"
        )
        v
    } else 0.9f

    val cageByCell = remember(cages) {
        val map = arrayOfNulls<KillerCage>(81)
        cages.forEach { cage -> cage.cells.forEach { if (it in 0..80) map[it] = cage } }
        map
    }
    val selectedDigit = values.getOrElse(selectedCell) { 0 }
    val selectedRow = selectedCell / 9
    val selectedCol = selectedCell % 9
    val selectedBox = SudokuSolver.boxOf(selectedCell)
    val selectedCageId = cageByCell.getOrNull(selectedCell)?.id
    val shouldHighlightFilled = highlightFilledMatches && selectedDigit in 1..9

    val boardDescription = stringResource(R.string.cd_sudoku_board, selectedRow + 1, selectedCol + 1)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(colors.boardSurface)
            .testTag("sudoku_board")
            .semantics {
                contentDescription = boardDescription
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val cellW = size.width / 9f
                    val cellH = size.height / 9f
                    val c = (offset.x / cellW).toInt().coerceIn(0, 8)
                    val r = (offset.y / cellH).toInt().coerceIn(0, 8)
                    onCellTap(r * 9 + c)
                }
            }
    ) {
        val cellSize = size.width / 9f
        val boardW = cellSize * 9f

        // 1. Plain flat cell backgrounds (soft row/col/box & strong same-digit highlights)
        for (idx in 0 until 81) {
            val r = idx / 9
            val c = idx % 9
            val b = SudokuSolver.boxOf(idx)
            val d = values[idx]
            val isSel = idx == selectedCell
            val isPeer = r == selectedRow || c == selectedCol || b == selectedBox
            val isSameDigit = shouldHighlightFilled && d == selectedDigit
            val isInvalid = idx in conflicts || idx in invalidCageCells || idx == gentleMismatchCell
            val inHintFocus = activeHint != null && hintLevel >= 1 && idx in activeHint.focusHouseCells
            val inHintPrimary = activeHint != null && hintLevel >= 2 && idx in activeHint.primaryCells
            val inHintSecondary = activeHint != null && hintLevel >= 2 && idx in activeHint.secondaryCells
            val inSelectedCage = selectedCageId != null && cageByCell[idx]?.id == selectedCageId

            val strongMatchFill = if (colors.isDark) {
                colors.accent.copy(alpha = if (colors.isHighContrast) 0.42f else 0.30f)
            } else {
                colors.accent.copy(alpha = if (colors.isHighContrast) 0.34f else 0.24f)
            }

            val bg = when {
                isInvalid -> colors.errorContainer
                isSel && shouldHighlightFilled -> strongMatchFill
                isSel -> colors.selectedCellFill
                inHintPrimary -> colors.accent.copy(alpha = if (colors.isDark) 0.28f else 0.22f)
                inHintSecondary -> colors.cobalt.copy(alpha = if (colors.isDark) 0.24f else 0.16f)
                inHintFocus -> colors.cobalt.copy(alpha = 0.09f)
                isSameDigit -> strongMatchFill
                inSelectedCage -> colors.cobalt.copy(alpha = 0.08f)
                isPeer -> colors.peerHighlight
                else -> Color.Transparent
            }
            if (bg != Color.Transparent) {
                drawRect(
                    color = bg,
                    topLeft = Offset(c * cellSize, r * cellSize),
                    size = Size(cellSize, cellSize)
                )
            }

            // Completed row/col/box subtle gold wash ripple
            if (rippleEvent != null && idx in rippleEvent.cells && rippleAnim.value < 1f) {
                val alpha = (1f - rippleAnim.value) * 0.28f
                drawRect(
                    color = colors.accent.copy(alpha = alpha),
                    topLeft = Offset(c * cellSize, r * cellSize),
                    size = Size(cellSize, cellSize)
                )
            }
        }

        // 2. Standard grid hairlines and thick 3×3 box lines
        val thinW = if (colors.isHighContrast) 1.2.dp.toPx() else 0.85.dp.toPx()
        val thickW = if (colors.isHighContrast) 2.6.dp.toPx() else 2.2.dp.toPx()
        for (i in 0..9) {
            val pos = i * cellSize
            val isBox = i % 3 == 0
            val w = if (isBox) thickW else thinW
            val col = if (isBox) colors.boxLine else colors.gridLine
            drawLine(col, Offset(pos, 0f), Offset(pos, boardW), strokeWidth = w)
            drawLine(col, Offset(0f, pos), Offset(boardW, pos), strokeWidth = w)
        }

        // 3. Selected-cell eight-pointed star OUTLINE ONLY (stroke, no fill, no pattern inside)
        // Drawn BENEATH Killer cages, digits, and pencil notes so notes are never hidden.
        run {
            val sx = selectedCol * cellSize + cellSize / 2f
            val sy = selectedRow * cellSize + cellSize / 2f
            val starColor = if (colors.isDark) colors.accent else colors.cobalt
            // Outer stroke-only cell border
            drawRect(
                color = starColor,
                topLeft = Offset(selectedCol * cellSize + 1.5.dp.toPx(), selectedRow * cellSize + 1.5.dp.toPx()),
                size = Size(cellSize - 3.dp.toPx(), cellSize - 3.dp.toPx()),
                style = Stroke(width = if (colors.isHighContrast) 2.2.dp.toPx() else 1.7.dp.toPx())
            )
            // Eight-pointed khatam outline strictly as stroke (filled = false)
            drawKhatamStar(
                center = Offset(sx, sy),
                radius = cellSize * 0.45f,
                color = starColor.copy(alpha = if (colors.isHighContrast) 0.55f else 0.34f),
                strokeWidth = 1.15.dp.toPx(),
                filled = false
            )
        }

        // 4. Killer cages: dashed inner outlines with varied dash patterns (shape-differentiated!)
        if (cages.isNotEmpty()) {
            drawKillerCages(
                cages = cages,
                cellSize = cellSize,
                invalidCageCells = invalidCageCells,
                selectedCageId = selectedCageId,
                textMeasurer = textMeasurer,
                sumColor = colors.text,
                cageStrokeBase = if (colors.isHighContrast) colors.text else colors.textSecondary,
                errorColor = colors.error,
                highlightColor = colors.cobalt
            )
        }

        // 5. Digits & candidate pencil marks ALWAYS rendered ON TOP (scaled strictly to cell size)
        val digitSizeSp = (cellSize * 0.68f).toSp()
        val noteSizeSp = (cellSize * 0.28f).toSp()
        val elimSet = if (activeHint != null && hintLevel >= 3) activeHint.eliminations else emptyMap()
        val highlightCandMap = if (activeHint != null && hintLevel >= 2) {
            activeHint.candidateMarks.groupBy { it.cell }
        } else emptyMap()

        for (idx in 0 until 81) {
            val r = idx / 9
            val c = idx % 9
            val topX = c * cellSize
            val topY = r * cellSize
            val d = values[idx]
            val isGiven = givens[idx] != 0
            val isErr = idx in conflicts || idx in invalidCageCells || idx == gentleMismatchCell
            val isSameDigit = shouldHighlightFilled && d == selectedDigit

            if (d in 1..9) {
                val digitColor = when {
                    isErr -> colors.error
                    isSameDigit && colors.isHighContrast -> colors.text
                    isSameDigit -> colors.text
                    isGiven -> colors.text
                    else -> colors.cobalt
                }
                val style = TextStyle(
                    fontFamily = digitStyle.fontFamily(),
                    fontWeight = when {
                        isGiven -> FontWeight.ExtraBold
                        isSameDigit -> FontWeight.Bold
                        else -> FontWeight.Medium
                    },
                    fontSize = digitSizeSp,
                    lineHeight = digitSizeSp,
                    color = digitColor,
                    fontFeatureSettings = "tnum",
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
                val layout = textMeasurer.measure(digitStyle.formatDigit(d), style = style)
                val topOffset = if (cages.isNotEmpty() && cageByCell[idx]?.topLeftCell == idx) cellSize * 0.08f else 0f
                drawText(
                    layout,
                    topLeft = Offset(
                        topX + (cellSize - layout.size.width) / 2f,
                        topY + (cellSize - layout.size.height) / 2f + topOffset
                    )
                )

                // High-contrast / shape-based non-color markers for errors & givens
                if (isErr) {
                    val mSize = cellSize * 0.16f
                    val tri = Path().apply {
                        moveTo(topX + cellSize - 2f, topY + 2f)
                        lineTo(topX + cellSize - 2f - mSize, topY + 2f)
                        lineTo(topX + cellSize - 2f, topY + 2f + mSize)
                        close()
                    }
                    drawPath(tri, color = colors.error)
                } else if (isGiven && colors.isHighContrast) {
                    drawCircle(
                        color = colors.text.copy(alpha = 0.55f),
                        radius = 2.dp.toPx(),
                        center = Offset(topX + cellSize * 0.5f, topY + cellSize - 4.5.dp.toPx())
                    )
                }
            } else {
                // Fixed 3×3 pencil notes layout — always drawn on top of selection star
                val mask = notes[idx]
                val hintMarks = highlightCandMap[idx].orEmpty()
                val elimDigits = elimSet[idx].orEmpty()
                val topPad = if (cages.isNotEmpty() && cageByCell[idx]?.topLeftCell == idx) cellSize * 0.20f else cellSize * 0.02f
                val bottomPad = cellSize * 0.02f
                val sidePad = cellSize * 0.02f
                val subW = (cellSize - sidePad * 2f) / 3f
                val subH = (cellSize - topPad - bottomPad) / 3f

                for (n in 1..9) {
                    val hasNote = (mask and SudokuSolver.digitBit(n)) != 0
                    val mark = hintMarks.firstOrNull { it.digit == n }
                    val isElim = n in elimDigits
                    if (!hasNote && mark == null && !isElim) continue

                    val nr = (n - 1) / 3
                    val nc = (n - 1) % 3
                    val cx = topX + sidePad + nc * subW + subW / 2f
                    val cy = topY + topPad + nr * subH + subH / 2f
                    val outlineMatchedNote = shouldHighlightFilled && hasNote && n == selectedDigit

                    if (mark != null || isElim) {
                        drawCircle(
                            color = if (isElim || mark?.isElimination == true) colors.error.copy(alpha = 0.24f) else colors.accent.copy(alpha = 0.34f),
                            radius = min(subW, subH) * 0.48f,
                            center = Offset(cx, cy)
                        )
                    } else if (outlineMatchedNote) {
                        // Matching candidate gets a filled accent circle (diameter = 90% of mini-cell)
                        drawCircle(
                            color = colors.accent,
                            radius = min(subW, subH) * 0.45f,
                            center = Offset(cx, cy)
                        )
                    }

                    val noteColor = when {
                        isElim || mark?.isElimination == true -> colors.error
                        outlineMatchedNote -> colors.onAccent
                        mark != null -> colors.text
                        else -> colors.text
                    }
                    val noteStyle = TextStyle(
                        fontFamily = digitStyle.fontFamily(),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = noteSizeSp,
                        lineHeight = noteSizeSp,
                        color = if (!outlineMatchedNote && mark == null && !isElim) {
                            if (colors.isHighContrast) colors.text else colors.textSecondary
                        } else noteColor,
                        fontFeatureSettings = "tnum",
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                    val layout = textMeasurer.measure(digitStyle.formatDigit(n), style = noteStyle)
                    drawText(layout, topLeft = Offset(cx - layout.size.width / 2f, cy - layout.size.height / 2f))
                }
            }
        }

        // 6. Hint arrows overlaid cleanly at hint level >= 2
        if (activeHint != null && hintLevel >= 2 && activeHint.arrows.isNotEmpty()) {
            for (arrow in activeHint.arrows) {
                val fc = arrow.from % 9
                val fr = arrow.from / 9
                val tc = arrow.to % 9
                val tr = arrow.to / 9
                val start = Offset(fc * cellSize + cellSize / 2f, fr * cellSize + cellSize / 2f)
                val end = Offset(tc * cellSize + cellSize / 2f, tr * cellSize + cellSize / 2f)
                val arrowColor = if (arrow.isElimination) {
                    colors.error.copy(alpha = arrowPulse)
                } else {
                    colors.cobalt.copy(alpha = arrowPulse)
                }
                drawLine(
                    color = arrowColor,
                    start = start,
                    end = end,
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = if (arrow.isElimination) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null
                )
                val angle = atan2(end.y - start.y, end.x - start.x)
                val headLen = 9.dp.toPx()
                val p1 = Offset(end.x - headLen * cos(angle - 0.5f), end.y - headLen * sin(angle - 0.5f))
                val p2 = Offset(end.x - headLen * cos(angle + 0.5f), end.y - headLen * sin(angle + 0.5f))
                drawLine(arrowColor, end, p1, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(arrowColor, end, p2, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
            }
        }
    }
}

/**
 * Draws Killer cage dashed outlines strictly inside each cage's cells.
 * Uses 4 distinct dash patterns so cages are always distinguishable without relying on color alone.
 */
private fun DrawScope.drawKillerCages(
    cages: List<KillerCage>,
    cellSize: Float,
    invalidCageCells: Set<Int>,
    selectedCageId: Int?,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    sumColor: Color,
    cageStrokeBase: Color,
    errorColor: Color,
    highlightColor: Color
) {
    val inset = cellSize * 0.08f
    val sumFontSize = (cellSize * 0.23f).toSp()
    val dashPatterns = arrayOf(
        PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),           // short dash
        PathEffect.dashPathEffect(floatArrayOf(14f, 6f)),          // long dash
        PathEffect.dashPathEffect(floatArrayOf(10f, 5f, 2f, 5f)),  // dash-dot
        PathEffect.dashPathEffect(floatArrayOf(4f, 5f))            // dotted
    )

    for (cage in cages) {
        val isSel = cage.id == selectedCageId
        val isErr = cage.cells.any { it in invalidCageCells }
        val strokeCol = when {
            isErr -> errorColor
            isSel -> highlightColor
            else -> cageStrokeBase.copy(alpha = 0.72f)
        }
        val strokeW = if (isSel || isErr) 1.7.dp.toPx() else 1.15.dp.toPx()
        val effect = dashPatterns[cage.patternIndex % dashPatterns.size]

        for (cellIdx in cage.cells) {
            val r = cellIdx / 9
            val c = cellIdx % 9
            val x0 = c * cellSize
            val y0 = r * cellSize
            val edges = KillerEngine.cageEdgeMask(cage, cellIdx)
            val isSumCell = cellIdx == cage.topLeftCell
            val topStartOffset = if (isSumCell) cellSize * 0.42f else inset

            if (edges.top) {
                drawLine(strokeCol, Offset(x0 + topStartOffset, y0 + inset), Offset(x0 + cellSize - inset, y0 + inset), strokeW, pathEffect = effect)
            }
            if (edges.bottom) {
                drawLine(strokeCol, Offset(x0 + inset, y0 + cellSize - inset), Offset(x0 + cellSize - inset, y0 + cellSize - inset), strokeW, pathEffect = effect)
            }
            if (edges.left) {
                val leftStart = if (isSumCell) cellSize * 0.34f else inset
                drawLine(strokeCol, Offset(x0 + inset, y0 + leftStart), Offset(x0 + inset, y0 + cellSize - inset), strokeW, pathEffect = effect)
            }
            if (edges.right) {
                drawLine(strokeCol, Offset(x0 + cellSize - inset, y0 + inset), Offset(x0 + cellSize - inset, y0 + cellSize - inset), strokeW, pathEffect = effect)
            }
        }

        // Top-left cage sum label
        val tl = cage.topLeftCell
        val r = tl / 9
        val c = tl % 9
        val sumStyle = TextStyle(
            fontFamily = FigtreeFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = sumFontSize,
            color = if (isErr) errorColor else sumColor,
            fontFeatureSettings = "tnum"
        )
        val layout = textMeasurer.measure(cage.sum.toString(), style = sumStyle)
        drawText(layout, topLeft = Offset(c * cellSize + inset * 0.85f, r * cellSize + inset * 0.35f))
    }
}
