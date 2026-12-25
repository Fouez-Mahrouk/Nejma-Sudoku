package com.nejma.sudoku.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nejma.sudoku.ui.theme.NejmaTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Unlockable tile ornamentation styles for the Courtyard hero and Wall mosaic tiles. */
enum class TileStyleId(val title: String, val cost: Int) {
    KHATAM("Classic Khatam", 0),
    ROSETTE("Medina Rosette", 220),
    LATTICE("Cedar Lattice", 360)
}

/** Builds a closed 16-point eight-pointed star outline around [center] with outer radius [outerRadius]. */
fun buildKhatamStarPath(
    center: Offset,
    outerRadius: Float,
    rotationOffsetDeg: Float = 0f
): Path {
    val innerRadius = outerRadius * 0.765f
    val path = Path()
    for (k in 0..15) {
        val angleRad = (-90f + k * 22.5f + rotationOffsetDeg) * PI.toFloat() / 180f
        val r = if (k % 2 == 0) outerRadius else innerRadius
        val x = center.x + cos(angleRad) * r
        val y = center.y + sin(angleRad) * r
        if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/** Draws an authentic eight-pointed zellige khatam as one closed 16-point path. */
fun DrawScope.drawKhatamStar(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float = 2f,
    filled: Boolean = false,
    rotationOffsetDeg: Float = 0f
) {
    val path = buildKhatamStarPath(center, radius, rotationOffsetDeg)
    val style = if (filled) {
        Fill
    } else {
        Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    }
    drawPath(path = path, color = color, style = style)
}

/** Small inline eight-pointed star mark used as badges, indicators, and high-contrast markers. */
@Composable
fun KhatamIcon(
    modifier: Modifier = Modifier,
    color: Color = NejmaTheme.colors.accent,
    secondaryColor: Color? = NejmaTheme.colors.cobalt,
    filled: Boolean = true
) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = min(size.width, size.height) * 0.44f
        drawKhatamStar(c, r, color, strokeWidth = r * 0.16f, filled = filled)
        if (secondaryColor != null) {
            drawKhatamStar(c, r * 0.52f, secondaryColor, strokeWidth = r * 0.12f, filled = true, rotationOffsetDeg = 22.5f)
        }
    }
}

/**
 * Courtyard hero tile: a large geometric zellige tile whose radial petals & outer facets
 * illuminate progressively as the player fills cells in today's daily puzzle.
 */
