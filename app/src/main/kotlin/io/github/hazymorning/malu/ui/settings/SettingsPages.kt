package io.github.hazymorning.malu.ui.settings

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.content.Transfer
import io.github.hazymorning.malu.data.LanguageChoice
import io.github.hazymorning.malu.data.ThemeChoice
import io.github.hazymorning.malu.ui.Card
import io.github.hazymorning.malu.ui.ChoiceRow
import io.github.hazymorning.malu.ui.Header
import io.github.hazymorning.malu.ui.ListRow
import io.github.hazymorning.malu.ui.NavRow
import io.github.hazymorning.malu.ui.Route
import io.github.hazymorning.malu.ui.SettingsGroup
import io.github.hazymorning.malu.ui.Toasts
import io.github.hazymorning.malu.ui.theme.Appearance
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.Space
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
            )
        }
    }
}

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
            )
        }
    }
    BackupQuestion(transfer, graph, say)
}

@Composable
fun TemplatesScreen(graph: AppGraph, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val toasts = remember { SnackbarHostState() }
    val say = sayer(scope, toasts)
    SettingsPage(stringResource(R.string.settings_templates), onBack, toasts = toasts) {
        SettingsGroup {
            band { LoadMaluDashboardRow(graph, say) }
            band { CopyTemplateRow(graph, say) }
        }
    }
}

@Composable
internal fun SettingsPage(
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

@Composable
private fun Choice(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

internal fun sayer(scope: CoroutineScope, toasts: SnackbarHostState): Say = { text, action, onAction ->
    scope.launch {
        toasts.currentSnackbarData?.dismiss()
        if (toasts.showSnackbar(text, actionLabel = action, withDismissAction = false) == SnackbarResult.ActionPerformed) onAction()
    }
}

/** The whole library with the user's fonts, made away from the main thread: fonts can be large. */
private suspend fun everything(graph: AppGraph): String = withContext(Dispatchers.IO) {
    Transfer.backup(graph.library.library.value, graph.fonts.fonts.value.mapNotNull { font -> runCatching { font to graph.fonts.bytes(font) }.getOrNull() })
}
