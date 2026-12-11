package io.github.hazymorning.balm.ui.settings

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.balm.AppGraph
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.content.AiTemplate
import io.github.hazymorning.balm.content.Transfer
import io.github.hazymorning.balm.data.LanguageChoice
import io.github.hazymorning.balm.data.ThemeChoice
import io.github.hazymorning.balm.ui.Card
import io.github.hazymorning.balm.ui.ChoiceRow
import io.github.hazymorning.balm.ui.Header
import io.github.hazymorning.balm.ui.ListRow
import io.github.hazymorning.balm.ui.NavRow
import io.github.hazymorning.balm.ui.QuietButton
import io.github.hazymorning.balm.ui.Route
import io.github.hazymorning.balm.ui.Toasts
import io.github.hazymorning.balm.ui.theme.Appearance
import io.github.hazymorning.balm.ui.theme.Icons
import io.github.hazymorning.balm.ui.theme.Space
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** How the app looks: light or dark, its language, and the fonts the dashboard can use. */
@Composable
fun AppearanceScreen(graph: AppGraph, onBack: () -> Unit, onNavigate: (Route) -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val settings by graph.settings.settings.collectAsStateWithLifecycle()
    SettingsPage(stringResource(R.string.settings_appearance), onBack) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Space.xl), verticalArrangement = Arrangement.spacedBy(Space.xl)) {
                Choice(stringResource(R.string.settings_theme)) {
                    ChoiceRow(
                        options = ThemeChoice.entries.map { it to stringResource(it.label) },
                        selected = settings.theme,
                        onSelect = { activity?.let { host -> Appearance.setTheme(host, graph, it) } },
                        modifier = Modifier.testTag("theme"),
                    )
                }
                Choice(stringResource(R.string.settings_language)) {
                    ChoiceRow(
                        options = listOf(
                            LanguageChoice.SYSTEM to stringResource(R.string.choice_system),
                            LanguageChoice.GERMAN to stringResource(R.string.language_german),
                            LanguageChoice.ENGLISH to stringResource(R.string.language_english),
                        ),
                        selected = remember(settings) { Appearance.language(context, settings) },
                        onSelect = { activity?.let { host -> Appearance.setLanguage(host, graph, it) } },
                        modifier = Modifier.testTag("language"),
                    )
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            NavRow(
                title = stringResource(R.string.fonts_title),
                icon = Icons.Fonts,
                value = settings.dashboardFont ?: stringResource(R.string.fonts_default),
                onClick = { onNavigate(Route.Fonts) },
                modifier = Modifier.testTag("open-fonts"),
            )
        }
    }
}

/** Backups: everything in one file, saved, shared or read back; single files of a kind can be read in too. */
@Composable
fun BackupScreen(graph: AppGraph, onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val toasts = remember { SnackbarHostState() }
    val say = sayer(scope, toasts)
    val transfer = rememberTransfer(graph, say)
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(Transfer.BACKUP_MIME)) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = runCatching { Transfer.write(context, uri, everything(graph)) }.isSuccess
                say(resources.getString(if (saved) R.string.backup_saved else R.string.file_write_failed), null) {}
            }
        }
    }
    SettingsPage(stringResource(R.string.settings_backup), onBack, stringResource(R.string.backup_what), toasts) {
        Card(Modifier.fillMaxWidth()) {
            ListRow(
                title = stringResource(R.string.backup_export),
                icon = Icons.Download,
                onClick = { export.launch(Transfer.backupName()) },
                modifier = Modifier.testTag("export-backup"),
            )
            ListRow(
                title = stringResource(R.string.backup_share),
                icon = Icons.Share,
                onClick = {
                    scope.launch {
                        try {
                            context.startActivity(Transfer.shareIntent(context, Transfer.backupName(), Transfer.BACKUP_MIME, everything(graph)))
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            say(resources.getString(R.string.share_failed), null) {}
                        }
                    }
                },
            )
            ListRow(
                title = stringResource(R.string.import_file),
                icon = Icons.Upload,
                onClick = transfer::pick,
                modifier = Modifier.testTag("import-file"),
            )
        }
    }
    BackupQuestion(transfer, graph, say)
}

/** Starting points: the example dashboard from the home's own devices, and a template to write modules with an AI. */
@Composable
fun TemplatesScreen(graph: AppGraph, onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val toasts = remember { SnackbarHostState() }
    val say = sayer(scope, toasts)
    var confirmExamples by rememberSaveable { mutableStateOf(false) }
    SettingsPage(stringResource(R.string.settings_templates), onBack, toasts = toasts) {
        Card(Modifier.fillMaxWidth()) {
            ListRow(
                title = stringResource(R.string.examples_use),
                icon = Icons.Modules,
                onClick = { confirmExamples = true },
                modifier = Modifier.testTag("use-examples"),
            )
            ListRow(
                title = stringResource(R.string.template_copy),
                icon = Icons.Copy,
                onClick = {
                    val catalog = graph.catalog.catalog.value
                    val text = AiTemplate.build(context, catalog, graph.fonts.fonts.value)
                    val copied = copyToClipboard(context, resources.getString(R.string.template_label), text)
                    // From Android 13 on, the system confirms a copy itself; the app only adds what it knows more.
                    when {
                        !copied -> say(resources.getString(R.string.copy_failed), null) {}
                        catalog == null -> say(resources.getString(R.string.template_copied_without_entities), null) {}
                        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> say(resources.getString(R.string.template_copied), null) {}
                    }
                },
                modifier = Modifier.testTag("copy-template"),
            )
        }
    }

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
                            say(resources.getString(R.string.examples_failed), null) {}
                        }
                    }
                }, Modifier.testTag("confirm-examples"))
            },
            dismissButton = { QuietButton(stringResource(R.string.action_cancel), { confirmExamples = false }) },
        )
    }
}

/** A page of the settings: its title, a line about it where one helps, its cards with room between them, and its toasts. */
@Composable
private fun SettingsPage(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    toasts: SnackbarHostState? = null,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Space.xxl)) {
            Header(title = title, subtitle = subtitle, onBack = onBack)
            Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.xl)) { content() }
        }
        if (toasts != null) Toasts(toasts, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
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

/** Shows [text] in a toast that takes the place of the one before, with an [action] that runs [onAction]. */
private fun sayer(scope: CoroutineScope, toasts: SnackbarHostState): (String, String?, () -> Unit) -> Unit = { text, action, onAction ->
    scope.launch {
        toasts.currentSnackbarData?.dismiss()
        if (toasts.showSnackbar(text, actionLabel = action, withDismissAction = false) == SnackbarResult.ActionPerformed) onAction()
    }
}

/** The whole library with the user's fonts, made away from the main thread: fonts can be large. */
private suspend fun everything(graph: AppGraph): String = withContext(Dispatchers.IO) {
    Transfer.backup(graph.library.library.value, graph.fonts.fonts.value.mapNotNull { font -> runCatching { font to graph.fonts.bytes(font) }.getOrNull() })
}