@Composable
fun CourtyardHeroTile(
    progress: Float, // 0f..1f
    isComplete: Boolean,
    tileStyle: TileStyleId,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    val pulse = if (!reducedMotion && !isComplete) {
        val inf = rememberInfiniteTransition(label = "hero_breathe")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathe"
        )
        v
    } else 0f

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        val outerR = min(w, h) * 0.47f

        // Base tile surface
        drawRoundRect(
            color = colors.card,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
        )
        drawRoundRect(
            color = if (colors.isHighContrast) colors.text else colors.cobalt.copy(alpha = 0.25f),
            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
            size = Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
            style = Stroke(width = if (colors.isHighContrast) 2.dp.toPx() else 1.2.dp.toPx())
        )

        // Corner zellige starlets
        val cornerOffset = outerR * 0.72f
        val corners = listOf(
            Offset(c.x - cornerOffset, c.y - cornerOffset),
            Offset(c.x + cornerOffset, c.y - cornerOffset),
            Offset(c.x - cornerOffset, c.y + cornerOffset),
            Offset(c.x + cornerOffset, c.y + cornerOffset)
        )
        corners.forEachIndexed { i, pt ->
            val lit = progress > (i + 1) * 0.2f || isComplete
            drawKhatamStar(
                center = pt,
                radius = outerR * 0.14f,
                color = if (lit) colors.cobalt.copy(alpha = 0.85f) else colors.tileEmpty,
                strokeWidth = 1.2.dp.toPx(),
                filled = lit
            )
        }

        // 16 mosaic petals ringing the star — fill proportionally with daily puzzle progress
        val totalSegments = 16
        val litCount = if (isComplete) totalSegments else (progress * totalSegments).toInt()
        for (i in 0 until totalSegments) {
            val angleDeg = i * (360f / totalSegments)
            val isLit = i < litCount
            val segColor = when {
                isComplete -> if (i % 2 == 0) colors.accent else colors.cobalt
                isLit -> if (i % 2 == 0) colors.cobalt else colors.accent
                else -> colors.tileEmpty
            }
            val petalDist = outerR * (0.64f + if (isLit) 0.01f * pulse else 0f)
            val rad = angleDeg * PI.toFloat() / 180f
            val px = c.x + cos(rad) * petalDist
            val py = c.y + sin(rad) * petalDist
            rotate(angleDeg + 45f, pivot = Offset(px, py)) {
                val ps = outerR * (if (tileStyle == TileStyleId.ROSETTE) 0.20f else 0.17f)
                drawRect(
                    color = segColor,
                    topLeft = Offset(px - ps / 2f, py - ps / 2f),
                    size = Size(ps, ps)
                )
                drawRect(
                    color = colors.background.copy(alpha = if (colors.isDark) 0.6f else 0.8f),
                    topLeft = Offset(px - ps / 2f, py - ps / 2f),
                    size = Size(ps, ps),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        // Extra Cedar Lattice rings when that prize style is equipped
        if (tileStyle == TileStyleId.LATTICE) {
            drawKhatamStar(
                center = c,
                radius = outerR * 0.78f,
                color = colors.cobalt.copy(alpha = 0.28f),
                strokeWidth = 1.4.dp.toPx(),
                filled = false,
                rotationOffsetDeg = 22.5f
            )
        }

        // Central khatam star (grouted layered double-squares)
        drawKhatamStar(
            center = c,
            radius = outerR * 0.56f,
            color = colors.background,
            filled = true
        )
        drawKhatamStar(
            center = c,
            radius = outerR * 0.51f,
            color = if (isComplete) colors.accent else colors.cobalt,
            filled = true
        )
        drawKhatamStar(
            center = c,
            radius = outerR * 0.34f,
            color = colors.background,
            filled = true,
            rotationOffsetDeg = 22.5f
        )
        drawKhatamStar(
            center = c,
            radius = outerR * 0.28f,
            color = if (progress >= 0.5f || isComplete) colors.accent else colors.tileEmpty,
            filled = true,
            rotationOffsetDeg = 22.5f
        )
        drawCircle(
            color = colors.text.copy(alpha = 0.16f),
            radius = outerR * 0.10f,
            center = c
        )
    }
}

/**
 * Regular chamfered octagon shape matching traditional zellige tiles.
 */
val ZelligeOctagonShape = androidx.compose.foundation.shape.GenericShape { size, _ ->
    val cut = min(size.width, size.height) * 0.24f
    moveTo(cut, 0f)
    lineTo(size.width - cut, 0f)
    lineTo(size.width, cut)
    lineTo(size.width, size.height - cut)
    lineTo(size.width - cut, size.height)
    lineTo(cut, size.height)
    lineTo(0f, size.height - cut)
    lineTo(0f, cut)
    close()
}

/**
 * Accessible 5-dot difficulty meter (filled dots vs outlined hollow rings so it never relies on colour alone).
 */
@Composable
fun DifficultyDotMeter(
    rankOrder: Int,
    modifier: Modifier = Modifier,
    dotSize: Dp = 6.dp,
    spacing: Dp = 3.dp,
    filledColor: Color = NejmaTheme.colors.accent,
    emptyColor: Color = NejmaTheme.colors.textSecondary.copy(alpha = 0.45f)
) {
    val filledCount = rankOrder.coerceIn(0, 5)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..5) {
            val isFilled = i <= filledCount
            Canvas(modifier = Modifier.size(dotSize)) {
                val r = min(size.width, size.height) / 2f
                if (isFilled) {
                    drawCircle(color = filledColor, radius = r)
                } else {
                    drawCircle(
                        color = emptyColor,
                        radius = r - 0.75.dp.toPx(),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
        }
    }
}

/** Single source of opacity constants and exact palette values for the mosaic wall background. */
object MosaicWallConfig {
    const val LINE_OPACITY: Float = 0.07f
    const val HIGH_CONTRAST_LINE_OPACITY: Float = 0.06f
    const val DARK_ACCENT_OPACITY: Float = 0.03f
    const val ACCENT_OPACITY: Float = 0.07f
    val LIGHT_BG: Color = Color(0xFFFAF7F0)
    val LIGHT_LINE: Color = Color(0xFF1F4E9E)
    val DARK_BG: Color = Color(0xFF0F0D0A)
    val DARK_LINE: Color = Color(0xFF7FA8FF)
    val DARK_ACCENT: Color = Color(0xFFFFC233)
}

/**
 * Static cached mosaic wall drawn edge to edge behind all screens, including behind system bars.
 * Follows [enabled], using reduced line opacity in high contrast mode.
 */
@Composable
fun MosaicWallBackground(
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    val density = LocalDensity.current
    val showMosaic = enabled

    val tilePx = with(density) { 48.dp.toPx().roundToInt().coerceAtLeast(24) }
    val linePx = with(density) { 1.dp.toPx().coerceAtLeast(1f) }

    val shaderBrush = if (showMosaic) {
        remember(colors.isDark, colors.isHighContrast, colors.accent, tilePx, linePx) {
            val bitmap = Bitmap.createBitmap(tilePx, tilePx, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            val t = tilePx.toFloat()
            val half = t / 2f

            val bgColor = if (colors.isDark) MosaicWallConfig.DARK_BG else MosaicWallConfig.LIGHT_BG
            val lineOpacity = if (colors.isHighContrast) {
                MosaicWallConfig.HIGH_CONTRAST_LINE_OPACITY
            } else {
                MosaicWallConfig.LINE_OPACITY
            }
            val lineColor = (if (colors.isDark) MosaicWallConfig.DARK_LINE else MosaicWallConfig.LIGHT_LINE)
                .copy(alpha = lineOpacity)

            canvas.drawColor(bgColor.toArgb())

            val strokePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = linePx
                strokeJoin = android.graphics.Paint.Join.ROUND
                strokeCap = android.graphics.Paint.Cap.ROUND
                color = lineColor.toArgb()
            }

            val accentPaint = when {
                !colors.isHighContrast -> android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.FILL
                    color = colors.accent.copy(alpha = MosaicWallConfig.ACCENT_OPACITY).toArgb()
                }
                colors.isDark -> android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.FILL
                    color = MosaicWallConfig.DARK_ACCENT.copy(alpha = MosaicWallConfig.DARK_ACCENT_OPACITY).toArgb()
                }
                else -> null
            }

            // Eight-pointed star (single closed 16-point outline centered in the 48dp tile)
            val squareHalf = t * 0.22f
            val outerR = squareHalf * sqrt(2f)
            val innerR = outerR * 0.765f
            val starPath = android.graphics.Path().apply {
                for (k in 0..15) {
                    val angleRad = (-90f + k * 22.5f) * PI.toFloat() / 180f
                    val r = if (k % 2 == 0) outerR else innerR
                    val x = half + cos(angleRad) * r
                    val y = half + sin(angleRad) * r
                    if (k == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }

            if (accentPaint != null) {
                canvas.drawPath(starPath, accentPaint)
            }
            canvas.drawPath(starPath, strokePaint)

            // Helper to draw a small square lozenge centered at (cx, cy)
            fun drawLozenge(cx: Float, cy: Float, radius: Float) {
                val path = android.graphics.Path().apply {
                    moveTo(cx, cy - radius)
                    lineTo(cx + radius, cy)
                    lineTo(cx, cy + radius)
                    lineTo(cx - radius, cy)
                    close()
                }
                if (accentPaint != null) canvas.drawPath(path, accentPaint)
                canvas.drawPath(path, strokePaint)
            }

            // Corner lozenges tile seamlessly between every 4 neighboring stars
            val cornerLoz = t * 0.13f
            drawLozenge(0f, 0f, cornerLoz)
            drawLozenge(t, 0f, cornerLoz)
            drawLozenge(0f, t, cornerLoz)
            drawLozenge(t, t, cornerLoz)

            // Edge-midpoint lozenges sit cleanly between horizontally/vertically adjacent stars
            val edgeLoz = t * 0.07f
            drawLozenge(half, 0f, edgeLoz)
            drawLozenge(half, t, edgeLoz)
            drawLozenge(0f, half, edgeLoz)
            drawLozenge(t, half, edgeLoz)

            ShaderBrush(BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT))
        }
    } else {
        null
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = colors.background, size = size)
        if (shaderBrush != null) {
            drawRect(brush = shaderBrush, size = size)
        }
    }
}

