package com.nejma.sudoku.data

import androidx.compose.ui.text.font.FontFamily
import com.nejma.sudoku.ui.theme.FigtreeFontFamily
import com.nejma.sudoku.ui.theme.NotoSansArabicFontFamily
import com.nejma.sudoku.ui.theme.NotoSansTifinaghFontFamily

/**
 * Display numeral/symbol sets for Sudoku board cells, pencil notes, and number pad.
 * Completely independent of the device or app locale.
 */
enum class DigitStyle(
    val label: String,
    val glyphs: List<String>
) {
    LATIN(
        label = "1–9",
        glyphs = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9")
    ),
    PERSIAN(
        label = "Persian",
        // Distinct Unicode digits for 4 (U+06F4), 5 (U+06F5), and 6 (U+06F6)
        glyphs = listOf("۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹")
    ),
    LETTERS(
        label = "A–I",
        glyphs = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I")
    ),
    TIFINAGH(
        label = "Tifinagh",
        glyphs = listOf("ⴰ", "ⴱ", "ⴳ", "ⴷ", "ⴼ", "ⵀ", "ⵉ", "ⵎ", "ⵙ")
    );

    /** Returns the visual glyph for a logical Sudoku digit (1..9). */
    fun formatDigit(digit: Int): String =
        if (digit in 1..9) glyphs[digit - 1] else digit.toString()

    /** Compact preview string highlighting the full 1..9 (including distinct 4-5-6) sequence. */
    fun previewString(): String = glyphs.joinToString(" ")

    /** Returns the bundled font family guaranteed to contain all 9 glyphs with zero tofu boxes. */
    fun fontFamily(): FontFamily = when (this) {
        LATIN, LETTERS -> FigtreeFontFamily
        PERSIAN -> NotoSansArabicFontFamily
        TIFINAGH -> NotoSansTifinaghFontFamily
    }
}
