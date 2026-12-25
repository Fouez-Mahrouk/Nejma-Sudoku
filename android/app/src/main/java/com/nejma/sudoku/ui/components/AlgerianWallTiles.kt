package com.nejma.sudoku.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.nejma.sudoku.ui.theme.NejmaTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Exact zellige palette for the 30 procedural Wall tiles. */
object AlgerianTilePalette {
    val Navy = Color(0xFF273550)
    val Steel = Color(0xFF395D78)
    val Cobalt = Color(0xFF1F4E9E)
    val Cream = Color(0xFFF2EBDF)
    val Sand = Color(0xFFDAC8B4)
    val Amber = Color(0xFFFFC233)
    /** Used strictly for tiny micro-dot/pip accents only. */
    val OchreAccent = Color(0xFFC4832E)
}

/**
 * The 100 ancient city names for the Wall tiles, in exact required order.
 */
val ALGERIAN_WALL_PLACES: List<String> = com.nejma.sudoku.data.NejmaProgressionConstants.WILAYA_NAMES

/** Distinct geometric corner ornament shapes across the 30 tile variants. */
enum class WallTileCornerShape {
    QUARTER_ARCH,
    CORNER_DIAMOND,
    STEPPED_CORNER,
    TRIANGLE_SPANDREL,
    ZELLIGE_PETAL
}

/** Color pair configuration for a tile variant (strictly drawn from [AlgerianTilePalette]). */
data class WallTileColorPair(
    val tileField: Color,
    val bandBase: Color,
    val lozengeA: Color,
    val lozengeB: Color,
    val cornerPrimary: Color,
    val cornerSecondary: Color,
    val ringColor: Color,
    val frameStroke: Color
)

/** Full specification for one of the procedural Wall tile variants. */
data class AlgerianTileVariant(
    val index: Int,
    val placeName: String,
    val colors: WallTileColorPair,
    val ringCount: Int,                  // 1, 2, or 3 concentric thin rings on/around the central diamond
    val cornerShape: WallTileCornerShape,
    val showOchreCornerPips: Boolean,
    val showOchreCardinalDots: Boolean
)

/**
 * 10 curated color pairs built strictly from Navy, Steel, Cobalt, Cream, Sand, and Amber.
 * Combined with 3 ring counts (gcd(10, 3) = 1) and 5 corner shapes, this guarantees
 * 30 mathematically distinct tile variants.
 */
