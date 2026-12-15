package io.github.hazymorning.malu.ui.settings

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Typeface
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.data.FontAdded
import io.github.hazymorning.malu.data.FontFile
import io.github.hazymorning.malu.data.FontStore
import io.github.hazymorning.malu.ui.BandRow
import io.github.hazymorning.malu.ui.GroupedPage
import io.github.hazymorning.malu.ui.OptionRow
import io.github.hazymorning.malu.ui.RowIconButton
import io.github.hazymorning.malu.ui.SettingsGroup
import io.github.hazymorning.malu.ui.theme.Cabin
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.web.PageBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun FontsScreen(graph: AppGraph, onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbars = remember { SnackbarHostState() }
    val fonts by graph.fonts.fonts.collectAsStateWithLifecycle()
    val chosen = graph.settings.settings.collectAsStateWithLifecycle().value.dashboardFont
    val families = fonts.groupBy { it.family }

    fun say(text: String, undo: (suspend () -> Unit)? = null) {
        scope.launch {
            snackbars.currentSnackbarData?.dismiss()
            val answer = snackbars.showSnackbar(text, actionLabel = undo?.let { resources.getString(R.string.action_undo) }, withDismissAction = false)
            if (answer == SnackbarResult.ActionPerformed) undo?.invoke()
        }
    }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val added = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = context.contentResolver
                    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
                    val bytes = resolver.openInputStream(uri)?.use { stream ->
                        val out = ByteArrayOutputStream()
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = stream.read(buffer)
                            if (count < 0 || out.size() > FontStore.MAX_SIZE) break
                            out.write(buffer, 0, count)
                        }
                        out.toByteArray()
                    } ?: ByteArray(0)
                    graph.fonts.add(bytes, name)
                }.getOrDefault(FontAdded.Unreadable)
            }
            when (added) {
                is FontAdded.New -> say(resources.getString(R.string.fonts_added, added.font.family))
                is FontAdded.Known -> say(resources.getString(R.string.fonts_known, added.font.family))
                FontAdded.Unreadable -> say(resources.getString(R.string.fonts_unreadable))
            }
        }
    }

    fun delete(font: FontFile) {
        // A font file can be large: it is read for the undo and written back away from the main thread.
        scope.launch {
            val removed = withContext(Dispatchers.IO) { graph.fonts.delete(font.id) } ?: return@launch
            if (chosen == font.family && graph.fonts.fonts.value.none { it.family == font.family }) {
                graph.settings.update { it.copy(dashboardFont = null) }
            }
            say(resources.getString(R.string.fonts_deleted, font.family)) {
                withContext(Dispatchers.IO) { graph.fonts.restore(removed) }
                if (chosen == font.family) graph.settings.update { it.copy(dashboardFont = font.family) }
            }
        }
    }

    GroupedPage(stringResource(R.string.fonts_title), onBack, toasts = snackbars) {
        // Cabin comes with the app and can be the font of any dashboard; a family of the user's own by that name takes
        // its place.
        SettingsGroup(Modifier.selectableGroup()) {
            band {
                OptionRow(
                    title = stringResource(R.string.fonts_default),
                    state = stringResource(R.string.fonts_default_detail),
                    selected = chosen == null,
                    onSelect = { graph.settings.update { it.copy(dashboardFont = null) } },
                )
            }
            if (PageBuilder.CABIN !in families) {
                band {
                    OptionRow(
                        title = stringResource(R.string.fonts_cabin),
                        titleFont = Cabin,
                        state = stringResource(R.string.fonts_built_in),
                        selected = chosen == PageBuilder.CABIN,
                        onSelect = { graph.settings.update { it.copy(dashboardFont = PageBuilder.CABIN) } },
                    )
                }
            }
            for ((family, faces) in families) {
                band {
                    OptionRow(
                        title = family,
                        titleFont = rememberFamily(graph, faces.firstOrNull { it.weight == 400 && !it.italic } ?: faces.first()),
                        selected = chosen == family,
                        onSelect = { graph.settings.update { it.copy(dashboardFont = family) } },
                    )
                }
            }
        }
        SettingsGroup(
            label = stringResource(R.string.fonts_yours),
            note = stringResource(R.string.fonts_use, families.keys.firstOrNull() ?: PageBuilder.CABIN),
        ) {
            band {
                BandRow(
                    title = stringResource(R.string.fonts_add),
                    state = stringResource(R.string.fonts_formats),
                    glyph = Icons.Add,
                    onClick = { pick.launch(FONT_TYPES) },
                )
            }
            for (font in fonts) {
                band { FontRow(graph, font) { delete(font) } }
            }
        }
    }
}

/** One file of a family: its name in its own face, and its weight, style and format. */
@Composable
private fun FontRow(graph: AppGraph, font: FontFile, onDelete: () -> Unit) {
    val weights = listOf(
        R.string.fonts_weight_100, R.string.fonts_weight_200, R.string.fonts_weight_300, R.string.fonts_weight_400, R.string.fonts_weight_500,
        R.string.fonts_weight_600, R.string.fonts_weight_700, R.string.fonts_weight_800, R.string.fonts_weight_900,
    )
    val weight = stringResource(weights[((font.weight + 50) / 100 - 1).coerceIn(0, weights.lastIndex)])
    val italic = stringResource(R.string.fonts_italic)
    // A space that does not break keeps each dot with the word before it.
    val style = listOfNotNull(weight, italic.takeIf { font.italic }, font.format.uppercase()).joinToString("\u00A0· ")
    BandRow(
        title = font.family,
        titleLines = 2,
        titleFont = rememberFamily(graph, font),
        state = style,
        trailingControl = { RowIconButton(Icons.Delete, stringResource(R.string.fonts_delete, font.family), onDelete) },
    )
}

/** Android reads only TrueType and OpenType; until the file is read, or where it cannot be, the app's own font shows. */
@Composable
private fun rememberFamily(graph: AppGraph, font: FontFile): FontFamily? = key(font.id) {
    // Each file starts without a face: a band that shows another file after a delete never keeps the face before.
    produceState<FontFamily?>(null) {
        if (font.format != "ttf" && font.format != "otf") return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching { FontFamily(Typeface(android.graphics.Typeface.createFromFile(graph.fonts.file(font)))) }.getOrNull()
        }
    }.value
}

/** Fonts come under many MIME types, and often as files the picker does not know. */
private val FONT_TYPES = arrayOf(
    "font/*", "application/x-font-ttf", "application/x-font-otf", "application/font-sfnt", "application/vnd.ms-opentype",
    "application/font-woff", "application/octet-stream",
)
