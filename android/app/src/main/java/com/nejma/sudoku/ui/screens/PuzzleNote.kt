package com.nejma.sudoku.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.nejma.sudoku.ui.components.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.nejma.sudoku.R
import com.nejma.sudoku.data.MAX_NOTE_CHARS
import com.nejma.sudoku.ui.theme.NejmaTheme

/** The note button of one puzzle, with its ask, edit and delete dialogs. */
@Composable
fun PuzzleNoteButton(puzzleId: String, note: String, onSave: (String) -> Unit) {
    val colors = NejmaTheme.colors
    val context = LocalContext.current
    var asking by rememberSaveable(puzzleId) { mutableStateOf(false) }
    var editing by rememberSaveable(puzzleId) { mutableStateOf(false) }
    var draft by rememberSaveable(puzzleId) { mutableStateOf("") }
    var confirmingDelete by remember(puzzleId) { mutableStateOf(false) }
    val savedText = stringResource(R.string.note_saved)
    val deletedText = stringResource(R.string.note_deleted)
    val hasNote = note.isNotEmpty()

    fun openEditor() {
        draft = note
        confirmingDelete = false
        asking = false
        editing = true
    }

    IconButton(
        onClick = { if (hasNote) openEditor() else asking = true },
        modifier = Modifier.testTag("note_button")
    ) {
        Icon(
            imageVector = if (hasNote) Icons.Filled.StickyNote2 else Icons.Outlined.StickyNote2,
            contentDescription = stringResource(if (hasNote) R.string.cd_open_note else R.string.cd_add_note),
            tint = if (hasNote) colors.accent else colors.textSecondary
        )
    }

    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            containerColor = colors.card,
            title = { Text(stringResource(R.string.note_ask_title), color = colors.text) },
            confirmButton = {
                TextButton(onClick = { openEditor() }) { Text(stringResource(R.string.note_yes), color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }) { Text(stringResource(R.string.note_cancel), color = colors.text) }
            }
        )
    }

    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            containerColor = colors.card,
            title = { Text(stringResource(R.string.note_title), color = colors.text) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(MAX_NOTE_CHARS) },
                    placeholder = { Text(stringResource(R.string.note_placeholder), color = colors.textSecondary) },
                    // Arabic is written right to left, other languages left to right
                    textStyle = TextStyle(color = colors.text, textDirection = TextDirection.Content),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        cursorColor = colors.accent
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 260.dp).testTag("note_field")
                )
            },
            confirmButton = {
                TextButton(
                    enabled = draft.isNotBlank(),
                    onClick = {
                        onSave(draft)
                        editing = false
                        Toast.makeText(context, savedText, Toast.LENGTH_SHORT).show()
                    }
                ) { Text(stringResource(R.string.note_save)) }
            },
            dismissButton = {
                Row {
                    if (hasNote) {
                        TextButton(
                            onClick = {
                                if (!confirmingDelete) {
                                    confirmingDelete = true
                                } else {
                                    onSave("")
                                    editing = false
                                    Toast.makeText(context, deletedText, Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text(
                                stringResource(if (confirmingDelete) R.string.note_reset_confirm else R.string.note_reset),
                                color = colors.error
                            )
                        }
                    }
                    TextButton(onClick = { editing = false }) { Text(stringResource(R.string.note_cancel), color = colors.text) }
                }
            }
        )
    }
}