private val TEN_COLOR_PAIRS: List<WallTileColorPair> = listOf(
    // 0: Navy field, sand band, cobalt & amber lozenges
    WallTileColorPair(
        tileField = AlgerianTilePalette.Navy,
        bandBase = AlgerianTilePalette.Sand,
        lozengeA = AlgerianTilePalette.Cobalt,
        lozengeB = AlgerianTilePalette.Amber,
        cornerPrimary = AlgerianTilePalette.Steel,
        cornerSecondary = AlgerianTilePalette.Amber,
        ringColor = AlgerianTilePalette.Cream,
        frameStroke = AlgerianTilePalette.Cream
    ),
    // 1: Steel field, cream band, navy & sand lozenges
    WallTileColorPair(
        tileField = AlgerianTilePalette.Steel,
        bandBase = AlgerianTilePalette.Cream,
        lozengeA = AlgerianTilePalette.Navy,
        lozengeB = AlgerianTilePalette.Sand,
        cornerPrimary = AlgerianTilePalette.Navy,
        cornerSecondary = AlgerianTilePalette.Cream,
        ringColor = AlgerianTilePalette.Amber,
        frameStroke = AlgerianTilePalette.Navy
    ),
    // 2: Sand field, navy band, amber & cream lozenges
    WallTileColorPair(
        tileField = AlgerianTilePalette.Sand,
        bandBase = AlgerianTilePalette.Navy,
        lozengeA = AlgerianTilePalette.Amber,
        lozengeB = AlgerianTilePalette.Cream,
        cornerPrimary = AlgerianTilePalette.Cobalt,
        cornerSecondary = AlgerianTilePalette.Navy,
        ringColor = AlgerianTilePalette.Cream,
        frameStroke = AlgerianTilePalette.Navy
    ),
    // 3: Cobalt field, sand band, navy & cream lozenges
    WallTileColorPair(
        tileField = AlgerianTilePalette.Cobalt,
        bandBase = AlgerianTilePalette.Sand,
        lozengeA = AlgerianTilePalette.Navy,
        lozengeB = AlgerianTilePalette.Cream,
        cornerPrimary = AlgerianTilePalette.Navy,
        cornerSecondary = AlgerianTilePalette.Amber,
        ringColor = AlgerianTilePalette.Amber,
        frameStroke = AlgerianTilePalette.Cream
    ),
    // 4: Cream field, steel band, cobalt & sand lozenges
    WallTileColorPair(
        tileField = AlgerianTilePalette.Cream,
        bandBase = AlgerianTilePalette.Steel,
        lozengeA = AlgerianTilePalette.Amber,
        lozengeB = AlgerianTilePalette.Cream,
        cornerPrimary = AlgerianTilePalette.Steel,
        cornerSecondary = AlgerianTilePalette.Navy,
        ringColor = AlgerianTilePalette.Sand,
        frameStroke = AlgerianTilePalette.Navy
    ),
    // 5: Navy field, steel band, sand & cream lozenges
    WallTileColorPair(
        tileField = AlgerianTilePalette.Navy,
        bandBase = AlgerianTilePalette.Steel,
        lozengeA = AlgerianTilePalette.Sand,
        lozengeB = AlgerianTilePalette.Cream,
        cornerPrimary = AlgerianTilePalette.Sand,
        cornerSecondary = AlgerianTilePalette.Cobalt,
        ringColor = AlgerianTilePalette.Amber,
        frameStroke = AlgerianTilePalette.Sand
    ),
    // 6: Sand field, steel band, navy & amber lozenges
    WallTileColorPair(
        tileField = AlgerianTilePalette.Sand,
        bandBase = AlgerianTilePalette.Steel,
        lozengeA = AlgerianTilePalette.Navy,
        lozengeB = AlgerianTilePalette.Amber,
        cornerPrimary = AlgerianTilePalette.Steel,
        cornerSecondary = AlgerianTilePalette.Amber,
        ringColor = AlgerianTilePalette.Cream,
        frameStroke = AlgerianTilePalette.Navy
    ),
    // 7: Steel field, sand band, cobalt & navy lozenges
    WallTileColorPair(
        tileField = AlgerianTilePalette.Steel,
        bandBase = AlgerianTilePalette.Sand,
        lozengeA = AlgerianTilePalette.Cobalt,
        lozengeB = AlgerianTilePalette.Navy,
        cornerPrimary = AlgerianTilePalette.Cream,
        cornerSecondary = AlgerianTilePalette.Cobalt,
        ringColor = AlgerianTilePalette.Cream,
        frameStroke = AlgerianTilePalette.Navy
    ),
    // 8: Cobalt field, navy band, cream & amber lozenges
    WallTileColorPair(
        tileField = AlgerianTilePalette.Cobalt,
        bandBase = AlgerianTilePalette.Navy,
        lozengeA = AlgerianTilePalette.Cream,
        lozengeB = AlgerianTilePalette.Amber,
        cornerPrimary = AlgerianTilePalette.Sand,
        cornerSecondary = AlgerianTilePalette.Navy,
        ringColor = AlgerianTilePalette.Cream,
        frameStroke = AlgerianTilePalette.Amber
    ),
    // 9: Cream field, navy band, steel & amber lozenges
    WallTileColorPair(
        tileField = AlgerianTilePalette.Cream,
        bandBase = AlgerianTilePalette.Navy,
        lozengeA = AlgerianTilePalette.Steel,
        lozengeB = AlgerianTilePalette.Amber,
        cornerPrimary = AlgerianTilePalette.Cobalt,
        cornerSecondary = AlgerianTilePalette.Sand,
        ringColor = AlgerianTilePalette.Sand,
        frameStroke = AlgerianTilePalette.Navy
    )
)

