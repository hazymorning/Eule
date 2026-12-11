package io.github.hazymorning.balm.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.balm.AppGraph
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.data.ThemeChoice
import io.github.hazymorning.balm.ha.ConnectionStatus
import io.github.hazymorning.balm.ui.Card
import io.github.hazymorning.balm.ui.Header
import io.github.hazymorning.balm.ui.ListRow
import io.github.hazymorning.balm.ui.NavRow
import io.github.hazymorning.balm.ui.Route
import io.github.hazymorning.balm.ui.theme.BalmTheme
import io.github.hazymorning.balm.ui.theme.Icons
import io.github.hazymorning.balm.ui.theme.Space

/**
 * The settings, short enough to take in at once: the dashboard's edit mode first, then the lists of what the dashboard
 * is made of, the pages for how the app looks, its backups and its templates, and the home's server. Every row opens
 * a page or does one thing; what is set there shows quietly at its end. The page ends on the app's mark and name,
 * which come once half of them is in sight, and anew each time the page is scrolled down to them again.
 */
@Composable
fun SettingsScreen(graph: AppGraph, onBack: () -> Unit, onNavigate: (Route) -> Unit, onEditDashboard: () -> Unit) {
    val context = LocalContext.current
    val palette = BalmTheme.palette
    val library by graph.library.library.collectAsStateWithLifecycle()
    val status by graph.connection.status.collectAsStateWithLifecycle()
    val settings by graph.settings.settings.collectAsStateWithLifecycle()
    val version = remember { versionName(context) }
    var signOffShown by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Space.xxl)) {
        Header(title = stringResource(R.string.settings_title), onBack = onBack)
        Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.xl)) {
            Card(Modifier.fillMaxWidth()) {
                ListRow(
                    title = stringResource(R.string.settings_edit_dashboard),
                    icon = Icons.Edit,
                    onClick = onEditDashboard,
                    modifier = Modifier.testTag("edit-dashboard"),
                )
            }
            Card(Modifier.fillMaxWidth()) {
                listOf(BlockKind.MODULE, BlockKind.STYLE, BlockKind.SCRIPT).forEach { kind ->
                    NavRow(
                        title = stringResource(kind.title),
                        icon = kind.icon,
                        value = library.of(kind).size.toString(),
                        onClick = { onNavigate(Route.Blocks(kind)) },
                        modifier = Modifier.testTag("open-${kind.name.lowercase()}"),
                    )
                }
            }
            Card(Modifier.fillMaxWidth()) {
                NavRow(
                    title = stringResource(R.string.settings_appearance),
                    icon = Icons.Appearance,
                    value = stringResource(settings.theme.label),
                    onClick = { onNavigate(Route.Appearance) },
                    modifier = Modifier.testTag("open-appearance"),
                )
                NavRow(
                    title = stringResource(R.string.settings_backup),
                    icon = Icons.Backup,
                    onClick = { onNavigate(Route.Backup) },
                    modifier = Modifier.testTag("open-backup"),
                )
                NavRow(
                    title = stringResource(R.string.settings_templates),
                    icon = Icons.Templates,
                    onClick = { onNavigate(Route.Templates) },
                    modifier = Modifier.testTag("open-templates"),
                )
            }
            Card(Modifier.fillMaxWidth()) {
                NavRow(
                    title = stringResource(R.string.settings_server),
                    icon = Icons.Home,
                    value = stringResource(status.short),
                    onClick = { onNavigate(Route.Connection) },
                    modifier = Modifier.testTag("open-connection"),
                )
            }
        }

        Spacer(Modifier.size(Space.xxxl + Space.l))
        SignOff(
            name = stringResource(R.string.app_name),
            isShown = signOffShown,
            // From when half of it is in sight until none of it is: it never goes while it can be seen.
            modifier = Modifier.onGloballyPositioned { place ->
                val height = place.size.height
                if (height > 0) {
                    val share = place.boundsInWindow().height / height
                    if (share >= SIGN_OFF_SHOWN) signOffShown = true else if (share <= 0f) signOffShown = false
                }
            },
        )
        Spacer(Modifier.size(Space.l))
        Text(
            stringResource(R.string.settings_version, version),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.inkFaint,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// How much of the app's mark must be in sight for it to come.
private const val SIGN_OFF_SHOWN = 0.5f

/** The few words for how the app reaches its server, at the end of its row. */
val ConnectionStatus.short: Int
    get() = when (this) {
        is ConnectionStatus.Connected -> R.string.status_short_connected
        ConnectionStatus.Connecting -> R.string.status_connecting
        is ConnectionStatus.Offline -> R.string.status_offline
        ConnectionStatus.LoginRequired -> R.string.status_login_required
        ConnectionStatus.Idle -> R.string.status_idle
    }

val ThemeChoice.label: Int
    get() = when (this) {
        ThemeChoice.SYSTEM -> R.string.choice_system
        ThemeChoice.LIGHT -> R.string.choice_light
        ThemeChoice.DARK -> R.string.choice_dark
    }

@Composable
fun statusText(status: ConnectionStatus): String = when (status) {
    is ConnectionStatus.Connected -> stringResource(R.string.status_connected, status.baseUrl.host)
    else -> stringResource(status.short)
}

/** False when the system did not take the text. */
fun copyToClipboard(context: Context, label: String, text: String): Boolean = try {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    clipboard != null
} catch (e: RuntimeException) {
    false
}

private fun versionName(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()

val BlockKind.title: Int
    get() = when (this) {
        BlockKind.STYLE -> R.string.kind_styles
        BlockKind.MODULE -> R.string.kind_modules
        BlockKind.SCRIPT -> R.string.kind_scripts
    }

val BlockKind.icon
    get() = when (this) {
        BlockKind.STYLE -> Icons.Palette
        BlockKind.MODULE -> Icons.Modules
        BlockKind.SCRIPT -> Icons.Code
    }
