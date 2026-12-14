package io.github.hazymorning.malu.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.content.Transfer
import io.github.hazymorning.malu.ui.BandRow
import io.github.hazymorning.malu.ui.GroupedPage
import io.github.hazymorning.malu.ui.SettingsGroup
import io.github.hazymorning.malu.ui.theme.Icons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    GroupedPage(stringResource(R.string.settings_backup), onBack, hint = stringResource(R.string.backup_what), toasts = toasts) {
        SettingsGroup {
            band {
                BandRow(
                    title = stringResource(R.string.backup_export),
                    glyph = Icons.Download,
                    onClick = { export.launch(Transfer.backupName()) },
                )
            }
            band {
                BandRow(
                    title = stringResource(R.string.backup_share),
                    state = stringResource(R.string.backup_share_detail),
                    glyph = Icons.Share,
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
            }
            band {
                BandRow(
                    title = stringResource(R.string.import_file),
                    state = stringResource(R.string.import_file_detail),
                    glyph = Icons.Upload,
                    onClick = transfer::pick,
                )
            }
        }
    }
    BackupQuestion(transfer, graph, say)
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
