package com.nejma.sudoku.ui.screens

import com.nejma.sudoku.data.NejmaStore
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import android.content.Intent
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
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

/** Closes the app and opens it again, so right-to-left and left-to-right are rebuilt cleanly. */
private fun restartApp(context: Context) {
    NejmaStore.flushToDisk(context)
    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
    context.startActivity(Intent.makeRestartActivityTask(launch.component))
    Runtime.getRuntime().exit(0)
}

/** Language menu with a "restart the app?" confirmation. */
@Composable
fun LanguageSetting() {
    val context = LocalContext.current
    val colors = NejmaTheme.colors
    val current = AppLanguage.get(context)
    var menuOpen by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<String?>(null) }
    val systemLabel = stringResource(R.string.language_system)
    val currentLabel = AppLanguage.CHOICES.firstOrNull { it.first == current }?.second ?: systemLabel

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.language_title), style = MaterialTheme.typography.labelLarge, color = colors.text)
        Box {
            OutlinedButton(
                onClick = { menuOpen = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("language_menu")
            ) {
                Text(currentLabel + "  \u25BE", color = colors.text)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                // Each language is written in its own script, so it can be found from any language
                AppLanguage.CHOICES.forEach { (tag, ownName) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                ownName ?: systemLabel,
                                fontWeight = if (tag == current) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            menuOpen = false
                            if (tag != current) pending = tag
                        },
                        modifier = Modifier.testTag("language_item_$tag")
                    )
                }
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
                    restartApp(context)
                }) { Text(stringResource(R.string.language_reload_yes), color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(stringResource(R.string.action_cancel), color = colors.text) }
            }
        )
    }
}
