package com.nejma.sudoku.ui.theme

import androidx.compose.ui.graphics.Color

// Core Nejma Design Tokens (zellige palette)
val ParchmentBg = Color(0xFFFAF7F0)
val ParchmentCard = Color(0xFFFFFCF6)
val ParchmentElevated = Color(0xFFECE2CE)
val InkText = Color(0xFF1B1710)
val InkSecondary = Color(0xFF6B6150)
val ZelligeBrown = Color(0xFF94581E)
val ZelligeCobalt = Color(0xFF1F4E9E)
val SoftErrorLight = Color(0xFFA63A2B)
val SoftSuccessLight = Color(0xFF286646)

val ObsidianBg = Color(0xFF0B0A08)
val ObsidianCard = Color(0xFF16130E)
val ObsidianElevated = Color(0xFF221D15)
val WarmIvoryText = Color(0xFFF6F0E4)
val WarmMutedText = Color(0xFFB8AD98)
val ZelligeAmber = Color(0xFFFFC233)
val OnZelligeAmber = Color(0xFF1A1200)
val ZelligeCobaltDark = Color(0xFF7FA8FF)
val SoftErrorDark = Color(0xFFFF8F7D)
val SoftSuccessDark = Color(0xFF78D0A0)
val ImportSuccessText = Color(0xFF1B5E20)
val ImportSuccessBg = Color(0xFFE8F5E9)

// Unlockable prize theme accent palettes (keeps background/card true to Nejma identity)
enum class ThemePrizeId(
    val title: String,
    val cost: Int,
    val lightAccent: Color,
    val lightCobalt: Color,
    val darkAccent: Color,
    val darkCobalt: Color
) {
    CLASSIC("Zellige Classic", 0, ZelligeBrown, ZelligeCobalt, ZelligeAmber, ZelligeCobaltDark),
    TERRACOTTA("Atlas Terracotta", 180, Color(0xFF9D3F2A), Color(0xFF226160), Color(0xFFFF966B), Color(0xFF6FD0C9)),
    CASBAH("Casbah Emerald", 300, Color(0xFF1E6648), Color(0xFF254D8E), Color(0xFF6FE0AA), Color(0xFF88B4FF)),
    SAFFRON("Oran Saffron", 450, Color(0xFF8B5E00), Color(0xFF4A3D8F), Color(0xFFFFD15C), Color(0xFFB5A7FF))
}

/** Semantic palette exposed through CompositionLocal so every component stays 100% theme-aware. */
data class NejmaColors(
    val background: Color,
    val card: Color,
    val cardElevated: Color,
    val text: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val cobalt: Color,
    val onCobalt: Color,
    val error: Color,
    val errorContainer: Color,
    val success: Color,
    val gridLine: Color,
    val boxLine: Color,
    val boardSurface: Color,
    val peerHighlight: Color,
    val sameDigitHighlight: Color,
    val selectedCellFill: Color,
    val borderSubtle: Color,
    val tileEmpty: Color,
    val isDark: Boolean,
    val isHighContrast: Boolean
)
