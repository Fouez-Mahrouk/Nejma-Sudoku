package com.nejma.sudoku.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** Fixed natural colours (wood, glass, zellij): one set for daylight, one for night. */
internal class DoorPalette(
    val wood: Color, val woodLight: Color, val woodDark: Color,
    val glass: Color, val glassGap: Color,
    val tileMain: Color, val tileAccent: Color,
    val plaster: Color, val stone: Color, val doorway: Color
)

internal val LightDoorPalette = DoorPalette(
    wood = Color(0xFFA0662F), woodLight = Color(0xFFD29A58), woodDark = Color(0xFF5E3717),
    glass = Color(0xFF1F3F8F), glassGap = Color(0xFF1F6B4A),
    tileMain = Color(0xFF1E4C9A), tileAccent = Color(0xFFD9A62E),
    plaster = Color(0xFFF6F1E6), stone = Color(0xFFB9B1A2), doorway = Color(0xFF2A1A0E)
)

/** At night the wall turns deep blue, the wood darkens and the fanlight glows. */
internal val DarkDoorPalette = DoorPalette(
    wood = Color(0xFF6B4223), woodLight = Color(0xFFB98A4C), woodDark = Color(0xFF33200F),
    glass = Color(0xFFE0A53A), glassGap = Color(0xFF17695A),
    tileMain = Color(0xFF3F74C4), tileAccent = Color(0xFFE0A53A),
    plaster = Color(0xFF171B26), stone = Color(0xFF4A4740), doorway = Color(0xFF120B06)
)

private val Brass = Color(0xFFF0CB62)

private fun polar(c: Offset, r: Float, degrees: Float): Offset {
    val a = degrees * 0.017453292f
    return Offset(c.x + r * cos(a), c.y + r * sin(a))
}

private fun polygon(points: List<Offset>): Path = Path().apply {
    points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
    close()
}

/** Eight-pointed star made of two overlapping squares. */
private fun star8(c: Offset, r: Float): Path =
    polygon((0 until 16).map { polar(c, if (it % 2 == 0) r else r * 0.765f, it * 22.5f) })

private fun archPath(left: Float, right: Float, springY: Float, bottom: Float): Path {
    val radius = (right - left) / 2f
    return Path().apply {
        moveTo(left, bottom)
        lineTo(left, springY)
        arcTo(Rect(left, springY - radius, right, springY + radius), 180f, 180f, false)
        lineTo(right, bottom)
        close()
    }
}

/** One door filling the whole space; each leaf opens on its own. */
internal fun DrawScope.drawZellijDoor(
    p: DoorPalette,
    openLeft: Float,
    openRight: Float,
    topInset: Float = 0f // room for the camera notch: the wall fills it, the arch starts below
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val hair = 0.8.dp.toPx()

    // Whitewashed wall
    drawRect(p.plaster, Offset.Zero, Size(w, h))

    // Zellij bands on both sides and along the plinth
    val band = w * 0.12f
    val plinth = minOf(h * 0.06f, w * 0.085f)
    drawTileColumn(p, w * 0.02f, band, h * 0.012f, h - plinth - h * 0.012f)
    drawTileColumn(p, w * 0.98f - band, band, h * 0.012f, h - plinth - h * 0.012f)
    val tile = plinth * 0.8f
    val count = (w * 0.96f / tile).toInt().coerceAtLeast(1)
    val step = w * 0.96f / count
    for (i in 0 until count) {
        val c = Offset(w * 0.02f + step * (i + 0.5f), h - plinth * 0.55f)
        drawPath(star8(c, tile * 0.48f), if (i % 2 == 0) p.tileMain else p.tileAccent)
        drawCircle(p.plaster, tile * 0.14f, c)
    }

    val left = w * 0.17f
    val right = w * 0.83f
    val cx = w / 2f
    val radius = (right - left) / 2f
    val springY = topInset + h * 0.02f + radius
    val bottom = h - plinth - h * 0.012f

    // Wooden frame
    val frame = archPath(left, right, springY, bottom)
    drawPath(frame, p.wood)
    drawPath(frame, p.woodDark, style = Stroke(hair * 2f))

    // Fanlight: coloured glass with radiating wooden ribs
    val hub = Offset(cx, springY)
    val glassR = radius * 0.89f
    val glass = archPath(cx - glassR, cx + glassR, springY, springY)
    drawPath(glass, p.glassGap)
    clipPath(glass) {
        for (i in 0 until 7) {
            val a = 180f + 180f / 7f * (i + 0.5f)
            val petal = polygon(
                listOf(
                    polar(hub, glassR * 0.30f, a - 7f), polar(hub, glassR * 0.70f, a - 10.5f),
                    polar(hub, glassR * 0.93f, a), polar(hub, glassR * 0.70f, a + 10.5f),
                    polar(hub, glassR * 0.30f, a + 7f)
                )
            )
            drawPath(petal, p.glass)
            drawPath(petal, p.woodLight, style = Stroke(hair * 1.6f))
        }
        for (i in 0..7) {
            val a = 180f + 180f / 7f * i
            drawLine(p.woodLight, hub, polar(hub, glassR, a), hair * 1.2f)
        }
        val sun = star8(hub, glassR * 0.34f)
        drawPath(sun, p.wood)
        drawPath(sun, p.woodLight, style = Stroke(hair * 1.4f))
    }
    drawPath(glass, p.woodLight, style = Stroke(hair * 2.5f))

    // Transom beam
    val beam = h * 0.028f
    drawRect(p.wood, Offset(left, springY), Size(right - left, beam))
    drawLine(p.woodLight, Offset(left, springY + hair), Offset(right, springY + hair), hair)
    drawLine(p.woodDark, Offset(left, springY + beam), Offset(right, springY + beam), hair * 2f)

    // Doorway and the two leaves
    val inset = radius * 0.09f
    val top = springY + beam
    val dl = left + inset
    val dr = right - inset
    drawRect(p.doorway, Offset(dl, top), Size(dr - dl, bottom - top))
    val midY = (top + bottom) / 2f
    fun scaleFor(open: Float) = (1f - open * 0.92f).coerceIn(0.05f, 1f)
    val handleTop = top + (bottom - top) * 0.55f
    val handleSize = Size(w * 0.018f, w * 0.1f)
    fun handle(x: Float) = drawRoundRect(Brass, Offset(x, handleTop), handleSize, CornerRadius(w * 0.009f))
    withTransform({ scale(scaleFor(openLeft), 1f, Offset(dl, midY)) }) {
        drawLeaf(p, Rect(dl, top, cx, bottom))
        handle(cx - w * 0.04f)
    }
    withTransform({ scale(scaleFor(openRight), 1f, Offset(dr, midY)) }) {
        drawLeaf(p, Rect(cx, top, dr, bottom))
        handle(cx + w * 0.022f)
    }

    // Stone threshold
    drawRect(p.stone, Offset(left - w * 0.01f, bottom), Size(right - left + w * 0.02f, h * 0.012f))
}

