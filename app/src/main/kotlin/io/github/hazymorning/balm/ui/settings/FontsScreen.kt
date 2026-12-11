package io.github.hazymorning.balm.ui.settings

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Typeface
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.balm.AppGraph
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.data.FontAdded
import io.github.hazymorning.balm.data.FontFile
import io.github.hazymorning.balm.data.FontStore
import io.github.hazymorning.balm.ui.Card
import io.github.hazymorning.balm.ui.Header
import io.github.hazymorning.balm.ui.PrimaryButton
import io.github.hazymorning.balm.ui.SectionTitle
import io.github.hazymorning.balm.ui.Toasts
import io.github.hazymorning.balm.ui.theme.BalmTheme
import io.github.hazymorning.balm.ui.theme.Icons
import io.github.hazymorning.balm.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * The user's own fonts: added from a file on the phone, shown in themselves, and one of them chosen for the whole
 * dashboard. Pages load them from the phone only; every stylesheet can use them by their family's name.
 */
@Composable
fun FontsScreen(graph: AppGraph, onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val palette = BalmTheme.palette
    val scope = rememberCoroutineScope()
    val snackbars = remember { SnackbarHostState() }
    val fonts by graph.fonts.fonts.collectAsStateWithLifecycle()
    val chosen = graph.settings.settings.collectAsStateWithLifecycle().value.dashboardFont
    val families = fonts.groupBy { it.family }

    fun say(text: String, undo: (() -> Unit)? = null) {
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

    // The button at the bottom, measured with the system's bar under it: the list ends above it, and so do toasts.
    var bar by remember { mutableIntStateOf(0) }
    val above = with(LocalDensity.current) { bar.toDp() }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().testTag("fonts"), contentPadding = PaddingValues(bottom = above + Space.xl)) {
            item { Header(title = stringResource(R.string.fonts_title), subtitle = stringResource(R.string.fonts_hint), onBack = onBack) }
            if (fonts.isEmpty()) {
                item {
                    Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                        Column(Modifier.padding(Space.xl), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                            Text(stringResource(R.string.fonts_empty), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.fonts_empty_message), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                        }
                    }
                }
            } else {
                item { SectionTitle(stringResource(R.string.fonts_dashboard)) }
                item {
                    Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                        Column(Modifier.selectableGroup()) {
                            FamilyRow(graph, stringResource(R.string.fonts_default), null, chosen == null) {
                                graph.settings.update { it.copy(dashboardFont = null) }
                            }
                            for ((family, faces) in families) {
                                FamilyRow(graph, family, faces.firstOrNull { it.weight == 400 && !it.italic } ?: faces.first(), chosen == family) {
                                    graph.settings.update { it.copy(dashboardFont = family) }
                                }
                            }
                        }
                    }
                }
                item { SectionTitle(stringResource(R.string.fonts_yours)) }
                item {
                    Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                        for (font in fonts) {
                            FontRow(graph, font) {
                                val removed = graph.fonts.delete(font.id) ?: return@FontRow
                                if (chosen == font.family && graph.fonts.fonts.value.none { it.family == font.family }) {
                                    graph.settings.update { it.copy(dashboardFont = null) }
                                }
                                say(resources.getString(R.string.fonts_deleted, font.family)) {
                                    graph.fonts.restore(removed)
                                    if (chosen == font.family) graph.settings.update { it.copy(dashboardFont = font.family) }
                                }
                            }
                        }
                    }
                }
                item {
                    Text(
                        stringResource(R.string.fonts_use, families.keys.first()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                        modifier = Modifier.padding(start = Space.screen + Space.xs, end = Space.screen, top = Space.l),
                    )
                }
            }
        }
        PrimaryButton(
            text = stringResource(R.string.fonts_add),
            onClick = { pick.launch(FONT_TYPES) },
            icon = Icons.Add,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { bar = it.height }
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Space.l, vertical = Space.m)
                .testTag("add-font"),
        )
        Toasts(snackbars, Modifier.align(Alignment.BottomCenter).padding(bottom = above))
    }
}

@Composable
private fun FamilyRow(graph: AppGraph, title: String, sample: FontFile?, selected: Boolean, onSelect: () -> Unit) {
    val palette = BalmTheme.palette
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(horizontal = Space.xl, vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = palette.accent))
        Spacer(Modifier.size(Space.l))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = sample?.let { rememberFamily(graph, it) },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FontRow(graph: AppGraph, font: FontFile, onDelete: () -> Unit) {
    val palette = BalmTheme.palette
    val weights = listOf(
        R.string.fonts_weight_100, R.string.fonts_weight_200, R.string.fonts_weight_300, R.string.fonts_weight_400, R.string.fonts_weight_500,
        R.string.fonts_weight_600, R.string.fonts_weight_700, R.string.fonts_weight_800, R.string.fonts_weight_900,
    )
    val weight = stringResource(weights[((font.weight + 50) / 100 - 1).coerceIn(0, weights.lastIndex)])
    val style = if (font.italic) "$weight · ${stringResource(R.string.fonts_italic)}" else weight
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(start = Space.xl, end = Space.s, top = Space.m, bottom = Space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(
                font.family,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = rememberFamily(graph, font),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text("$style · ${font.format.uppercase()}", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        }
        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete-font")) {
            Icon(Icons.Delete, contentDescription = stringResource(R.string.fonts_delete, font.family), tint = palette.inkMuted)
        }
    }
}

/**
 * The font itself, to show its name in it. Android reads TrueType and OpenType; the file is read away from the main
 * thread, as a large one takes a moment, and until then, or when Android cannot read it, the name shows in the app's
 * own font.
 */
@Composable
private fun rememberFamily(graph: AppGraph, font: FontFile): FontFamily? = produceState<FontFamily?>(null, font.id) {
    if (font.format != "ttf" && font.format != "otf") return@produceState
    value = withContext(Dispatchers.IO) {
        runCatching { FontFamily(Typeface(android.graphics.Typeface.createFromFile(graph.fonts.file(font)))) }.getOrNull()
    }
}.value

/** What the system's file picker offers: fonts under their many names, and files it does not know. */
private val FONT_TYPES = arrayOf(
    "font/*", "application/x-font-ttf", "application/x-font-otf", "application/font-sfnt", "application/vnd.ms-opentype",
    "application/font-woff", "application/octet-stream",
)
