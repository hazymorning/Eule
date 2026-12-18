package io.github.hazymorning.malu.ui.settings

import android.content.res.Resources
import android.os.Build
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.content.AiTemplate
import io.github.hazymorning.malu.content.cards
import io.github.hazymorning.malu.ui.BandRow
import io.github.hazymorning.malu.ui.QuietButton
import io.github.hazymorning.malu.ui.Toaster
import io.github.hazymorning.malu.ui.theme.Icons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Puts the Malu dashboard in place and says how that went, with an undo. */
internal suspend fun loadMaluDashboard(graph: AppGraph, resources: Resources, toaster: Toaster) {
    val previous = try {
        graph.onboarding.useExamples() ?: return
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        toaster.say(resources.getString(R.string.examples_failed))
        return
    }
    toaster.say(resources.getString(R.string.examples_done), undo = { graph.library.replaceAll(previous) })
}

/**
 * Builds the Malu dashboard from the home's rooms and devices. It asks first only when it would replace cards, and the
 * toast that follows can undo it.
 */
@Composable
internal fun LoadMaluDashboardRow(graph: AppGraph, toaster: Toaster) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val building by graph.onboarding.buildingExamples.collectAsStateWithLifecycle()
    var confirming by rememberSaveable { mutableStateOf(false) }

    fun load() {
        scope.launch { loadMaluDashboard(graph, resources, toaster) }
    }

    BandRow(
        title = stringResource(R.string.examples_use),
        state = stringResource(if (building) R.string.setup_building else R.string.examples_use_line),
        glyph = Icons.Modules,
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

@Composable
internal fun CopyTemplateRow(graph: AppGraph, toaster: Toaster) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    BandRow(
        title = stringResource(R.string.template_copy),
        state = stringResource(R.string.template_copy_line),
        glyph = Icons.Copy,
        onClick = {
            scope.launch {
                val catalog = graph.catalog.catalog.value
                val text = withContext(Dispatchers.Default) { AiTemplate.build(context, catalog, graph.fonts.fonts.value) }
                val copied = copyToClipboard(context, resources.getString(R.string.template_label), text, sensitive = true)
                val said = when {
                    !copied -> R.string.copy_failed
                    catalog == null -> R.string.template_copied_without_entities
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> R.string.template_copied
                    else -> R.string.template_next
                }
                toaster.say(resources.getString(said))
            }
        },
        modifier = Modifier.testTag("copy-template"),
    )
}