/** Precomputed list of Wall tile variants. */
val ALGERIAN_TILE_VARIANTS: List<AlgerianTileVariant> = ALGERIAN_WALL_PLACES.mapIndexed { idx, name ->
    val pair = TEN_COLOR_PAIRS[idx % TEN_COLOR_PAIRS.size]
    val rings = 1 + (idx % 3) // 1, 2, or 3 — coprime with 10 -> 30 unique (colorPair, ringCount) combinations
    val corner = WallTileCornerShape.entries[(idx + (idx / 5)) % WallTileCornerShape.entries.size]
    AlgerianTileVariant(
        index = idx,
        placeName = name,
        colors = pair,
        ringCount = rings,
        cornerShape = corner,
        showOchreCornerPips = idx % 2 == 0,
        showOchreCardinalDots = idx % 3 != 1
    )
}

private data class WallTileSizeKey(val widthPx: Int, val heightPx: Int)

private data class WallTileBitmapKey(
    val variantIndex: Int,
    val solved: Boolean,
    val isToday: Boolean,
    val tileStyle: TileStyleId,
    val widthPx: Int,
    val heightPx: Int,
    val tileEmptyArgb: Int,
    val accentArgb: Int,
    val borderArgb: Int
)

private object WallTileBitmapCache {
    private const val MAX_ENTRIES = 120
    private val cache = object : LinkedHashMap<WallTileBitmapKey, ImageBitmap>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<WallTileBitmapKey, ImageBitmap>?): Boolean {
            return size > MAX_ENTRIES
        }
    }

    fun getOrCreate(
        key: WallTileBitmapKey,
        density: Density,
        layoutDirection: LayoutDirection,
        variant: AlgerianTileVariant,
        tileEmptyColor: Color,
        accentColor: Color,
        borderColor: Color
    ): ImageBitmap {
        synchronized(cache) {
            cache[key]?.let { return it }
        }
        val bitmap = ImageBitmap(key.widthPx, key.heightPx)
        val targetCanvas = androidx.compose.ui.graphics.Canvas(bitmap)
        val drawScope = CanvasDrawScope()
        val size = Size(key.widthPx.toFloat(), key.heightPx.toFloat())
        val geom = WallTileGeometryCache.getOrCreate(size.width, size.height)
        drawScope.draw(
            density = density,
            layoutDirection = layoutDirection,
            canvas = targetCanvas,
            size = size
        ) {
            if (!key.solved) {
                drawUnsolvedTile(
                    geom = geom,
                    size = size,
                    isToday = key.isToday,
                    tileEmptyColor = tileEmptyColor,
                    accentColor = accentColor,
                    borderColor = borderColor
                )
            } else {
                drawSolvedTile(
                    geom = geom,
                    size = size,
                    variant = variant,
                    isToday = key.isToday,
                    tileStyle = key.tileStyle
                )
            }
        }
        synchronized(cache) {
            cache[key]?.let { return it }
            cache[key] = bitmap
        }
        return bitmap
    }
}

/** Precomputes and caches Wall tile bitmaps off the main thread for faster first scroll and tab open. */
fun prewarmWallTileBitmaps(
    widthPx: Int,
    heightPx: Int,
    density: Density,
    tileStyle: TileStyleId,
    variantIndices: IntRange
) {
    if (widthPx <= 0 || heightPx <= 0) return
    val w = widthPx.coerceAtLeast(1)
    val h = heightPx.coerceAtLeast(1)
    val count = ALGERIAN_TILE_VARIANTS.size
    for (idx in variantIndices) {
        val modIdx = idx.mod(count)
        val variant = ALGERIAN_TILE_VARIANTS[modIdx]
        val key = WallTileBitmapKey(
            variantIndex = modIdx,
            solved = true,
            isToday = false,
            tileStyle = tileStyle,
            widthPx = w,
            heightPx = h,
            tileEmptyArgb = 0,
            accentArgb = 0,
            borderArgb = 0
        )
        WallTileBitmapCache.getOrCreate(
            key = key,
            density = density,
            layoutDirection = LayoutDirection.Ltr,
            variant = variant,
            tileEmptyColor = Color.Transparent,
            accentColor = Color.Transparent,
            borderColor = Color.Transparent
        )
    }
}

