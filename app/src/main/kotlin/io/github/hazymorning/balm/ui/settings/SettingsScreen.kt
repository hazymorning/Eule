package io.github.hazymorning.balm.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.balm.AppGraph
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.content.AiTemplate
import io.github.hazymorning.balm.content.Transfer
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.data.LanguageChoice
import io.github.hazymorning.balm.data.ThemeChoice
import io.github.hazymorning.balm.ha.ConnectionStatus
import io.github.hazymorning.balm.ui.Card
import io.github.hazymorning.balm.ui.ChoiceRow
import io.github.hazymorning.balm.ui.Header
import io.github.hazymorning.balm.ui.ListRow
import io.github.hazymorning.balm.ui.QuietButton
import io.github.hazymorning.balm.ui.Route
import io.github.hazymorning.balm.ui.SectionTitle
import io.github.hazymorning.balm.ui.Snackbars
import io.github.hazymorning.balm.ui.theme.Appearance
import io.github.hazymorning.balm.ui.theme.BalmTheme
import io.github.hazymorning.balm.ui.theme.Icons
import io.github.hazymorning.balm.ui.theme.Space
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(graph: AppGraph, onBack: () -> Unit, onNavigate: (Route) -> Unit, onEditDashboard: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val palette = BalmTheme.palette
    val scope = rememberCoroutineScope()
    val snackbars = remember { SnackbarHostState() }
    val library by graph.library.library.collectAsStateWithLifecycle()
    val server by graph.servers.server.collectAsStateWithLifecycle()
    val status by graph.connection.status.collectAsStateWithLifecycle()
    val settings by graph.settings.settings.collectAsStateWithLifecycle()
    val activity = LocalActivity.current

    fun say(text: String, action: String? = null, onAction: () -> Unit = {}) {
        scope.launch {
            snackbars.currentSnackbarData?.dismiss()
            if (snackbars.showSnackbar(text, actionLabel = action, withDismissAction = false) == SnackbarResult.ActionPerformed) onAction()
        }
    }

    val transfer = rememberTransfer(graph, ::say)
    var confirmExamples by rememberSaveable { mutableStateOf(false) }
    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(Transfer.BACKUP_MIME)) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = runCatching { Transfer.write(context, uri, everything(graph)) }.isSuccess
                say(resources.getString(if (saved) R.string.backup_saved else R.string.file_write_failed))
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Space.xxl)) {
            Header(title = stringResource(R.string.settings_title), onBack = onBack)

            SectionTitle(stringResource(R.string.settings_dashboard))
            Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                ListRow(
                    title = stringResource(R.string.settings_edit_dashboard),
                    subtitle = stringResource(R.string.settings_edit_dashboard_hint),
                    icon = Icons.Edit,
                    onClick = onEditDashboard,
                    modifier = Modifier.testTag("edit-dashboard"),
                )
                listOf(BlockKind.MODULE, BlockKind.STYLE, BlockKind.SCRIPT).forEach { kind ->
                    val count = library.of(kind).size
                    ListRow(
                        title = stringResource(kind.title),
                        subtitle = pluralStringResource(kind.count, count, count),
                        icon = kind.icon,
                        onClick = { onNavigate(Route.Blocks(kind)) },
                        trailing = { Icon(Icons.ChevronRight, contentDescription = null, tint = palette.inkFaint) },
                        modifier = Modifier.testTag("open-${kind.name.lowercase()}"),
                    )
                }
            }

            SectionTitle(stringResource(R.string.settings_appearance))
            Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                Column(
                    Modifier.padding(horizontal = Space.l + Space.xs, vertical = Space.l + Space.xs),
                    verticalArrangement = Arrangement.spacedBy(Space.xl),
                ) {
                    Choice(stringResource(R.string.settings_theme)) {
                        ChoiceRow(
                            options = listOf(
                                ThemeChoice.SYSTEM to stringResource(R.string.choice_system),
                                ThemeChoice.LIGHT to stringResource(R.string.choice_light),
                                ThemeChoice.DARK to stringResource(R.string.choice_dark),
                            ),
                            selected = settings.theme,
                            onSelect = { activity?.let { host -> Appearance.setTheme(host, graph, it) } },
                            modifier = Modifier.testTag("theme"),
                        )
                    }
                    Choice(stringResource(R.string.settings_language)) {
                        ChoiceRow(
                            options = listOf(
                                LanguageChoice.SYSTEM to stringResource(R.string.choice_system),
                                LanguageChoice.ENGLISH to stringResource(R.string.language_english),
                                LanguageChoice.GERMAN to stringResource(R.string.language_german),
                            ),
                            selected = remember(settings) { Appearance.language(context, settings) },
                            onSelect = { activity?.let { host -> Appearance.setLanguage(host, graph, it) } },
                            modifier = Modifier.testTag("language"),
                        )
                    }
                }
                ListRow(
                    title = stringResource(R.string.fonts_title),
                    subtitle = settings.dashboardFont ?: stringResource(R.string.fonts_page_own),
                    icon = Icons.Fonts,
                    onClick = { onNavigate(Route.Fonts) },
                    trailing = { Icon(Icons.ChevronRight, contentDescription = null, tint = palette.inkFaint) },
                    modifier = Modifier.testTag("open-fonts"),
                )
            }

            SectionTitle(stringResource(R.string.settings_templates))
            Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                ListRow(
                    title = stringResource(R.string.examples_use),
                    subtitle = stringResource(R.string.examples_use_hint),
                    icon = Icons.Modules,
                    onClick = { confirmExamples = true },
                    modifier = Modifier.testTag("use-examples"),
                )
                ListRow(
                    title = stringResource(R.string.template_copy),
                    subtitle = stringResource(R.string.template_copy_hint),
                    icon = Icons.Copy,
                    onClick = {
                        val catalog = graph.catalog.catalog.value
                        val copied = copyToClipboard(
                            context,
                            resources.getString(R.string.template_label),
                            AiTemplate.build(context, catalog, graph.fonts.fonts.value),
                        )
                        say(
                            resources.getString(
                                when {
                                    !copied -> R.string.copy_failed
                                    catalog == null -> R.string.template_copied_without_entities
                                    else -> R.string.template_copied
                                },
                            ),
                        )
                    },
                    modifier = Modifier.testTag("copy-template"),
                )
            }

            SectionTitle(stringResource(R.string.settings_backup))
            Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                ListRow(
                    title = stringResource(R.string.backup_export),
                    subtitle = stringResource(R.string.backup_export_hint),
                    icon = Icons.Download,
                    onClick = { exportBackup.launch(Transfer.backupName()) },
                )
                ListRow(
                    title = stringResource(R.string.backup_share),
                    subtitle = stringResource(R.string.backup_share_hint),
                    icon = Icons.Share,
                    onClick = {
                        scope.launch {
                            try {
                                val intent = Transfer.shareIntent(
                                    context, Transfer.backupName(), Transfer.BACKUP_MIME, everything(graph),
                                )
                                context.startActivity(intent)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                say(resources.getString(R.string.share_failed))
                            }
                        }
                    },
                )
                ListRow(
                    title = stringResource(R.string.import_file),
                    subtitle = stringResource(R.string.import_file_hint),
                    icon = Icons.Upload,
                    onClick = transfer::pick,
                )
            }

            SectionTitle(stringResource(R.string.settings_server))
            Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                ListRow(
                    title = server?.name ?: server?.url.orEmpty(),
                    subtitle = statusText(status),
                    icon = Icons.Home,
                    onClick = { onNavigate(Route.Connection) },
                    trailing = { Icon(Icons.ChevronRight, contentDescription = null, tint = palette.inkFaint) },
                    modifier = Modifier.testTag("open-connection"),
                )
            }

            Spacer(Modifier.size(Space.xl))
            Text(
                stringResource(R.string.settings_version, versionName(context)),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkFaint,
                modifier = Modifier.padding(horizontal = Space.screen + Space.xs),
            )
        }
        Snackbars(snackbars, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }

    BackupQuestion(transfer, graph, ::say)

    if (confirmExamples) {
        AlertDialog(
            onDismissRequest = { confirmExamples = false },
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            title = { Text(stringResource(R.string.examples_title)) },
            text = { Text(stringResource(R.string.examples_message)) },
            confirmButton = {
                QuietButton(stringResource(R.string.examples_confirm), {
                    confirmExamples = false
                    scope.launch {
                        try {
                            val previous = graph.useExamples()
                            say(resources.getString(R.string.examples_done), resources.getString(R.string.action_undo)) {
                                graph.library.replaceAll(previous)
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            say(resources.getString(R.string.examples_failed))
                        }
                    }
                }, Modifier.testTag("confirm-examples"))
            },
            dismissButton = { QuietButton(stringResource(R.string.action_cancel), { confirmExamples = false }) },
        )
    }
}

