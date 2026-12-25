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
import androidx.compose.ui.graphics.Color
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
import com.nejma.sudoku.ui.theme.FigtreeFontFamily
import com.nejma.sudoku.ui.theme.FrauncesFontFamily
import com.nejma.sudoku.ui.theme.NejmaTheme
import kotlinx.coroutines.launch

/** Tracks exposed by the two-door Academy entrance. */
enum class AcademyTrack {
    REGULAR,
    KILLER
}

/** Academy entrance: two Algerian zellij doors, Regular above Killer. */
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
        val gapBetweenDoors = 28.dp
        val labelAndPaddingPerDoor = 58.dp
        val availableForDoors = maxHeight - gapBetweenDoors - labelAndPaddingPerDoor * 2
        val doorHeight = (availableForDoors / 2f).coerceIn(100.dp, 230.dp)
        val doorWidth = minOf(doorHeight * 0.74f, maxWidth)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(gapBetweenDoors, Alignment.CenterVertically)
        ) {
            AcademyDoorItem(
                label = stringResource(R.string.mode_regular),
                mastered = regularMastered,
                total = regularTotal,
                doorColor = colors.accent,
                palette = RegularDoorPalette,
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
                palette = KillerDoorPalette,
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
    palette: DoorPalette,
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
            drawZellijDoor(
                p = palette,
                outline = if (isLastUsed) doorColor else null,
                openProgress = openProgress
            )
        }
    }
}
