package com.nejma.sudoku.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.nejma.sudoku.ui.components.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.nejma.sudoku.R
import com.nejma.sudoku.data.AppLanguage
import com.nejma.sudoku.ui.theme.NejmaTheme

/** Boards and number pads must never mirror in right-to-left languages. */
@Composable
fun KeepLeftToRight(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Language chips with a "reload the app?" confirmation. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguageSetting() {
    val context = LocalContext.current
    val colors = NejmaTheme.colors
    val current = AppLanguage.get(context)
    var pending by remember { mutableStateOf<String?>(null) }
    val systemLabel = stringResource(R.string.language_system)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.language_title), style = MaterialTheme.typography.labelLarge, color = colors.text)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppLanguage.CHOICES.forEach { (tag, ownName) ->
                FilterChip(
                    selected = tag == current,
                    onClick = { if (tag != current) pending = tag },
                    label = { Text(ownName ?: systemLabel) },
                    modifier = Modifier.testTag("language_chip_$tag")
                )
            }
        }
    }

    pending?.let { tag ->
        AlertDialog(
            onDismissRequest = { pending = null },
            containerColor = colors.card,
            title = { Text(stringResource(R.string.language_reload_title), color = colors.text) },
            text = { Text(stringResource(R.string.language_reload_body), color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    AppLanguage.set(context, tag)
                    context.findActivity()?.recreate()
                }) { Text(stringResource(R.string.language_reload_yes), color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(stringResource(R.string.action_cancel), color = colors.text) }
            }
        )
    }
}
