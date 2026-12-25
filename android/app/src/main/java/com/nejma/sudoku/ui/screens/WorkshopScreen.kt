package com.nejma.sudoku.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nejma.sudoku.R
import com.nejma.sudoku.data.DigitStyle
import com.nejma.sudoku.data.FillCandidatesMode
import com.nejma.sudoku.data.InputMethod
import com.nejma.sudoku.data.NejmaSettings
import com.nejma.sudoku.data.NotesBehavior
import com.nejma.sudoku.engine.Difficulty
import com.nejma.sudoku.engine.GameMode
import com.nejma.sudoku.engine.ImportValidationResult
import com.nejma.sudoku.ui.components.KhatamIcon
import com.nejma.sudoku.ui.theme.ImportSuccessBg
import com.nejma.sudoku.ui.theme.ImportSuccessText
import com.nejma.sudoku.ui.theme.NejmaTheme
import com.nejma.sudoku.ui.theme.ThemeMode

/**
 * Workshop (settings) tab: theme, high contrast, decorative frame toggle,
 * notes & play preferences, Import/Export, Data backup/restore/reset, and About.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkshopScreen(
    settings: NejmaSettings,
    showImportExport: Boolean,
    importFeedback: ImportValidationResult?,
    isGradingImports: Boolean = false,
    importProgressDone: Int = 0,
    importProgressTotal: Int = 0,
    exportText: String,
    onUpdateSettings: ((NejmaSettings) -> NejmaSettings) -> Unit,
    onOpenImportExport: (Boolean) -> Unit,
    onValidateImport: (String, Boolean) -> Unit,
    onImportUri: (android.net.Uri) -> Unit = {},
    onPlayImported: (com.nejma.sudoku.engine.SudokuPuzzle) -> Unit = {},
    onExportCopied: () -> Unit,
    onBuildBackupJson: () -> String,
    onBackupSaved: () -> Unit,
    onBackupFailed: () -> Unit,
    onRestoreBackup: (String) -> Unit,
    onResetEverything: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = NejmaTheme.colors
    var showLicenses by remember { mutableStateOf(false) }
    var showDominoesPlaceholderDialog by remember { mutableStateOf(false) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var showResetWarningDialog by remember { mutableStateOf(false) }
    var showResetTypeDialog by remember { mutableStateOf(false) }
    var resetConfirmText by remember { mutableStateOf("") }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val saved = runCatching {
                val json = onBuildBackupJson()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
            }.isSuccess
            if (saved) onBackupSaved() else onBackupFailed()
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text != null) {
                pendingRestoreJson = text
            }
        }
    }

    if (showLicenses) {
        LicensesScreen(onBack = { showLicenses = false }, modifier = modifier)
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(stringResource(R.string.workshop_title), style = MaterialTheme.typography.displaySmall, color = colors.text)
                Text(stringResource(R.string.workshop_subtitle), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }

            // Appearance card
            SettingsSectionCard(title = stringResource(R.string.section_appearance)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.theme_label), style = MaterialTheme.typography.labelLarge, color = colors.text)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_chip_${mode.name}")
                            )
                        }
                    }
                }
                HorizontalDivider(color = colors.borderSubtle)
                SettingsSwitchRow(
                    title = stringResource(R.string.high_contrast_title),
                    subtitle = stringResource(R.string.high_contrast_subtitle),
                    checked = settings.highContrast,
                    tag = "high_contrast_switch",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(highContrast = v) } }
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.decorative_frame_title),
                    subtitle = stringResource(R.string.decorative_frame_subtitle),
                    checked = settings.decorativeFrame,
                    tag = "decorative_frame_switch",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(decorativeFrame = v) } }
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.reduce_motion_title),
                    subtitle = stringResource(R.string.reduce_motion_subtitle),
                    checked = settings.reducedMotionOverride,
                    tag = "reduced_motion_switch",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(reducedMotionOverride = v) } }
                )
                HorizontalDivider(color = colors.borderSubtle)
                // Digit style selector (independent of app language)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.digit_style_title), style = MaterialTheme.typography.labelLarge, color = colors.text)
                        Text(
                            text = stringResource(R.string.digit_style_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DigitStyle.entries.forEach { ds ->
                            val selected = settings.digitStyle == ds
                            Surface(
                                onClick = { onUpdateSettings { it.copy(digitStyle = ds) } },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.cobalt.copy(alpha = 0.14f) else colors.background,
                                border = BorderStroke(
                                    width = if (selected || colors.isHighContrast) 1.5.dp else 1.dp,
                                    color = if (selected) colors.cobalt else colors.borderSubtle
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("digit_style_${ds.name}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = ds.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) colors.cobalt else colors.text,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = ds.previewString(),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = ds.fontFamily(),
                                            fontSize = 15.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = colors.text
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Merged Notes & Play card
            SettingsSectionCard(title = stringResource(R.string.section_notes_play)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.fill_candidates_title), style = MaterialTheme.typography.labelLarge, color = colors.text)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FillCandidatesMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.fillCandidatesMode == mode,
                                onClick = { onUpdateSettings { it.copy(fillCandidatesMode = mode) } },
                                label = {
                                    Text(
                                        stringResource(
                                            if (mode == FillCandidatesMode.POSSIBLE_ONLY) {
                                                R.string.fill_candidates_possible_only
                                            } else {
                                                R.string.fill_candidates_all_1_to_9
                                            }
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("fill_candidates_mode_${mode.name}")
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.notes_behaviour_title), style = MaterialTheme.typography.labelLarge, color = colors.text)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NotesBehavior.entries.forEach { nb ->
                            FilterChip(
                                selected = settings.notesBehavior == nb,
                                onClick = { onUpdateSettings { it.copy(notesBehavior = nb) } },
                                label = {
                                    Text(stringResource(if (nb == NotesBehavior.AUTO_CLEAR) R.string.notes_auto_clear else R.string.notes_manual))
                                },
                                modifier = Modifier.testTag("notes_mode_${nb.name}")
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.input_method_title), style = MaterialTheme.typography.labelLarge, color = colors.text)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InputMethod.entries.forEach { method ->
                            val labelRes = when (method) {
                                InputMethod.CELL_FIRST -> R.string.input_method_cell_first
                                InputMethod.DIGIT_FIRST -> R.string.input_method_digit_first
                                InputMethod.POPUP -> R.string.input_method_popup
                            }
                            FilterChip(
                                selected = settings.inputMethod == method,
                                onClick = { onUpdateSettings { it.copy(inputMethod = method) } },
                                label = { Text(stringResource(labelRes)) },
                                modifier = Modifier.testTag("input_method_${method.name}")
                            )
                        }
                    }
                }
                HorizontalDivider(color = colors.borderSubtle)
                SettingsSwitchRow(
                    title = stringResource(R.string.highlight_matches_title),
                    subtitle = stringResource(R.string.highlight_matches_subtitle),
                    checked = settings.highlightFilledMatches,
                    tag = "highlight_matches_switch",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(highlightFilledMatches = v) } }
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.hide_timer_title),
                    subtitle = stringResource(R.string.hide_timer_subtitle),
                    checked = settings.hideTimer,
                    tag = "hide_timer_switch",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hideTimer = v) } }
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.haptics_title),
                    subtitle = stringResource(R.string.haptics_subtitle),
                    checked = settings.hapticsEnabled,
                    tag = "haptics_switch",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } }
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.sound_title),
                    subtitle = stringResource(R.string.sound_subtitle),
                    checked = settings.soundEnabled,
                    tag = "sound_switch",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(soundEnabled = v) } }
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.limit_mistakes_title),
                    subtitle = null,
                    checked = settings.limitMistakes,
                    tag = "limit_mistakes_switch",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(limitMistakes = v) } }
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.allow_hints_title),
                    subtitle = null,
                    checked = settings.allowHints,
                    tag = "allow_hints_switch",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(allowHints = v) } }
                )
            }

            // Surprise me includes card
            SettingsSectionCard(title = stringResource(R.string.section_surprise_includes)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.surprise_modes_label), style = MaterialTheme.typography.labelLarge, color = colors.text)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GameMode.entries.forEach { mode ->
                            val active = mode in settings.surpriseModes
                            FilterChip(
                                selected = active,
                                onClick = {
                                    onUpdateSettings { s ->
                                        val next = if (mode in s.surpriseModes) {
                                            if (s.surpriseModes.size > 1) s.surpriseModes - mode else s.surpriseModes
                                        } else {
                                            s.surpriseModes + mode
                                        }
                                        s.copy(surpriseModes = next)
                                    }
                                },
                                label = {
                                    Text(stringResource(if (mode == GameMode.KILLER) R.string.mode_killer else R.string.mode_regular))
                                },
                                modifier = Modifier.testTag("surprise_mode_${mode.name}")
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.surprise_levels_label), style = MaterialTheme.typography.labelLarge, color = colors.text)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Difficulty.entries.forEach { diff ->
                            val active = diff in settings.surpriseLevels
                            FilterChip(
                                selected = active,
                                onClick = {
                                    onUpdateSettings { s ->
                                        val next = if (diff in s.surpriseLevels) {
                                            if (s.surpriseLevels.size > 1) s.surpriseLevels - diff else s.surpriseLevels
                                        } else {
                                            s.surpriseLevels + diff
                                        }
                                        s.copy(surpriseLevels = next)
                                    }
                                },
                                label = { Text(diff.displayName) },
                                modifier = Modifier.testTag("surprise_diff_${diff.name}")
                            )
                        }
                    }
                }
            }

            // Import / Export card
            SettingsSectionCard(title = stringResource(R.string.section_import_export)) {
                Text(
                    text = stringResource(R.string.import_export_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Button(
                    onClick = { onOpenImportExport(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = colors.onCobalt),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("open_import_export_button")
                ) {
                    Icon(Icons.Outlined.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.open_import_export))
                }
            }

            // Data section (Back up, Restore, Reset everything)
            SettingsSectionCard(title = stringResource(R.string.section_data)) {
                Surface(
                    onClick = { backupLauncher.launch("nejma_backup.json") },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.background,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("data_backup_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Save,
                            contentDescription = null,
                            tint = colors.cobalt,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.data_backup),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.text,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textSecondary
                        )
                    }
                }
                Surface(
                    onClick = { restoreLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.background,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("data_restore_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Restore,
                            contentDescription = null,
                            tint = colors.cobalt,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.data_restore),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.text,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textSecondary
                        )
                    }
                }
                Surface(
                    onClick = { showResetWarningDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.background,
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("data_reset_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.DeleteForever,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.data_reset_everything),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.error,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.error
                        )
                    }
                }
            }

            // About card (last section)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KhatamIcon(modifier = Modifier.size(20.dp), color = colors.accent, secondaryColor = colors.cobalt)
                        Text(stringResource(R.string.about_title), style = MaterialTheme.typography.titleLarge, color = colors.text)
                    }
                    Text(
                        text = stringResource(R.string.about_author),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.text
                    )
                    Text(
                        text = stringResource(R.string.about_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    HorizontalDivider(color = colors.borderSubtle)

                    // "Also by me: Dominoes" placeholder row (icon image & link placeholders)
                    Surface(
                        onClick = { showDominoesPlaceholderDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.background,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("also_by_me_dominoes_row")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Placeholder icon tile for future Dominoes app icon image
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.tileEmpty,
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Canvas(modifier = Modifier.size(22.dp)) {
                                        val w = size.width
                                        val h = size.height
                                        val left = w * 0.22f
                                        val top = h * 0.08f
                                        val dw = w * 0.56f
                                        val dh = h * 0.84f
                                        drawRoundRect(
                                            color = colors.textSecondary,
                                            topLeft = Offset(left, top),
                                            size = androidx.compose.ui.geometry.Size(dw, dh),
                                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                            style = Stroke(width = 1.6.dp.toPx())
                                        )
                                        drawLine(
                                            color = colors.textSecondary,
                                            start = Offset(left + 2.dp.toPx(), h * 0.5f),
                                            end = Offset(left + dw - 2.dp.toPx(), h * 0.5f),
                                            strokeWidth = 1.3.dp.toPx()
                                        )
                                        drawCircle(colors.textSecondary, radius = 1.6.dp.toPx(), center = Offset(w * 0.5f, h * 0.30f))
                                        drawCircle(colors.textSecondary, radius = 1.5.dp.toPx(), center = Offset(w * 0.39f, h * 0.65f))
                                        drawCircle(colors.textSecondary, radius = 1.5.dp.toPx(), center = Offset(w * 0.61f, h * 0.77f))
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.about_dominoes_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.text
                                )
                                Text(
                                    text = stringResource(R.string.about_dominoes_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_open_dominoes),
                                tint = colors.textSecondary
                            )
                        }
                    }

                    // Licenses screen entry
                    Surface(
                        onClick = { showLicenses = true },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.background,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_licenses_row")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Description,
                                contentDescription = null,
                                tint = colors.cobalt,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.about_licenses),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.text,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = stringResource(R.string.about_licenses_fonts),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_view_licenses),
                                tint = colors.textSecondary
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.about_local_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }

    if (showDominoesPlaceholderDialog) {
        AlertDialog(
            onDismissRequest = { showDominoesPlaceholderDialog = false },
            containerColor = colors.card,
            title = { Text(stringResource(R.string.about_dominoes_dialog_title), style = MaterialTheme.typography.titleLarge, color = colors.text) },
            text = {
                Text(
                    stringResource(R.string.about_dominoes_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showDominoesPlaceholderDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (pendingRestoreJson != null) {
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            containerColor = colors.card,
            title = { Text(stringResource(R.string.data_restore_title), style = MaterialTheme.typography.titleLarge, color = colors.text) },
            text = {
                Text(
                    stringResource(R.string.data_restore_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val payload = pendingRestoreJson
                        pendingRestoreJson = null
                        if (payload != null) onRestoreBackup(payload)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.testTag("data_restore_confirm_button")
                ) {
                    Text(stringResource(R.string.data_restore))
                }
            }
        )
    }

    if (showResetWarningDialog) {
        AlertDialog(
            onDismissRequest = { showResetWarningDialog = false },
            containerColor = colors.card,
            title = { Text(stringResource(R.string.data_reset_title), style = MaterialTheme.typography.titleLarge, color = colors.error) },
            text = {
                Text(
                    stringResource(R.string.data_reset_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { showResetWarningDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetWarningDialog = false
                        resetConfirmText = ""
                        showResetTypeDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.background),
                    modifier = Modifier.testTag("data_reset_continue_button")
                ) {
                    Text(stringResource(R.string.data_reset_continue))
                }
            }
        )
    }

    if (showResetTypeDialog) {
        AlertDialog(
            onDismissRequest = { showResetTypeDialog = false },
            containerColor = colors.card,
            title = { Text(stringResource(R.string.data_reset_confirm_title), style = MaterialTheme.typography.titleLarge, color = colors.error) },
            text = {
                OutlinedTextField(
                    value = resetConfirmText,
                    onValueChange = { resetConfirmText = it },
                    placeholder = { Text(stringResource(R.string.data_reset_confirm_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("data_reset_type_input")
                )
            },
            dismissButton = {
                TextButton(onClick = { showResetTypeDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetTypeDialog = false
                        resetConfirmText = ""
                        onResetEverything()
                    },
                    enabled = resetConfirmText.trim() == "RESET",
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.background),
                    modifier = Modifier.testTag("data_reset_confirm_button")
                ) {
                    Text(stringResource(R.string.data_reset_everything))
                }
            }
        )
    }

    if (showImportExport) {
        ImportExportDialog(
            initialExportText = exportText,
            feedback = importFeedback,
            isGradingImports = isGradingImports,
            importProgressDone = importProgressDone,
            importProgressTotal = importProgressTotal,
            onValidate = onValidateImport,
            onImportUri = onImportUri,
            onPlayImported = onPlayImported,
            onExportCopied = onExportCopied,
            onDismiss = { onOpenImportExport(false) }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = NejmaTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = colors.text)
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = NejmaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = colors.text)
            if (!subtitle.isNullOrEmpty()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun ImportExportDialog(
    initialExportText: String,
    feedback: ImportValidationResult?,
    isGradingImports: Boolean,
    importProgressDone: Int,
    importProgressTotal: Int,
    onValidate: (String, Boolean) -> Unit,
    onImportUri: (android.net.Uri) -> Unit,
    onPlayImported: (com.nejma.sudoku.engine.SudokuPuzzle) -> Unit,
    onExportCopied: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = NejmaTheme.colors
    var pasteText by remember { mutableStateOf("") }

    // Zero-permission document pickers (accept */* so .xml files are never hidden)
    val openDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportUri(uri)
        }
    }

    val saveDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(initialExportText) }
                onExportCopied()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        titleContentColor = colors.text,
        textContentColor = colors.text,
        title = { Text(stringResource(R.string.import_export_dialog_title), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    stringResource(R.string.import_export_dialog_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = pasteText,
                    onValueChange = { pasteText = it },
                    placeholder = { Text("53..7....6..195....98....6....") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("import_text_field")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { openDoc.launch(arrayOf("*/*")) },
                        enabled = !isGradingImports,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_file))
                    }
                    Button(
                        onClick = { onValidate(pasteText, false) },
                        enabled = !isGradingImports,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = colors.onCobalt),
                        modifier = Modifier.weight(1f).testTag("validate_import_button")
                    ) {
                        Text(stringResource(R.string.action_check))
                    }
                }

                if (isGradingImports) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().testTag("import_grading_progress")
                    ) {
                        if (importProgressTotal > 0) {
                            LinearProgressIndicator(
                                progress = { (importProgressDone.toFloat() / importProgressTotal.toFloat()).coerceIn(0f, 1f) },
                                color = colors.cobalt,
                                trackColor = colors.borderSubtle,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = stringResource(R.string.grading_imports_progress, importProgressDone, importProgressTotal),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                        } else {
                            LinearProgressIndicator(
                                color = colors.cobalt,
                                trackColor = colors.borderSubtle,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = stringResource(R.string.grading_imports_starting),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                when (feedback) {
                    is ImportValidationResult.Valid -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ImportSuccessBg,
                            border = BorderStroke(1.dp, ImportSuccessText)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(feedback.message, style = MaterialTheme.typography.labelLarge, color = ImportSuccessText)
                                Button(
                                    onClick = {
                                        feedback.puzzles.firstOrNull()?.let(onPlayImported)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                                    modifier = Modifier.fillMaxWidth().testTag("play_imported_button")
                                ) {
                                    Text(stringResource(R.string.play_imported_puzzle))
                                }
                            }
                        }
                    }
                    is ImportValidationResult.Invalid -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.errorContainer,
                            border = BorderStroke(1.dp, colors.error)
                        ) {
                            Text(
                                text = feedback.reason,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.error,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    null -> Unit
                }

                HorizontalDivider(color = colors.borderSubtle)
                Text(stringResource(R.string.export_current_puzzle), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val clipLabel = stringResource(R.string.clipboard_label_puzzle)
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText(clipLabel, initialExportText))
                            onExportCopied()
                        },
                        modifier = Modifier.weight(1f).testTag("copy_export_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_copy))
                    }
                    OutlinedButton(
                        onClick = { saveDoc.launch("nejma_puzzle.txt") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) }
        }
    )
}
