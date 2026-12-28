package com.nejma.sudoku.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.nejma.sudoku.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nejma.sudoku.R
import com.nejma.sudoku.ui.theme.FigtreeFontFamily
import com.nejma.sudoku.ui.theme.FrauncesFontFamily
import com.nejma.sudoku.ui.theme.NejmaTheme
import com.nejma.sudoku.ui.theme.NotoSansArabicFontFamily
import com.nejma.sudoku.ui.theme.NotoSansTifinaghFontFamily

private data class FontLicenseInfo(
    val name: String,
    val author: String,
    val usageResId: Int,
    val license: String,
    val sample: String,
    val fontFamily: FontFamily
)

private val BUNDLED_FONT_LICENSES: List<FontLicenseInfo> = listOf(
    FontLicenseInfo(
        name = "Fraunces",
        author = "Undercase Type (Phaedra Charles & Flavia Zimbardi)",
        usageResId = R.string.font_usage_fraunces,
        license = "SIL Open Font License 1.1 (OFL-1.1)",
        sample = "Nejma Sudoku · Courtyard · Wall",
        fontFamily = FrauncesFontFamily
    ),
    FontLicenseInfo(
        name = "Figtree",
        author = "Erik D. Kennedy",
        usageResId = R.string.font_usage_figtree,
        license = "SIL Open Font License 1.1 (OFL-1.1)",
        sample = "1 2 3 4 5 6 7 8 9 · A B C",
        fontFamily = FigtreeFontFamily
    ),
    FontLicenseInfo(
        name = "Noto Sans Arabic",
        author = "Google Fonts / Monotype",
        usageResId = R.string.font_usage_arabic,
        license = "SIL Open Font License 1.1 (OFL-1.1)",
        sample = "١ ٢ ٣ ٤ ٥ ٦ · ۱ ۲ ۳ ۴ ۵ ۶",
        fontFamily = NotoSansArabicFontFamily
    ),
    FontLicenseInfo(
        name = "Noto Sans Tifinagh",
        author = "Google Fonts",
        usageResId = R.string.font_usage_tifinagh,
        license = "SIL Open Font License 1.1 (OFL-1.1)",
        sample = "ⴰ ⴱ ⴳ ⴷ ⴼ ⵀ ⵉ ⵎ ⵙ",
        fontFamily = NotoSansTifinaghFontFamily
    )
)

/**
 * Licenses screen opened from the Workshop About card, listing every bundled font family.
 */
@Composable
fun LicensesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NejmaTheme.colors
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("licenses_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_workshop),
                        tint = colors.text
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.licenses_title), style = MaterialTheme.typography.headlineMedium, color = colors.text)
                    Text(stringResource(R.string.licenses_subtitle), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }

            BUNDLED_FONT_LICENSES.forEach { info ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = info.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = info.fontFamily),
                                color = colors.text,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.cobalt.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = stringResource(R.string.license_ofl_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.cobalt,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(info.author, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Text(stringResource(info.usageResId), style = MaterialTheme.typography.bodyMedium, color = colors.text)
                        Text(
                            text = info.sample,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = info.fontFamily),
                            color = colors.cobalt,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = stringResource(R.string.license_ofl_summary, info.license),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}