private fun DrawScope.drawUnsolvedTile(
    geom: CachedTileGeometry,
    size: Size,
    isToday: Boolean,
    tileEmptyColor: Color,
    accentColor: Color,
    borderColor: Color
) {
    val s = geom.unit
    val c = geom.center
    drawRoundRect(
        color = tileEmptyColor.copy(alpha = if (isToday) 0.72f else 0.42f),
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = geom.cornerRadius
    )
    val borderStroke = if (isToday) {
        Stroke(width = (s * 0.036f).coerceAtLeast(1.5.dp.toPx()))
    } else {
        Stroke(
            width = (s * 0.022f).coerceAtLeast(1.dp.toPx()),
            pathEffect = geom.unsolvedDashEffect
        )
    }
    drawRoundRect(
        color = if (isToday) accentColor else borderColor,
        topLeft = geom.unsolvedTopLeft,
        size = geom.unsolvedSize,
        cornerRadius = geom.innerCornerRadius,
        style = borderStroke
    )
    drawCircle(
        color = borderColor.copy(alpha = 0.55f),
        radius = s * 0.34f,
        center = c,
        style = geom.unsolvedCircleStroke
    )
    drawPath(
        path = geom.unsolvedStarPath,
        color = if (isToday) accentColor.copy(alpha = 0.55f) else borderColor.copy(alpha = 0.65f),
        style = geom.unsolvedStarStroke
    )
    drawPath(
        path = geom.unsolvedDiamondPath,
        color = borderColor.copy(alpha = 0.45f),
        style = geom.unsolvedDiamondStroke
    )
}

private fun DrawScope.drawSolvedTile(
    geom: CachedTileGeometry,
    size: Size,
    variant: AlgerianTileVariant,
    isToday: Boolean,
    tileStyle: TileStyleId
) {
    val c = geom.center
    clipPath(geom.clipPath) {
        val vc = variant.colors

        drawRect(color = vc.tileField, topLeft = Offset.Zero, size = size)

        drawCornerOrnaments(
            geom = geom,
            shape = variant.cornerShape,
            primary = vc.cornerPrimary,
            secondary = vc.cornerSecondary,
            outline = AlgerianTilePalette.Navy,
            showOchrePip = variant.showOchreCornerPips
        )

        drawCircle(
            color = vc.bandBase,
            radius = geom.bandOuterR,
            center = c,
            style = Fill
        )
        drawCircle(
            color = AlgerianTilePalette.Navy,
            radius = geom.bandOuterR,
            center = c,
            style = geom.bandOuterStroke
        )

        if (tileStyle == TileStyleId.LATTICE) {
            drawRect(
                color = AlgerianTilePalette.Cream.copy(alpha = 0.25f),
                topLeft = geom.latticeTopLeft,
                size = geom.latticeSize,
                style = geom.latticeStroke
            )
        }

        for (i in 0 until 16) {
            val fillCol = if (i % 2 == 0) vc.lozengeA else vc.lozengeB
            val diamondPath = geom.lozengePaths[i]
            drawPath(diamondPath, color = fillCol, style = Fill)
            drawPath(diamondPath, color = AlgerianTilePalette.Navy, style = geom.lozengeStroke)
        }

        if (variant.showOchreCardinalDots) {
            for (q in 0 until 4) {
                val dot = geom.cardinalDotOffsets[q] ?: continue
                drawCircle(
                    color = AlgerianTilePalette.OchreAccent,
                    radius = geom.cardinalDotRadius,
                    center = dot
                )
            }
        }

        drawCircle(
            color = AlgerianTilePalette.Navy,
            radius = geom.bandInnerR,
            center = c,
            style = geom.bandInnerStroke
        )
        drawCircle(
            color = if (tileStyle == TileStyleId.ROSETTE) AlgerianTilePalette.Sand else vc.tileField,
            radius = geom.bandInnerR - geom.thin * 0.4f,
            center = c,
            style = Fill
        )

        drawPath(path = geom.solvedStarPath, color = AlgerianTilePalette.Cream, style = Fill)
        drawPath(path = geom.solvedStarPath, color = AlgerianTilePalette.Navy, style = geom.starStroke)

        when (variant.ringCount) {
            1 -> {
                drawCircle(
                    color = AlgerianTilePalette.Navy,
                    radius = geom.ringBaseR,
                    center = c,
                    style = geom.ringStroke1
                )
            }
            2 -> {
                drawCircle(
                    color = AlgerianTilePalette.Navy,
                    radius = geom.ringBaseR,
                    center = c,
                    style = geom.ringStroke1
                )
                drawCircle(
                    color = vc.lozengeA,
                    radius = geom.ringBaseR + geom.ringStep,
                    center = c,
                    style = geom.ringStroke2
                )
            }
            else -> {
                drawCircle(
                    color = AlgerianTilePalette.Navy,
                    radius = geom.ringBaseR + geom.ringStep * 1.15f,
                    center = c,
                    style = geom.ringStroke3Outer
                )
                drawCircle(
                    color = AlgerianTilePalette.Steel,
                    radius = geom.ringBaseR + geom.ringStep * 0.15f,
                    center = c,
                    style = geom.ringStroke2
                )
                drawCircle(
                    color = AlgerianTilePalette.Navy,
                    radius = geom.ringBaseR - geom.ringStep * 0.85f,
                    center = c,
                    style = geom.ringStroke3Inner
                )
            }
        }

        drawPath(path = geom.solvedDiamondPath, color = AlgerianTilePalette.Cobalt, style = Fill)
        drawPath(path = geom.solvedDiamondPath, color = AlgerianTilePalette.Navy, style = geom.centerDiamondStroke)

        drawCircle(
            color = vc.ringColor,
            radius = geom.innerRingRadius,
            center = c,
            style = geom.innerRingStroke
        )
        drawCircle(
            color = if (variant.index % 4 == 0) AlgerianTilePalette.OchreAccent else AlgerianTilePalette.Cream,
            radius = geom.centerDotRadius,
            center = c
        )

        drawRoundRect(
            color = if (isToday) AlgerianTilePalette.Amber else vc.frameStroke.copy(alpha = 0.72f),
            topLeft = geom.borderTopLeft,
            size = geom.borderSize,
            cornerRadius = geom.cornerRadius,
            style = if (isToday) geom.frameStrokeToday else geom.frameStrokeNormal
        )
    }
}

