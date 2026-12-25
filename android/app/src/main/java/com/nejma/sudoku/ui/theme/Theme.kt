package com.nejma.sudoku.ui.theme

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

val LocalNejmaColors = staticCompositionLocalOf<NejmaColors> {
    buildNejmaColors(dark = false, highContrast = false, prize = ThemePrizeId.CLASSIC)
}

object NejmaTheme {
    val colors: NejmaColors
        @Composable
        @ReadOnlyComposable
        get() = LocalNejmaColors.current
}

private fun buildNejmaColors(
    dark: Boolean,
    highContrast: Boolean,
    prize: ThemePrizeId
): NejmaColors {
    return if (dark) {
        NejmaColors(
            background = if (highContrast) Color.Black else ObsidianBg,
            card = if (highContrast) Color(0xFF0E0E0E) else ObsidianCard,
            cardElevated = if (highContrast) Color(0xFF1A1A1A) else ObsidianElevated,
            text = if (highContrast) Color.White else WarmIvoryText,
            textSecondary = if (highContrast) Color(0xFFE0E0E0) else WarmMutedText,
            accent = prize.darkAccent,
            onAccent = OnZelligeAmber,
            cobalt = prize.darkCobalt,
            onCobalt = Color(0xFF08142E),
            error = if (highContrast) Color(0xFFFFA59A) else SoftErrorDark,
            errorContainer = if (highContrast) Color(0xFF4B140E) else Color(0xFF331B16),
            success = SoftSuccessDark,
            gridLine = if (highContrast) Color(0xFF8A8A8A) else Color(0xFF3B3429),
            boxLine = if (highContrast) Color.White else Color(0xFF8E7E63),
            boardSurface = if (highContrast) Color.Black else Color(0xFF12100C),
            peerHighlight = if (highContrast) Color(0xFF1F2638) else prize.darkCobalt.copy(alpha = 0.11f),
            sameDigitHighlight = if (highContrast) Color(0xFF3B2F0B) else prize.darkAccent.copy(alpha = 0.22f),
            selectedCellFill = if (highContrast) Color(0xFF473706) else prize.darkAccent.copy(alpha = 0.18f),
            borderSubtle = if (highContrast) Color.White else Color(0xFF2B251B),
            tileEmpty = if (highContrast) Color(0xFF262626) else Color(0xFF201C14),
            isDark = true,
            isHighContrast = highContrast
        )
    } else {
        NejmaColors(
            background = if (highContrast) Color.White else ParchmentBg,
            card = if (highContrast) Color(0xFFF6F6F6) else ParchmentCard,
            cardElevated = if (highContrast) Color(0xFFEBEBEB) else ParchmentElevated,
            text = if (highContrast) Color.Black else InkText,
            textSecondary = if (highContrast) Color(0xFF262626) else InkSecondary,
            accent = prize.lightAccent,
            onAccent = Color.White,
            cobalt = prize.lightCobalt,
            onCobalt = Color.White,
            error = if (highContrast) Color(0xFF8F1108) else SoftErrorLight,
            errorContainer = if (highContrast) Color(0xFFFFDAD6) else Color(0xFFF5DDD6),
            success = SoftSuccessLight,
            gridLine = if (highContrast) Color(0xFF666666) else Color(0xFFCBBFA8),
            boxLine = if (highContrast) Color.Black else Color(0xFF5D503C),
            boardSurface = if (highContrast) Color.White else Color(0xFFFFFCF6),
            peerHighlight = if (highContrast) Color(0xFFE5ECFF) else prize.lightCobalt.copy(alpha = 0.08f),
            sameDigitHighlight = if (highContrast) Color(0xFFFFE7C8) else prize.lightAccent.copy(alpha = 0.16f),
            selectedCellFill = if (highContrast) Color(0xFFFFDFB8) else prize.lightAccent.copy(alpha = 0.13f),
            borderSubtle = if (highContrast) Color.Black else Color(0xFFDCD2BC),
            tileEmpty = if (highContrast) Color(0xFFE3E3E3) else Color(0xFFE6DCC8),
            isDark = false,
            isHighContrast = highContrast
        )
    }
}

private val NejmaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun NejmaAppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    highContrast: Boolean = false,
    prizeTheme: ThemePrizeId = ThemePrizeId.CLASSIC,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val nc = buildNejmaColors(dark = isDark, highContrast = highContrast, prize = prizeTheme)
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = nc.accent,
            onPrimary = nc.onAccent,
            secondary = nc.cobalt,
            onSecondary = nc.onCobalt,
            background = nc.background,
            onBackground = nc.text,
            surface = nc.card,
            onSurface = nc.text,
            surfaceVariant = nc.cardElevated,
            onSurfaceVariant = nc.textSecondary,
            outline = nc.borderSubtle,
            error = nc.error,
            errorContainer = nc.errorContainer
        )
    } else {
        lightColorScheme(
            primary = nc.accent,
            onPrimary = nc.onAccent,
            secondary = nc.cobalt,
            onSecondary = nc.onCobalt,
            background = nc.background,
            onBackground = nc.text,
            surface = nc.card,
            onSurface = nc.text,
            surfaceVariant = nc.cardElevated,
            onSurfaceVariant = nc.textSecondary,
            outline = nc.borderSubtle,
            error = nc.error,
            errorContainer = nc.errorContainer
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            var ctx = view.context
            while (ctx is ContextWrapper && ctx !is Activity) {
                ctx = ctx.baseContext
            }
            val window = (ctx as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalNejmaColors provides nc) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NejmaTypography,
            shapes = NejmaShapes,
            content = content
        )
    }
}
