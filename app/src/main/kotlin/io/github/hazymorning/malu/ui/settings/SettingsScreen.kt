package io.github.hazymorning.malu.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.appupdate.UpdateMessages
import io.github.hazymorning.malu.appupdate.UpdateState
import io.github.hazymorning.malu.content.MaluStyle
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Library
import io.github.hazymorning.malu.data.ThemeChoice
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.design.TypeTokens
import io.github.hazymorning.malu.ha.ConnectionStatus
import io.github.hazymorning.malu.ui.BandRow
import io.github.hazymorning.malu.ui.GroupedPage
import io.github.hazymorning.malu.ui.Route
import io.github.hazymorning.malu.ui.SettingsGroup
import io.github.hazymorning.malu.ui.theme.Appearance
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme

/** The sheets the settings open over themselves. */
enum class SettingsSheet { THEME, LANGUAGE, UPDATES }

/**
 * The settings: the connection first, then what shapes the dashboard, its code, and the app itself. Each row says
 * where it stands in its second line, so that most questions are answered without opening anything.
 */
@Composable
fun SettingsScreen(graph: AppGraph, onBack: () -> Unit, onNavigate: (Route) -> Unit, onEditDashboard: () -> Unit) {
    val context = LocalContext.current
    val library by graph.library.library.collectAsStateWithLifecycle()
    val ready by graph.ready.collectAsStateWithLifecycle()
    val status by graph.connection.status.collectAsStateWithLifecycle()
    val settings by graph.settings.settings.collectAsStateWithLifecycle()
    val update by graph.updates.state.collectAsStateWithLifecycle()
    val palette = MaluTheme.palette
    val scope = rememberCoroutineScope()
    val toasts = remember { SnackbarHostState() }
    val say = sayer(scope, toasts)
    var sheet by rememberSaveable { mutableStateOf<SettingsSheet?>(null) }
    UpdateMessages(toasts)

    GroupedPage(
        title = stringResource(R.string.settings_title),
        onBack = onBack,
        toasts = toasts,
        foot = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) { SignOff() } },
    ) {
        SettingsGroup {
            band {
                BandRow(
                    title = stringResource(R.string.settings_server),
                    state = statusText(status),
                    stateColor = if (status == ConnectionStatus.LoginRequired) palette.danger else Color.Unspecified,
                    glyph = Icons.Home,
                    onClick = { onNavigate(Route.Connection) },
                )
            }
        }
        SettingsGroup(label = stringResource(R.string.settings_group_dashboard)) {
            band {
                BandRow(
                    title = stringResource(R.string.settings_edit_dashboard),
                    state = stringResource(R.string.settings_edit_dashboard_detail),
                    glyph = Icons.Edit,
                    onClick = onEditDashboard,
                )
            }
            band {
                BandRow(
                    title = stringResource(R.string.fonts_title),
                    state = settings.dashboardFont ?: stringResource(R.string.fonts_default),
                    glyph = Icons.Fonts,
                    onClick = { onNavigate(Route.Fonts) },
                )
            }
            band {
                BandRow(
                    title = stringResource(R.string.settings_backup),
                    state = stringResource(R.string.settings_backup_detail),
                    glyph = Icons.Backup,
                    onClick = { onNavigate(Route.Backup) },
                )
            }
            band { LoadMaluDashboardRow(graph, say) }
        }
        SettingsGroup(label = stringResource(R.string.settings_group_code)) {
            listOf(BlockKind.MODULE, BlockKind.STYLE, BlockKind.SCRIPT).forEach { kind ->
                band {
                    BandRow(
                        title = stringResource(kind.title),
                        // Until the dashboard is read, no count rather than a wrong one.
                        state = if (ready) countLine(library, kind) else null,
                        glyph = kind.icon,
                        onClick = { onNavigate(Route.Blocks(kind)) },
                        modifier = Modifier.testTag("open-${kind.name.lowercase()}"),
                    )
                }
            }
            band { CopyTemplateRow(graph, say) }
        }
        SettingsGroup(label = stringResource(R.string.settings_group_general)) {
            band {
                BandRow(
                    title = stringResource(R.string.settings_theme),
                    state = stringResource(settings.theme.label),
                    glyph = Icons.Appearance,
                    onClick = { sheet = SettingsSheet.THEME },
                )
            }
            band {
                BandRow(
                    title = stringResource(R.string.settings_language),
                    state = stringResource(remember(settings) { Appearance.language(context, settings) }.label),
                    glyph = Icons.Language,
                    onClick = { sheet = SettingsSheet.LANGUAGE },
                )
            }
            band {
                BandRow(
                    title = stringResource(R.string.settings_updates),
                    state = updateLine(update, graph.version),
                    stateColor = if (update == UpdateState.Failed) palette.danger else Color.Unspecified,
                    glyph = Icons.Download,
                    busy = update.busy,
                    onClick = { sheet = SettingsSheet.UPDATES },
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            band {
                BandRow(
                    title = stringResource(R.string.licences),
                    state = stringResource(R.string.licences_detail),
                    glyph = Icons.Privacy,
                    onClick = { onNavigate(Route.Licences) },
                )
            }
        }
    }

    val close = { sheet = null }
    when (sheet) {
        SettingsSheet.THEME -> ThemeSheet(graph, close)
        SettingsSheet.LANGUAGE -> LanguageSheet(graph, close)
        SettingsSheet.UPDATES -> UpdatesSheet(graph, close)
        null -> Unit
    }
}

/** How many of a kind the dashboard uses, and how many it keeps aside. The Malu icons count as no card. */
@Composable
private fun countLine(library: Library, kind: BlockKind): String {
    val all = library.of(kind).filterNot { kind == BlockKind.MODULE && MaluStyle.isSprite(it.content) }
    val used = all.count { it.enabled }
    val aside = all.size - used
    return when {
        all.isEmpty() -> stringResource(R.string.blocks_none)
        aside == 0 -> stringResource(R.string.blocks_in_use, used)
        kind == BlockKind.MODULE -> stringResource(R.string.cards_in_use_hidden, used, aside)
        else -> stringResource(R.string.blocks_in_use_off, used, aside)
    }
}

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
                style = MaterialTheme.typography.bodySmall.copy(fontSize = TypeTokens.signatureSize, lineHeight = TypeTokens.signatureLine),
                color = palette.inkFaint,
                maxLines = 1,
            )
        },
        modifier = modifier,
    ) { (name, by), constraints ->
        val line = by.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val lettering = name.measure(Constraints.fixedWidth(line.width))
        val gap = Spacing.signature.roundToPx()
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
    is ConnectionStatus.Connected -> stringResource(R.string.status_connected, status.baseUrl.host.replace(".", ".$WRAP"))
    else -> stringResource(status.short)
}

// A width of nothing after each dot of an address: a large font then breaks it there, not inside a word.
private const val WRAP = '​'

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
        BlockKind.MODULE -> Icons.Cards
        BlockKind.SCRIPT -> Icons.Code
    }