/**
 * Simple 2dp solid outline around the plain 9×9 Sudoku grid in the card stroke colour.
 */
@Composable
fun ZelligeBoardFrame(
    decorativeFrame: Boolean,
    rippleProgress: Float,
    modifier: Modifier = Modifier,
    frameThickness: Dp = 2.dp,
    content: @Composable () -> Unit
) {
    val colors = NejmaTheme.colors
    val strokeDp = 2.dp

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val strokeW = strokeDp.toPx()
            val half = strokeW / 2f
            drawRect(
                color = colors.borderSubtle,
                topLeft = Offset(half, half),
                size = Size((w - strokeW).coerceAtLeast(0f), (h - strokeW).coerceAtLeast(0f)),
                style = Stroke(width = strokeW)
            )
        }
        Box(modifier = Modifier.padding(strokeDp)) {
            content()
        }
    }
}

/** Compact Wall mosaic tile representing a single solved (or missed) daily puzzle. */
@Composable
fun DailyWallTileCanvas(
    solved: Boolean,
    isLate: Boolean,
    isKiller: Boolean,
    tileStyle: TileStyleId,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = min(size.width, size.height) * 0.42f
        if (!solved) {
            drawRoundRect(
                color = colors.tileEmpty.copy(alpha = 0.55f),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            drawKhatamStar(
                center = c,
                radius = r * 0.65f,
                color = colors.borderSubtle,
                strokeWidth = 1.dp.toPx(),
                filled = false
            )
        } else {
            val baseColor = when {
                isKiller -> colors.accent.copy(alpha = 0.22f)
                isLate -> colors.cobalt.copy(alpha = 0.14f)
                else -> colors.cobalt.copy(alpha = 0.22f)
            }
            drawRoundRect(
                color = baseColor,
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            val outerCol = if (isKiller) colors.accent else colors.cobalt
            val innerCol = if (isLate) colors.textSecondary else colors.accent
            drawKhatamStar(c, r * 0.78f, outerCol, filled = true)
            if (tileStyle == TileStyleId.ROSETTE) {
                drawCircle(colors.background, radius = r * 0.44f, center = c)
            }
            drawKhatamStar(c, r * 0.42f, innerCol, filled = true, rotationOffsetDeg = 22.5f)
            drawCircle(colors.background, radius = r * 0.13f, center = c)
        }
    }
}

/** Eight-pointed khatam star burst celebrating a completed puzzle (transform + opacity only). */
@Composable
fun WinStarBurst(
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    val angle = if (!reducedMotion) {
        val inf = rememberInfiniteTransition(label = "win_burst")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing)),
            label = "spin"
        )
        v
    } else 0f

    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = min(size.width, size.height) * 0.46f
        withTransform({ rotate(angle, pivot = c) }) {
            for (i in 0 until 8) {
                val a = (i * 45f) * PI.toFloat() / 180f
                val path = Path().apply {
                    moveTo(c.x, c.y)
                    lineTo(c.x + cos(a - 0.14f) * r * 0.6f, c.y + sin(a - 0.14f) * r * 0.6f)
                    lineTo(c.x + cos(a) * r, c.y + sin(a) * r)
                    lineTo(c.x + cos(a + 0.14f) * r * 0.6f, c.y + sin(a + 0.14f) * r * 0.6f)
                    close()
                }
                drawPath(path, color = (if (i % 2 == 0) colors.accent else colors.cobalt).copy(alpha = 0.25f))
            }
        }
        drawKhatamStar(c, r * 0.56f, colors.accent, filled = true)
        drawKhatamStar(c, r * 0.40f, colors.background, filled = true, rotationOffsetDeg = 22.5f)
        drawKhatamStar(c, r * 0.28f, colors.cobalt, filled = true, rotationOffsetDeg = 22.5f)
    }
}
