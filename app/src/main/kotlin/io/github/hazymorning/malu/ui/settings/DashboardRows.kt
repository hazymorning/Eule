package io.github.hazymorning.malu.ui.settings

import android.os.Build
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.content.AiTemplate
import io.github.hazymorning.malu.content.cards
import io.github.hazymorning.malu.ui.BandRow
import io.github.hazymorning.malu.ui.QuietButton
import io.github.hazymorning.malu.ui.theme.Icons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Shows a toast with an optional action. */
internal typealias Say = (text: String, action: String?, onAction: () -> Unit) -> Unit

/**
 * Builds the Malu dashboard from the home's rooms and devices. It asks first only when it would replace cards, and the
 * toast that follows can undo it.
 */
@Composable
internal fun LoadMaluDashboardRow(graph: AppGraph, say: Say) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    // The job ends with the screen and with the process, and so does the state that shows it.
    var building by remember { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf(false) }

    fun load() {
        building = true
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
            } finally {
                building = false
            }
        }
    }

    BandRow(
        title = stringResource(R.string.examples_use),
        state = stringResource(if (building) R.string.setup_building else R.string.examples_use_line),
        glyph = Icons.Templates,
        busy = building,
        onClick = { if (graph.library.library.value.cards().isEmpty()) load() else confirming = true },
        modifier = Modifier.testTag("load-malu"),
    )

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.examples_title)) },
            text = { Text(stringResource(R.string.examples_message)) },
            confirmButton = {
                QuietButton(stringResource(R.string.examples_confirm), {
                    confirming = false
                    load()
                })
            },
            dismissButton = { QuietButton(stringResource(R.string.action_cancel), { confirming = false }) },
        )
    }
}

/** Copies the template that lets an AI write cards for this home, and says what to do with it. */
@Composable
internal fun CopyTemplateRow(graph: AppGraph, say: Say) {
    val context = LocalContext.current
    val resources = LocalResources.current
    BandRow(
        title = stringResource(R.string.template_copy),
        state = stringResource(R.string.template_copy_line),
        glyph = Icons.Copy,
        onClick = {
            val catalog = graph.catalog.catalog.value
            val text = AiTemplate.build(context, catalog, graph.fonts.fonts.value)
            val copied = copyToClipboard(context, resources.getString(R.string.template_label), text, sensitive = true)
            val said = when {
                !copied -> R.string.copy_failed
                catalog == null -> R.string.template_copied_without_entities
                // From Android 13 on, the system confirms the copy itself; the app adds only what comes next.
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> R.string.template_copied
                else -> R.string.template_next
            }
            say(resources.getString(said), null) {}
        },
        modifier = Modifier.testTag("copy-template"),
    )
}
