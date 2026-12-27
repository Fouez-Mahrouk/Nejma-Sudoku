package com.nejma.sudoku.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nejma.sudoku.R
import com.nejma.sudoku.ui.theme.NejmaTheme
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Floats a round Back button over [content] once the player has scrolled far from the top.
 * It fades while the page is moving and turns solid again when the page is still.
 */
@Composable
fun ScrollBack(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    aboveSystemBar: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = NejmaTheme.colors
    val threshold = with(LocalDensity.current) { 500.dp.toPx() }
    var travelled by remember { mutableFloatStateOf(0f) }
    var scrollTick by remember { mutableIntStateOf(0) }
    var moving by remember { mutableStateOf(false) }
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y != 0f) scrollTick++
                // Scroll left over while pulling down means the top has been reached
                travelled = if (available.y > 0f) 0f else travelled + abs(consumed.y)
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(scrollTick) {
        if (scrollTick == 0) return@LaunchedEffect
        moving = true
        delay(220)
        moving = false
    }
    val strength by animateFloatAsState(
        targetValue = if (moving) 0.2f else 1f,
        animationSpec = tween(durationMillis = 350),
        label = "back_button_fade"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().nestedScroll(connection)) { content() }
        AnimatedVisibility(
            visible = travelled > threshold,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .then(if (aboveSystemBar) Modifier.navigationBarsPadding() else Modifier)
                .padding(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colors.card,
                border = BorderStroke(1.dp, colors.accent),
                modifier = Modifier.alpha(strength)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("floating_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = colors.text
                    )
                }
            }
        }
    }
}
