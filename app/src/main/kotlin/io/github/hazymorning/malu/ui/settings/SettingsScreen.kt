package io.github.hazymorning.malu.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.appupdate.UpdateMessages
import io.github.hazymorning.malu.appupdate.UpdateState
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.ThemeChoice
import io.github.hazymorning.malu.ha.ConnectionStatus
import io.github.hazymorning.malu.ui.Card
import io.github.hazymorning.malu.ui.Header
import io.github.hazymorning.malu.ui.ListRow
import io.github.hazymorning.malu.ui.NavRow
import io.github.hazymorning.malu.ui.Route
import io.github.hazymorning.malu.ui.Toasts
import io.github.hazymorning.malu.ui.switchColors
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme
import io.github.hazymorning.malu.ui.theme.Space

@Composable
fun SettingsScreen(graph: AppGraph, onBack: () -> Unit, onNavigate: (Route) -> Unit, onEditDashboard: () -> Unit) {
    val library by graph.library.library.collectAsStateWithLifecycle()
    val status by graph.connection.status.collectAsStateWithLifecycle()
    val settings by graph.settings.settings.collectAsStateWithLifecycle()
    val toasts = remember { SnackbarHostState() }
    UpdateMessages(toasts)

    Box(Modifier.fillMaxSize()) {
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
                Updates(graph, settings.lookForUpdates)
                Card(Modifier.fillMaxWidth()) {
                    NavRow(
                        title = stringResource(R.string.licences),
                        subtitle = stringResource(R.string.licences_detail),
                        icon = Icons.Privacy,
                        onClick = { onNavigate(Route.Licences) },
                    )
                }
            }

            Spacer(Modifier.size(Space.xxxl))
            SignOff(Modifier.align(Alignment.CenterHorizontally).padding(bottom = Space.l))
        }
        Toasts(toasts, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

@Composable
private fun Updates(graph: AppGraph, lookAtStart: Boolean) {
    val updates = graph.updates
    val state by updates.state.collectAsStateWithLifecycle()
    val version = graph.version
    val busy = state == UpdateState.Checking || state is UpdateState.Downloading
    val palette = MaluTheme.palette
    Card(Modifier.fillMaxWidth()) {
        ListRow(
            title = when (val now = state) {
                UpdateState.Checking -> stringResource(R.string.updates_looking)
                is UpdateState.Available -> stringResource(R.string.updates_install)
                is UpdateState.Downloading -> stringResource(R.string.updates_downloading, now.update.version)
                else -> stringResource(R.string.updates_look)
            },
            subtitle = when (val now = state) {
                UpdateState.Newest -> stringResource(R.string.updates_version_newest, version)
                is UpdateState.Available -> stringResource(R.string.updates_available, now.version)
                is UpdateState.Downloading -> stringResource(R.string.updates_downloading_percent, (now.progress * PERCENT).toInt())
                UpdateState.Failed -> stringResource(R.string.updates_failed)
                else -> stringResource(R.string.updates_version, version)
            },
            subtitleColor = if (state == UpdateState.Failed) palette.danger else null,
            icon = Icons.Download,
            onClick = when (val now = state) {
                is UpdateState.Available -> ({ updates.install(now) })
                else -> if (busy) null else updates::checkNow
            },
            trailing = if (busy) ({ CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp)) }) else null,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        ListRow(
            title = stringResource(R.string.updates_at_start),
            icon = Icons.Refresh,
            modifier = Modifier.toggleable(
                value = lookAtStart,
                role = Role.Switch,
                onValueChange = { on -> graph.settings.update { it.copy(lookForUpdates = on) } },
            ),
            trailing = { Switch(checked = lookAtStart, onCheckedChange = null, colors = switchColors()) },
        )
    }
}

private const val PERCENT = 100

// The lettering is drawn exactly as wide as the by-line below it, whatever size the phone sets its type in.
@Composable
private fun SignOff(modifier: Modifier = Modifier) {
    val palette = MaluTheme.palette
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

fun copyToClipboard(context: Context, label: String, text: String, sensitive: Boolean = false): Boolean = try {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    val clip = ClipData.newPlainText(label, text)
    // The system's copy preview and the keyboard's clipboard then hide the text, as they do for passwords.
    if (sensitive) clip.description.extras = PersistableBundle().apply { putBoolean(EXTRA_IS_SENSITIVE, true) }
    clipboard?.setPrimaryClip(clip)
    clipboard != null
} catch (e: RuntimeException) {
    false
}

// ClipDescription.EXTRA_IS_SENSITIVE, which older Android versions read too.
private const val EXTRA_IS_SENSITIVE = "android.content.extra.IS_SENSITIVE"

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