private class CornerTransform(val origin: Offset, val angleDeg: Float)

private class CachedTileGeometry(val width: Float, val height: Float) {
    val unit: Float = min(width, height)
    val center: Offset = Offset(width / 2f, height / 2f)
    val cornerRadius: CornerRadius = CornerRadius(unit * 0.14f, unit * 0.14f)
    val innerCornerRadius: CornerRadius = CornerRadius(unit * 0.12f, unit * 0.12f)
    val thin: Float = (unit * 0.018f).coerceAtLeast(0.8f)

    // Unsolved wireframe geometry
    val unsolvedInset: Float = unit * 0.03f
    val unsolvedSize: Size = Size(width - unsolvedInset * 2f, height - unsolvedInset * 2f)
    val unsolvedTopLeft: Offset = Offset(unsolvedInset, unsolvedInset)
    val unsolvedDashEffect: PathEffect = PathEffect.dashPathEffect(floatArrayOf(unit * 0.10f, unit * 0.07f))
    val unsolvedStarPath: Path = buildKhatamStarPath(center, unit * 0.25f)
    val unsolvedDiamondPath: Path = buildDiamondPath(center, unit * 0.10f)
    val unsolvedCircleStroke: Stroke = Stroke(width = (unit * 0.015f).coerceAtLeast(0.8f))
    val unsolvedStarStroke: Stroke = Stroke(width = (unit * 0.016f).coerceAtLeast(0.8f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val unsolvedDiamondStroke: Stroke = Stroke(width = (unit * 0.014f).coerceAtLeast(0.8f), cap = StrokeCap.Round)

    // Solved tile geometry
    val clipPath: Path = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = 0f,
                top = 0f,
                right = width,
                bottom = height,
                cornerRadius = cornerRadius
            )
        )
    }
    val bandOuterR: Float = unit * 0.435f
    val bandInnerR: Float = unit * 0.315f
    val bandMidR: Float = (bandOuterR + bandInnerR) * 0.5f
    val latticeTopLeft: Offset = Offset(unit * 0.06f, unit * 0.06f)
    val latticeSize: Size = Size(width - unit * 0.12f, height - unit * 0.12f)
    val borderInset: Float = thin * 0.5f
    val borderTopLeft: Offset = Offset(borderInset, borderInset)
    val borderSize: Size = Size(width - borderInset * 2f, height - borderInset * 2f)

    // Strokes
    val bandOuterStroke: Stroke = Stroke(width = thin * 0.9f)
    val latticeStroke: Stroke = Stroke(width = thin * 0.7f)
    val lozengeStroke: Stroke = Stroke(width = thin * 0.6f)
    val bandInnerStroke: Stroke = Stroke(width = thin * 0.85f)
    val starStroke: Stroke = Stroke(width = (unit * 0.021f).coerceAtLeast(1.0f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val ringStroke1: Stroke = Stroke(width = (unit * 0.012f).coerceAtLeast(0.75f))
    val ringStroke2: Stroke = Stroke(width = (unit * 0.012f).coerceAtLeast(0.75f) * 0.85f)
    val ringStroke3Outer: Stroke = Stroke(width = (unit * 0.012f).coerceAtLeast(0.75f) * 0.8f)
    val ringStroke3Inner: Stroke = Stroke(width = (unit * 0.012f).coerceAtLeast(0.75f) * 0.7f)
    val centerDiamondStroke: Stroke = Stroke(width = (unit * 0.016f).coerceAtLeast(0.8f), cap = StrokeCap.Round)
    val innerRingStroke: Stroke = Stroke(width = (unit * 0.013f).coerceAtLeast(0.75f))
    val frameStrokeNormal: Stroke = Stroke(width = thin * 1.15f)
    val frameStrokeToday: Stroke = Stroke(width = thin * 2.1f)
    val cornerStroke: Stroke = Stroke(width = (unit * 0.014f).coerceAtLeast(0.75f))
    val cornerDiamondStroke: Stroke = Stroke(width = (unit * 0.014f).coerceAtLeast(0.75f), cap = StrokeCap.Round)

    // 16 pre-rotated lozenge paths in final Canvas coordinates (no per-frame rotate/cos/sin/alloc)
    val lozengePaths: Array<Path> = Array(16) { i ->
        val angleRad = (i * 22.5f) * PI.toFloat() / 180f
        val cosR = cos(angleRad)
        val sinR = sin(angleRad)
        val px = center.x + cosR * bandMidR
        val py = center.y + sinR * bandMidR
        val hl = (bandOuterR - bandInnerR) * 0.44f
        val hw = hl * 0.54f
        Path().apply {
            moveTo(px - hl * cosR, py - hl * sinR)
            lineTo(px + hw * sinR, py - hw * cosR)
            lineTo(px + hl * cosR, py + hl * sinR)
            lineTo(px - hw * sinR, py + hw * cosR)
            close()
        }
    }

    // 4 precomputed cardinal ochre dot positions (i = 0, 4, 8, 12)
    val cardinalDotOffsets: Array<Offset?> = Array(4) { q ->
        val angleRad = (q * 90f) * PI.toFloat() / 180f
        val dotR = bandOuterR + unit * 0.028f
        val dx = center.x + cos(angleRad) * dotR
        val dy = center.y + sin(angleRad) * dotR
        if (dx in unit * 0.06f..(width - unit * 0.06f) && dy in unit * 0.06f..(height - unit * 0.06f)) {
            Offset(dx, dy)
        } else {
            null
        }
    }
    val cardinalDotRadius: Float = unit * 0.014f

    // Central star and diamond
    val solvedStarPath: Path = buildKhatamStarPath(center, unit * 0.278f)
    val diamondHalfDiag: Float = unit * 0.140f
    val ringBaseR: Float = unit * 0.168f
    val ringStep: Float = unit * 0.026f
    val solvedDiamondPath: Path = buildDiamondPath(center, diamondHalfDiag)
    val innerRingRadius: Float = diamondHalfDiag * 0.56f
    val centerDotRadius: Float = diamondHalfDiag * 0.16f

    // Corner transforms and reusable corner shape paths built around (0, 0)
    val corners: Array<CornerTransform> = arrayOf(
        CornerTransform(Offset.Zero, 0f),
        CornerTransform(Offset(width, 0f), 90f),
        CornerTransform(Offset(width, height), 180f),
        CornerTransform(Offset(0f, height), 270f)
    )
    val cornerPipOffset: Offset = Offset(unit * 0.072f, unit * 0.072f)
    val cornerPipRadius: Float = unit * 0.018f
    val quarterArchR: Float = unit * 0.19f
    val cornerDiamondOuter: Path = buildDiamondPath(Offset(unit * 0.095f, unit * 0.095f), unit * 0.072f)
    val cornerDiamondInner: Path = buildDiamondPath(Offset(unit * 0.095f, unit * 0.095f), unit * 0.036f)
    val steppedCornerPath: Path = Path().apply {
        val step1 = unit * 0.165f
        val step2 = unit * 0.105f
        moveTo(0f, 0f)
        lineTo(step1, 0f)
        lineTo(step1, step2 * 0.55f)
        lineTo(step2, step2 * 0.55f)
        lineTo(step2, step2)
        lineTo(step2 * 0.55f, step2)
        lineTo(step2 * 0.55f, step1)
        lineTo(0f, step1)
        close()
    }
    val triangleSpandrelOuter: Path = Path().apply {
        val leg = unit * 0.21f
        moveTo(0f, 0f)
        lineTo(leg, 0f)
        lineTo(0f, leg)
        close()
    }
    val triangleSpandrelInner: Path = Path().apply {
        val leg = unit * 0.21f * 0.55f
        moveTo(0f, 0f)
        lineTo(leg, 0f)
        lineTo(0f, leg)
        close()
    }
    val zelligePetalPath: Path = Path().apply {
        val span = unit * 0.175f
        moveTo(0f, 0f)
        quadraticTo(span * 0.95f, span * 0.15f, span, span)
        quadraticTo(span * 0.15f, span * 0.95f, 0f, 0f)
        close()
    }

    // Pre-translated corner paths for the 4 corners so no translate/rotate matrix push is needed
    val cornerOffsets: Array<Offset> = arrayOf(
        Offset.Zero,
        Offset(width, 0f),
        Offset(width, height),
        Offset(0f, height)
    )
    val cornerPipCenters: Array<Offset> = arrayOf(
        Offset(unit * 0.072f, unit * 0.072f),
        Offset(width - unit * 0.072f, unit * 0.072f),
        Offset(width - unit * 0.072f, height - unit * 0.072f),
        Offset(unit * 0.072f, height - unit * 0.072f)
    )
}

private fun buildDiamondPath(center: Offset, halfDiag: Float): Path = Path().apply {
    moveTo(center.x, center.y - halfDiag)
    lineTo(center.x + halfDiag, center.y)
    lineTo(center.x, center.y + halfDiag)
    lineTo(center.x - halfDiag, center.y)
    close()
}

private object WallTileGeometryCache {
    private const val MAX_ENTRIES = 16
    private val cache = object : LinkedHashMap<WallTileSizeKey, CachedTileGeometry>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<WallTileSizeKey, CachedTileGeometry>?): Boolean {
            return size > MAX_ENTRIES
        }
    }

    fun getOrCreate(width: Float, height: Float): CachedTileGeometry {
        val key = WallTileSizeKey(width.toInt().coerceAtLeast(1), height.toInt().coerceAtLeast(1))
        synchronized(cache) {
            cache[key]?.let { return it }
        }
        val built = CachedTileGeometry(width, height)
        synchronized(cache) {
            cache[key]?.let { return it }
            cache[key] = built
        }
        return built
    }
}

