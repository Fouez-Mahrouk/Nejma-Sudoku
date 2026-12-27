package com.nejma.sudoku.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import kotlin.math.abs

/**
 * Shows a Back button once the player has scrolled far from the top of [content].
 * It gets its own strip under the content, so it never covers anything.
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
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // Scroll left over while pulling down means the top has been reached
                travelled = if (available.y > 0f) 0f else travelled + abs(consumed.y)
                return Offset.Zero
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth().nestedScroll(connection)) { content() }
        AnimatedVisibility(visible = travelled > threshold) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .then(if (aboveSystemBar) Modifier.navigationBarsPadding() else Modifier)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Surface(shape = CircleShape, color = colors.card, border = BorderStroke(1.dp, colors.accent)) {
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
}
