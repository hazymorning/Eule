package io.github.hazymorning.malu.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.design.Sizes
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ui.BandRow
import io.github.hazymorning.malu.ui.GroupedPage
import io.github.hazymorning.malu.ui.MaluSheet
import io.github.hazymorning.malu.ui.SettingsGroup
import io.github.hazymorning.malu.ui.SheetTitle
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme

/** Kept in step with NOTICE; [file] is in the assets. */
internal enum class ThirdParty(@StringRes val title: Int, @StringRes val licence: Int, val file: String) {
    Cabin(R.string.licence_cabin, R.string.licence_ofl, "web/cabin-OFL.txt"),
    Libraries(R.string.licence_libraries, R.string.licence_apache, "licences/Apache-2.0.txt"),
}

/** Kept in step with PRIVACY.md. */
private val PrivacyRows = listOf(
    R.string.home_assistant to R.string.privacy_home_assistant,
    R.string.privacy_network to R.string.privacy_network_detail,
    R.string.privacy_dashboard to R.string.privacy_dashboard_detail,
    R.string.github to R.string.privacy_github,
    R.string.privacy_tracking to R.string.privacy_tracking_detail,
    R.string.privacy_phone to R.string.privacy_phone_detail,
    R.string.privacy_template to R.string.privacy_template_detail,
    R.string.privacy_sign_out to R.string.privacy_sign_out_detail,
)

private const val SOURCE_URL = "https://github.com/hazymorning/Malu"

@Composable
fun LicencesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var reading by rememberSaveable { mutableStateOf<ThirdParty?>(null) }
    // Words without glyphs: every band here says something, and only two of them go somewhere.
    GroupedPage(stringResource(R.string.licences), onBack) {
        SettingsGroup(label = stringResource(R.string.app_name)) {
            band { BandRow(title = stringResource(R.string.licences_gpl), state = stringResource(R.string.licences_gpl_detail)) }
            band {
                BandRow(
                    title = stringResource(R.string.licences_source),
                    state = SOURCE_URL.removePrefix("https://"),
                    onClick = { open(context, SOURCE_URL) },
                    trailing = {
                        Icon(Icons.OpenInNew, contentDescription = null, tint = MaluTheme.palette.inkMuted, modifier = Modifier.size(Sizes.glyph))
                    },
                )
            }
        }
        SettingsGroup(label = stringResource(R.string.privacy)) {
            for ((title, text) in PrivacyRows) {
                band { BandRow(title = stringResource(title), state = stringResource(text)) }
            }
        }
        SettingsGroup(label = stringResource(R.string.licences_others)) {
            for (part in ThirdParty.entries) {
                band { BandRow(title = stringResource(part.title), state = stringResource(part.licence), onClick = { reading = part }) }
            }
        }
    }
    reading?.let { part -> LicenceSheet(part, onDismiss = { reading = null }) }
}

/** A licence to read in full: its name, then its paragraphs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LicenceSheet(part: ThirdParty, onDismiss: () -> Unit) {
    val palette = MaluTheme.palette
    val assets = LocalContext.current.assets
    // A few kilobytes, read at once, so that the sheet opens whole instead of growing when the text arrives.
    val text = remember(part) { paragraphs(assets.open(part.file).bufferedReader().use { it.readText() }) }
    MaluSheet(onDismiss = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.heading)) {
            SheetTitle(stringResource(part.licence))
            Column(Modifier.padding(horizontal = Spacing.inset), verticalArrangement = Arrangement.spacedBy(Spacing.paragraph)) {
                for (paragraph in text) Text(paragraph, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            }
        }
    }
}

/** The files wrap at 80 columns; joining each paragraph's lines lets it wrap at any width and font size. */
internal fun paragraphs(text: String): List<String> =
    text.trim().split(Regex("""\n\s*\n""")).map { paragraph -> paragraph.lines().joinToString(" ") { it.trim() } }

private fun open(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addCategory(Intent.CATEGORY_BROWSABLE))
    } catch (e: ActivityNotFoundException) {
        // Without a browser the band has nowhere to go.
    }
}
