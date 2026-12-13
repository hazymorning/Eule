package io.github.hazymorning.balm.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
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

@Composable
fun SettingsScreen(graph: AppGraph, onBack: () -> Unit, onNavigate: (Route) -> Unit, onEditDashboard: () -> Unit) {
    val library by graph.library.library.collectAsStateWithLifecycle()
    val status by graph.connection.status.collectAsStateWithLifecycle()
    val settings by graph.settings.settings.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Space.xxl)) {
        Header(title = stringResource(R.string.settings_title), onBack = onBack)
        Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.xl)) {
            Card(Modifier.fillMaxWidth()) {
                ListRow(
                    title = stringResource(R.string.settings_edit_dashboard),
                    icon = Icons.Edit,
                    onClick = onEditDashboard,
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
                )
                NavRow(
                    title = stringResource(R.string.settings_backup),
                    icon = Icons.Backup,
                    onClick = { onNavigate(Route.Backup) },
                )
                NavRow(
                    title = stringResource(R.string.settings_templates),
                    icon = Icons.Templates,
                    onClick = { onNavigate(Route.Templates) },
                )
            }
            Card(Modifier.fillMaxWidth()) {
                NavRow(
                    title = stringResource(R.string.settings_server),
                    icon = Icons.Home,
                    value = stringResource(status.short),
                    onClick = { onNavigate(Route.Connection) },
                )
            }
        }

        Spacer(Modifier.size(Space.xxxl))
        SignOff(Modifier.align(Alignment.CenterHorizontally).padding(bottom = Space.l))
    }
}

// The lettering is drawn exactly as wide as the by-line below it, whatever size the phone sets its type in.
@Composable
private fun SignOff(modifier: Modifier = Modifier) {
    val palette = BalmTheme.palette
    val wordmark = painterResource(R.drawable.brand_wordmark)
    Layout(
        content = {
            Image(
                painter = wordmark,
                contentDescription = stringResource(R.string.app_name),
                colorFilter = ColorFilter.tint(palette.inkMuted),
                modifier = Modifier.aspectRatio(wordmark.intrinsicSize.width / wordmark.intrinsicSize.height),
            )
            Text(
                stringResource(R.string.settings_by),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 14.sp),
                color = palette.inkFaint,
                maxLines = 1,
            )
        },
        modifier = modifier,
    ) { (name, by), constraints ->
        val line = by.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val lettering = name.measure(Constraints.fixedWidth(line.width))
        val gap = Space.s.roundToPx()
        layout(line.width, lettering.height + gap + line.height) {
            lettering.place(0, 0)
            line.place(0, lettering.height + gap)
        }
    }
}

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

fun copyToClipboard(context: Context, label: String, text: String): Boolean = try {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    clipboard != null
} catch (e: RuntimeException) {
    false
}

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