private fun DrawScope.drawTileColumn(p: DoorPalette, x: Float, width: Float, top: Float, bottom: Float) {
    val hair = 0.8.dp.toPx()
    drawLine(p.tileMain, Offset(x, top), Offset(x, bottom), hair * 1.5f)
    drawLine(p.tileMain, Offset(x + width, top), Offset(x + width, bottom), hair * 1.5f)
    val count = ((bottom - top) / width).toInt().coerceAtLeast(1)
    val step = (bottom - top) / count
    clipRect(x, top, x + width, bottom) {
        for (i in 0..count) {
            val edge = Offset(x + width / 2f, top + step * i)
            if (i > 0 && i < count) drawPath(star8(edge, width * 0.17f), p.tileAccent)
            if (i == count) continue
            val c = Offset(x + width / 2f, top + step * (i + 0.5f))
            drawPath(star8(c, width * 0.40f), p.tileMain)
            drawPath(star8(c, width * 0.24f), p.plaster)
            drawPath(star8(c, width * 0.13f), p.tileAccent)
        }
    }
}

private fun DrawScope.drawLeaf(p: DoorPalette, r: Rect) {
    val hair = 0.8.dp.toPx()
    drawRect(p.wood, r.topLeft, r.size)
    drawRect(p.woodDark, r.topLeft, r.size, style = Stroke(hair * 1.5f))

    val pad = r.width * 0.10f
    val panel = Rect(r.left + pad, r.top + pad, r.right - pad, r.bottom - r.height * 0.14f)
    drawRect(p.woodDark, panel.topLeft, panel.size)

    // Taller doors get more star panels rather than stretched ones.
    val rows = (panel.height / (panel.width * 0.9f) + 0.5f).toInt().coerceIn(3, 6)
    val cell = panel.height / rows
    val half = panel.width / 2f
    val starR = minOf(half, cell / 2f) * 0.62f
    val cxLeaf = panel.left + half

    fun groove(a: Offset, b: Offset) {
        drawLine(p.woodLight, a, b, hair * 2.2f)
        drawLine(p.woodDark, a, b, hair * 0.5f)
    }

    clipRect(panel.left, panel.top, panel.right, panel.bottom) {
        for (row in 0 until rows) {
            val c = Offset(cxLeaf, panel.top + cell * (row + 0.5f))
            // strapwork from the star points to the cell edges and corners
            for (k in 0 until 8) {
                val a = k * 45f
                val dx = if (k in 3..5) -half else if (k == 2 || k == 6) 0f else half
                val dy = if (k in 1..3) cell / 2f else if (k == 0 || k == 4) 0f else -cell / 2f
                groove(polar(c, starR, a), Offset(c.x + dx, c.y + dy))
            }
            val outer = star8(c, starR)
            drawPath(outer, p.wood)
            drawPath(outer, p.woodLight, style = Stroke(hair * 1.6f))
            drawPath(star8(c, starR * 0.45f), p.woodLight)
        }
        // shared small stars where four cells meet
        for (row in 0..rows) {
            for (x in listOf(panel.left, panel.right)) {
                val c = Offset(x, panel.top + cell * row)
                drawPath(star8(c, starR * 0.55f), p.wood)
                drawPath(star8(c, starR * 0.55f), p.woodLight, style = Stroke(hair))
            }
            drawPath(star8(Offset(cxLeaf, panel.top + cell * row), starR * 0.3f), p.woodLight)
        }
    }
    drawRect(p.woodLight, panel.topLeft, panel.size, style = Stroke(hair * 1.5f))
}
