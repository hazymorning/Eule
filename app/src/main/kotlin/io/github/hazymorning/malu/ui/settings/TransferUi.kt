package io.github.hazymorning.malu.ui.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.content.FontInfo
import io.github.hazymorning.malu.content.Imported
import io.github.hazymorning.malu.content.Transfer
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ui.QuietButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Single files go straight into the library; backups wait in [waiting] for an answer. */
class TransferPicker(private val open: () -> Unit, val waiting: WaitingBackup) {
    fun pick() = open()
}

/** A picked backup until the user decided about it; kept by its address, so that the question outlives the process. */
@Stable
class WaitingBackup(uri: MutableState<String?>) {
    private var uri by uri
    var backup by mutableStateOf<Imported.Everything?>(null)
        private set

    fun offer(from: Uri, found: Imported.Everything) {
        uri = from.toString()
        backup = found
    }

    fun done() {
        uri = null
        backup = null
    }

    suspend fun restore(context: Context) {
        val saved = uri ?: return
        if (backup != null) return
        backup = runCatching { Transfer.read(context, saved.toUri()) }.getOrNull() as? Imported.Everything
        if (backup == null) uri = null
    }
}

@Composable
fun rememberTransfer(graph: AppGraph, say: (String, String?, () -> Unit) -> Unit): TransferPicker {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val message by rememberUpdatedState(say)
    val saved = rememberSaveable { mutableStateOf<String?>(null) }
    val waiting = remember { WaitingBackup(saved) }
    LaunchedEffect(waiting) { waiting.restore(context) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            when (val imported = runCatching { Transfer.read(context, uri) }.getOrNull()) {
                null -> message(resources.getString(R.string.import_unknown), null) {}
                Imported.TooLarge -> message(resources.getString(R.string.import_too_large), null) {}
                is Imported.Everything -> waiting.offer(uri, imported)
                is Imported.Single -> {
                    val block = imported.block
                    graph.library.addAll(listOf(block))
                    val kind = resources.getString(block.kind.singular)
                    message(resources.getString(R.string.import_single, block.name, kind), resources.getString(R.string.action_undo)) {
                        graph.library.delete(block.id)
                    }
                }
            }
        }
    }
    return remember(launcher) { TransferPicker({ launcher.launch(arrayOf("*/*")) }, waiting) }
}

@Composable
fun BackupQuestion(transfer: TransferPicker, graph: AppGraph, say: (String, String?, () -> Unit) -> Unit) {
    val resources = LocalResources.current
    val waiting = transfer.waiting
    val backup = waiting.backup ?: return
    AlertDialog(
        onDismissRequest = waiting::done,
        title = { Text(stringResource(R.string.import_backup_title)) },
        text = { Text(pluralStringResource(R.plurals.import_backup_message, backup.blocks.size, backup.blocks.size)) },
        confirmButton = {
            QuietButton(stringResource(R.string.import_add), {
                waiting.done()
                installFonts(graph, backup)
                graph.library.addAll(Transfer.fresh(backup.blocks))
                say(resources.getQuantityString(R.plurals.import_added, backup.blocks.size, backup.blocks.size), null) {}
            })
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.buttons)) {
                QuietButton(stringResource(R.string.action_cancel), waiting::done)
                QuietButton(stringResource(R.string.import_replace), {
                    waiting.done()
                    installFonts(graph, backup)
                    val previous = graph.library.library.value.blocks
                    graph.library.replaceAll(backup.blocks)
                    say(resources.getString(R.string.import_replaced), resources.getString(R.string.action_undo)) {
                        graph.library.replaceAll(previous)
                    }
                })
            }
        },
    )
}

internal fun installFonts(graph: AppGraph, backup: Imported.Everything) {
    if (backup.fonts.isEmpty()) return
    graph.scope.launch(Dispatchers.IO) {
        // A broken or unwritable font is left out; it must not take the app down with it.
        for ((font, bytes) in Transfer.unpack(backup.fonts)) {
            val face = FontInfo.Face(font.family, font.weight, font.italic, font.format)
            try {
                graph.fonts.add(bytes, "${font.family}.${font.format}", face)
            } catch (e: Exception) {
                continue
            }
        }
    }
}

val BlockKind.singular: Int
    get() = when (this) {
        BlockKind.STYLE -> R.string.kind_style
        BlockKind.MODULE -> R.string.kind_module
        BlockKind.SCRIPT -> R.string.kind_script
    }
