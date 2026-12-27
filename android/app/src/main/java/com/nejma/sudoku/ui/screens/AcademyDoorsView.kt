package com.nejma.sudoku.ui.screens

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.nejma.sudoku.R
import com.nejma.sudoku.ui.theme.NejmaTheme
import kotlinx.coroutines.launch

/** Tracks behind the two wings of the Academy door. */
enum class AcademyTrack {
    REGULAR,
    KILLER
}

/**
 * Academy entrance: one full-screen door. The left wing opens Regular, the right wing Killer.
 * No names are shown; screen readers still hear them.
 */
@Composable
fun AcademyDoorsView(
    regularMastered: Int,
    regularTotal: Int,
    killerMastered: Int,
    killerTotal: Int,
    reducedMotion: Boolean,
    onOpenTrack: (AcademyTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val regularOpen = remember { Animatable(0f) }
    val killerOpen = remember { Animatable(0f) }
    var isOpening by remember { mutableStateOf(false) }
    val palette = if (NejmaTheme.colors.background.luminance() < 0.5f) DarkDoorPalette else LightDoorPalette
    val regularName = stringResource(R.string.cd_academy_door, stringResource(R.string.mode_regular), regularMastered, regularTotal)
    val killerName = stringResource(R.string.cd_academy_door, stringResource(R.string.mode_killer), killerMastered, killerTotal)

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

    // Height of the notification bar or camera notch, whichever is taller
    val density = LocalDensity.current
    val topInset = WindowInsets.statusBars.union(WindowInsets.displayCutout).getTop(density).toFloat()

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawZellijDoor(palette, openLeft = regularOpen.value, openRight = killerOpen.value, topInset = topInset)
        }
        // The wings must not swap sides in right-to-left languages.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(role = Role.Button) { triggerOpen(AcademyTrack.REGULAR) }
                        .semantics { contentDescription = regularName }
                        .testTag("academy_door_regular")
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(role = Role.Button) { triggerOpen(AcademyTrack.KILLER) }
                        .semantics { contentDescription = killerName }
                        .testTag("academy_door_killer")
                )
            }
        }
    }
}