/** Precomputes and caches Wall tile geometry off the main thread for the given pixel size. */
fun prewarmWallTileGeometryCache(widthPx: Int, heightPx: Int) {
    if (widthPx > 0 && heightPx > 0) {
        WallTileGeometryCache.getOrCreate(widthPx.toFloat(), heightPx.toFloat())
    }
}

/**
 * Pure Canvas renderer for the zellige Wall tiles (never uses images).
 * Signature geometry:
 *  - Corner ornaments (5 distinct shapes)
 *  - Outer band of 16 small alternating lozenges between fine framing rings
 *  - Eight-pointed star (single closed 16-point path) in cream (#F2EBDF) with navy (#273550) outline
 *  - Central cobalt (#1F4E9E) diamond (square rotated 45°) with 1..3 thin concentric rings
 */
@Composable
fun AlgerianWallTileCanvas(
    variantIndex: Int,
    solved: Boolean,
    isToday: Boolean = false,
    tileStyle: TileStyleId = TileStyleId.KHATAM,
    modifier: Modifier = Modifier
) {
    val themeColors = NejmaTheme.colors
    val variant = ALGERIAN_TILE_VARIANTS[variantIndex.mod(ALGERIAN_TILE_VARIANTS.size)]

    Canvas(modifier = modifier.fillMaxSize()) {
        val wPx = size.width.toInt()
        val hPx = size.height.toInt()
        if (wPx <= 0 || hPx <= 0) return@Canvas
        val key = if (!solved) {
            WallTileBitmapKey(
                variantIndex = -1,
                solved = false,
                isToday = isToday,
                tileStyle = TileStyleId.KHATAM,
                widthPx = wPx,
                heightPx = hPx,
                tileEmptyArgb = themeColors.tileEmpty.toArgb(),
                accentArgb = themeColors.accent.toArgb(),
                borderArgb = themeColors.borderSubtle.toArgb()
            )
        } else {
            WallTileBitmapKey(
                variantIndex = variant.index,
                solved = true,
                isToday = isToday,
                tileStyle = tileStyle,
                widthPx = wPx,
                heightPx = hPx,
                tileEmptyArgb = 0,
                accentArgb = 0,
                borderArgb = 0
            )
        }
        val bitmap = WallTileBitmapCache.getOrCreate(
            key = key,
            density = this,
            layoutDirection = layoutDirection,
            variant = variant,
            tileEmptyColor = themeColors.tileEmpty,
            accentColor = themeColors.accent,
            borderColor = themeColors.borderSubtle
        )
        drawImage(
            image = bitmap,
            dstSize = IntSize(wPx, hPx)
        )
    }
}

