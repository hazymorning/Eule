package io.github.hazymorning.malu.ui.settings

import android.content.Context
import android.content.res.Resources
import android.net.Uri
import androidx.annotation.StringRes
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
import io.github.hazymorning.malu.data.FontAdded
import io.github.hazymorning.malu.data.FontStore
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ui.QuietButton
import io.github.hazymorning.malu.ui.Toaster
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** Single files go straight into the library; backups wait in [waiting] for an answer. */
class TransferPicker(private val open: () -> Unit, val waiting: WaitingBackup) {
    fun pick() = open()
}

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
        backup = Transfer.read(context, saved.toUri()) as? Imported.Everything
        if (backup == null) uri = null
    }
}

@Composable
fun rememberTransfer(graph: AppGraph, toaster: Toaster): TransferPicker {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val saved = rememberSaveable { mutableStateOf<String?>(null) }
    val waiting = remember { WaitingBackup(saved) }
    LaunchedEffect(waiting) { waiting.restore(context) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            when (val imported = Transfer.read(context, uri)) {
                is Imported.Everything -> waiting.offer(uri, imported)
                is Imported.Single -> {
                    val block = imported.block
                    graph.library.addAll(listOf(block))
                    val kind = resources.getString(block.kind.singular)
                    toaster.say(resources.getString(R.string.import_single, block.name, kind), undo = { graph.library.delete(block.id) })
                }
                else -> toaster.say(resources.getString(imported.failure()))
            }
        }
    }
    return remember(launcher) { TransferPicker({ launcher.launch(arrayOf("*/*")) }, waiting) }
}

@Composable
fun BackupQuestion(transfer: TransferPicker, graph: AppGraph, toaster: Toaster) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val waiting = transfer.waiting
    val backup = waiting.backup ?: return
    val count = backup.blocks.size

    // The toast waits for the fonts, so that it can say how many did not come in.
    fun take(done: String, undo: (() -> Unit)?) {
        waiting.done()
        scope.launch {
            toaster.say(resources.withLostFonts(done, installFonts(graph.fonts, backup)), undo)
        }
    }

    AlertDialog(
        onDismissRequest = waiting::done,
        title = { Text(stringResource(R.string.import_backup_title)) },
        text = { Text(pluralStringResource(R.plurals.import_backup_message, count, count)) },
        confirmButton = {
            QuietButton(stringResource(R.string.import_add), {
                graph.library.addAll(Transfer.fresh(backup.blocks))
                take(resources.getQuantityString(R.plurals.import_added, count, count), undo = null)
            })
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.buttons)) {
                QuietButton(stringResource(R.string.action_cancel), waiting::done)
                QuietButton(stringResource(R.string.import_replace), {
                    val previous = graph.library.library.value.blocks
                    graph.library.replaceAll(backup.blocks)
                    take(resources.getString(R.string.import_replaced), undo = { graph.library.replaceAll(previous) })
                })
            }
        },
    )
}

/** The message for a file that [Transfer.read] could not take in. */
@StringRes
internal fun Imported?.failure(): Int = if (this == Imported.TooLarge) R.string.import_too_large else R.string.import_unknown

/** [done], and that [lost] fonts could not be added, if any. */
internal fun Resources.withLostFonts(done: String, lost: Int): String =
    if (lost == 0) done else getQuantityString(R.plurals.import_fonts_lost, lost, done, lost)

/** Puts the fonts of [backup] in place; returns how many of them could not be. */
internal suspend fun installFonts(fonts: FontStore, backup: Imported.Everything): Int = withContext(Dispatchers.IO) {
    var taken = 0
    for ((font, bytes) in Transfer.unpack(backup.fonts)) {
        val face = FontInfo.Face(font.family, font.weight, font.italic, font.format)
        val added = try {
            fonts.add(bytes, "${font.family}.${font.format}", face)
        } catch (e: IOException) {
            null
        }
        if (added is FontAdded.New || added is FontAdded.Known) taken++
    }
    backup.fonts.size - taken
}

val BlockKind.singular: Int
    get() = when (this) {
        BlockKind.STYLE -> R.string.kind_style
        BlockKind.MODULE -> R.string.kind_module
        BlockKind.SCRIPT -> R.string.kind_script
    }