/** A setting with its few choices under its name. */
@Composable
private fun Choice(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

/** The whole library with the user's fonts, made away from the main thread: fonts can be large. */
private suspend fun everything(graph: AppGraph): String = withContext(Dispatchers.IO) {
    Transfer.backup(graph.library.library.value, graph.fonts.fonts.value.mapNotNull { font -> runCatching { font to graph.fonts.bytes(font) }.getOrNull() })
}

@Composable
fun statusText(status: ConnectionStatus): String = when (status) {
    is ConnectionStatus.Connected -> stringResource(R.string.status_connected, status.baseUrl.host)
    ConnectionStatus.Connecting -> stringResource(R.string.status_connecting)
    is ConnectionStatus.Offline -> stringResource(R.string.status_offline)
    ConnectionStatus.LoginRequired -> stringResource(R.string.status_login_required)
    ConnectionStatus.Idle -> stringResource(R.string.status_idle)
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

val BlockKind.count: Int
    get() = when (this) {
        BlockKind.STYLE -> R.plurals.count_styles
        BlockKind.MODULE -> R.plurals.count_modules
        BlockKind.SCRIPT -> R.plurals.count_scripts
    }

val BlockKind.icon
    get() = when (this) {
        BlockKind.STYLE -> Icons.Palette
        BlockKind.MODULE -> Icons.Modules
        BlockKind.SCRIPT -> Icons.Code
    }
