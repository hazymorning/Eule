package io.github.hazymorning.balm.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import io.github.hazymorning.balm.AppGraph
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.content.Imported
import io.github.hazymorning.balm.content.Transfer
import kotlinx.coroutines.launch

/** Opens a file picker; single files go straight into the library, backups ask first. */
class TransferPicker(private val open: () -> Unit) {
    fun pick() = open()
}

@Composable
fun rememberTransfer(
    graph: AppGraph,
    say: (String, String?, () -> Unit) -> Unit,
    onBackup: (Imported.Everything) -> Unit,
): TransferPicker {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val message by rememberUpdatedState(say)
    val backup by rememberUpdatedState(onBackup)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            when (val imported = runCatching { Transfer.read(context, uri) }.getOrNull()) {
                null -> message(resources.getString(R.string.import_unknown), null) {}
                is Imported.Everything -> backup(imported)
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
    return remember(launcher) { TransferPicker { launcher.launch(arrayOf("*/*")) } }
}

val io.github.hazymorning.balm.data.BlockKind.singular: Int
    get() = when (this) {
        io.github.hazymorning.balm.data.BlockKind.STYLE -> R.string.kind_style
        io.github.hazymorning.balm.data.BlockKind.MODULE -> R.string.kind_module
        io.github.hazymorning.balm.data.BlockKind.SCRIPT -> R.string.kind_script
    }