/** Draws the 4 matching corner ornaments using cached geometry paths. */
private fun DrawScope.drawCornerOrnaments(
    geom: CachedTileGeometry,
    shape: WallTileCornerShape,
    primary: Color,
    secondary: Color,
    outline: Color,
    showOchrePip: Boolean
) {
    if (shape == WallTileCornerShape.QUARTER_ARCH) {
        val r = geom.quarterArchR
        val innerR = r * 0.56f
        for (i in 0 until 4) {
            val origin = geom.cornerOffsets[i]
            drawCircle(color = primary, radius = r, center = origin)
            drawCircle(color = outline, radius = r, center = origin, style = geom.cornerStroke)
            drawCircle(color = secondary, radius = innerR, center = origin)
            if (showOchrePip) {
                drawCircle(
                    color = AlgerianTilePalette.OchreAccent,
                    radius = geom.cornerPipRadius,
                    center = geom.cornerPipCenters[i]
                )
            }
        }
        return
    }

    for (i in 0 until 4) {
        val ct = geom.corners[i]
        val origin = ct.origin
        val angleDeg = ct.angleDeg
        rotate(angleDeg, pivot = origin) {
            val ctx = drawContext.canvas
            ctx.save()
            ctx.translate(origin.x, origin.y)
            when (shape) {
                WallTileCornerShape.CORNER_DIAMOND -> {
                    drawPath(geom.cornerDiamondOuter, color = primary, style = Fill)
                    drawPath(geom.cornerDiamondOuter, color = outline, style = geom.cornerDiamondStroke)
                    drawPath(geom.cornerDiamondInner, color = secondary, style = Fill)
                }
                WallTileCornerShape.STEPPED_CORNER -> {
                    drawPath(geom.steppedCornerPath, color = primary, style = Fill)
                    drawPath(geom.steppedCornerPath, color = outline, style = geom.cornerStroke)
                }
                WallTileCornerShape.TRIANGLE_SPANDREL -> {
                    drawPath(geom.triangleSpandrelOuter, color = primary, style = Fill)
                    drawPath(geom.triangleSpandrelOuter, color = outline, style = geom.cornerStroke)
                    drawPath(geom.triangleSpandrelInner, color = secondary, style = Fill)
                }
                WallTileCornerShape.ZELLIGE_PETAL -> {
                    drawPath(geom.zelligePetalPath, color = primary, style = Fill)
                    drawPath(geom.zelligePetalPath, color = outline, style = geom.cornerStroke)
                }
                WallTileCornerShape.QUARTER_ARCH -> Unit
            }
            ctx.restore()
            if (showOchrePip) {
                drawCircle(
                    color = AlgerianTilePalette.OchreAccent,
                    radius = geom.cornerPipRadius,
                    center = Offset(origin.x + geom.cornerPipOffset.x, origin.y + geom.cornerPipOffset.y)
                )
            }
        }
    }
}
