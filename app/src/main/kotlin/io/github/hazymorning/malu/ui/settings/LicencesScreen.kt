package io.github.hazymorning.malu.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.ui.Card
import io.github.hazymorning.malu.ui.ListRow
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme
import io.github.hazymorning.malu.ui.theme.Space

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
    SettingsPage(stringResource(R.string.licences), onBack) {
        Group(stringResource(R.string.app_name)) {
            TextRow(stringResource(R.string.licences_gpl), stringResource(R.string.licences_gpl_detail))
            ListRow(
                title = stringResource(R.string.licences_source),
                subtitle = SOURCE_URL.removePrefix("https://"),
                onClick = { open(context, SOURCE_URL) },
                trailing = { Icon(Icons.OpenInNew, contentDescription = null, tint = MaluTheme.palette.inkFaint) },
            )
        }
        Group(stringResource(R.string.privacy)) {
            for ((title, text) in PrivacyRows) TextRow(stringResource(title), stringResource(text))
        }
        Group(stringResource(R.string.licences_others)) {
            for (part in ThirdParty.entries) {
                ListRow(title = stringResource(part.title), subtitle = stringResource(part.licence), onClick = { reading = part })
            }
        }
    }
    reading?.let { part -> LicenceSheet(part, onDismiss = { reading = null }) }
}

/** A titled card; the column keeps the title's distance to it. */
@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaluTheme.palette.inkMuted,
            modifier = Modifier.padding(horizontal = Space.xl).semantics { heading() },
        )
        Card(Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun TextRow(title: String, text: String) =
    ListRow(title = title, subtitle = text, modifier = Modifier.semantics(mergeDescendants = true) {})

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LicenceSheet(part: ThirdParty, onDismiss: () -> Unit) {
    val palette = MaluTheme.palette
    val assets = LocalContext.current.assets
    // A few kilobytes, read at once, so that the sheet opens whole instead of growing when the text arrives.
    val text = remember(part) { paragraphs(assets.open(part.file).bufferedReader().use { it.readText() }) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.raised,
        contentColor = palette.ink,
        tonalElevation = 0.dp,
        dragHandle = { BottomSheetDefaults.DragHandle(color = palette.inkFaint.copy(alpha = 0.4f)) },
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = Space.screen, end = Space.screen, bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            Text(stringResource(part.licence), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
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
        // Without a browser the row has nowhere to go.
    }
}
