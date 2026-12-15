package io.github.hazymorning.malu.ui.cards

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.content.Cards
import io.github.hazymorning.malu.content.Cards.deviceClass
import io.github.hazymorning.malu.content.MaluStyle
import io.github.hazymorning.malu.content.withMaluStyle
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ha.EntityState
import io.github.hazymorning.malu.ui.BandRow
import io.github.hazymorning.malu.ui.Field
import io.github.hazymorning.malu.ui.GroupedPage
import io.github.hazymorning.malu.ui.LazyBand
import io.github.hazymorning.malu.ui.PageHeader
import io.github.hazymorning.malu.ui.SettingsGroup
import io.github.hazymorning.malu.ui.Toasts
import io.github.hazymorning.malu.ui.blocks.NameDialog
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme
import kotlinx.coroutines.launch

enum class CardKind(val title: Int, val hint: Int, val icon: String, val domains: Set<String>) {
    LIGHT(R.string.card_light, R.string.card_light_hint, "lightbulb", setOf("light")),
    SWITCH(R.string.card_switch, R.string.card_switch_hint, "power", setOf("switch", "input_boolean", "fan", "automation", "siren", "humidifier")),
    THERMOSTAT(R.string.card_thermostat, R.string.card_thermostat_hint, "thermostat", setOf("climate")),
    READING(R.string.card_reading, R.string.card_reading_hint, "sensor", setOf("sensor", "binary_sensor")),
    STARTER(R.string.card_starter, R.string.card_starter_hint, "palette", setOf("scene", "script")),
    MEDIA(R.string.card_media, R.string.card_media_hint, "music", setOf("media_player")),
    CAMERA(R.string.card_camera, R.string.card_camera_hint, "camera", setOf("camera")),
    HEADING(R.string.card_heading, R.string.card_heading_hint, "title", emptySet()),
    OWN(R.string.card_own, R.string.card_own_hint, "code", emptySet()),
}

/** The new card goes right after the module [after], into the views that module shows in, or else at the end. */
@Composable
fun AddCardScreen(graph: AppGraph, after: String?, onBack: () -> Unit, onAdded: (Block) -> Unit, onOwn: (Block) -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbars = remember { SnackbarHostState() }
    val catalog by graph.catalog.catalog.collectAsStateWithLifecycle()
    val library by graph.library.library.collectAsStateWithLifecycle()
    var kind by rememberSaveable { mutableStateOf<CardKind?>(null) }
    val query = rememberTextFieldState()
    var naming by rememberSaveable { mutableStateOf<CardKind?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    val entities = catalog?.entities.orEmpty()

    fun inPlace(content: String): String {
        val views = after?.let { library[it] }?.let { Cards.viewsOf(it.content) }.orEmpty()
        return if (views.isEmpty()) content else Cards.inViews(content, views)
    }

    // Cards are made for the Malu style: on a dashboard without any stylesheet the first one brings it along.
    fun add(name: String, content: String) {
        if (graph.library.library.value.of(BlockKind.STYLE).isEmpty()) {
            graph.library.update { it.withMaluStyle(MaluStyle.blocks(Cards.Texts(context), music = MaluStyle.needsMusic(it))) }
        }
        onAdded(graph.library.add(BlockKind.MODULE, name, inPlace(content), after))
    }

    fun choose(option: CardKind) {
        when (option) {
            CardKind.HEADING, CardKind.OWN -> {
                naming = option
                name = if (option == CardKind.OWN) resources.getString(R.string.modules_default_name, library.of(BlockKind.MODULE).size + 1) else ""
            }
            else -> kind = option
        }
    }

    BackHandler(enabled = kind != null) {
        kind = null
        query.clearText()
    }

    Box(Modifier.fillMaxSize()) {
        val chosen = kind
        if (chosen == null) {
            val styles = library.of(BlockKind.STYLE)
            // A dashboard with stylesheets of its own is asked, never changed behind its back.
            val asked = styles.isNotEmpty() && styles.none { it.enabled && MaluStyle.MARK in it.content }
            val switchedOff = styles.any { MaluStyle.MARK in it.content }
            GroupedPage(title = stringResource(R.string.card_add), hint = stringResource(R.string.card_add_hint), onBack = onBack) {
                if (asked) {
                    SettingsGroup {
                        band {
                            BandRow(
                                title = stringResource(if (switchedOff) R.string.card_style_enable else R.string.card_style_add),
                                state = stringResource(R.string.card_style_missing),
                                glyph = Icons.Palette,
                                onClick = {
                                    graph.library.update { it.withMaluStyle(MaluStyle.blocks(Cards.Texts(context), music = MaluStyle.needsMusic(it))) }
                                    val done = if (switchedOff) R.string.card_style_enabled else R.string.card_style_added
                                    scope.launch { snackbars.showSnackbar(resources.getString(done)) }
                                },
                                modifier = Modifier.testTag("card-style"),
                            )
                        }
                    }
                }
                SettingsGroup {
                    CardKind.entries.forEach { option ->
                        val count = entities.count { it.domain in option.domains }
                        if (option.domains.isNotEmpty() && catalog != null && count == 0) return@forEach
                        band {
                            BandRow(
                                title = stringResource(option.title),
                                state = stringResource(option.hint),
                                glyph = Icons.symbol(option.icon),
                                onClick = { choose(option) },
                                modifier = Modifier.testTag("card-${option.name.lowercase()}"),
                            )
                        }
                    }
                }
            }
        } else {
            // Named and sorted once for the kind; a search only filters, which keeps the order.
            val candidates = remember(entities, chosen) {
                entities.filter { it.domain in chosen.domains }.map { it to it.friendlyName.lowercase() }.sortedBy { it.second }
            }
            val typed = query.text.toString()
            val found = remember(candidates, typed) {
                val words = typed.trim().lowercase().split(' ').filter { it.isNotEmpty() }
                candidates.filter { (entity, name) -> words.all { name.contains(it) || entity.entityId.contains(it) } }.map { it.first }
            }
            LazyColumn(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding(),
                contentPadding = PaddingValues(start = Spacing.edge, end = Spacing.edge, bottom = Spacing.foot),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.section)) {
                        PageHeader(
                            title = stringResource(chosen.title),
                            hint = stringResource(R.string.card_choose_entity),
                            onBack = {
                                kind = null
                                query.clearText()
                            },
                        )
                        Field(
                            state = query,
                            label = stringResource(R.string.card_search),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        )
                    }
                }
                if (found.isEmpty()) {
                    item {
                        Column {
                            Spacer(Modifier.height(Spacing.section))
                            Column(Modifier.padding(horizontal = Spacing.inset), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
                                Text(
                                    stringResource(if (catalog == null) R.string.card_no_catalog else R.string.card_none_found),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    stringResource(if (catalog == null) R.string.card_no_catalog_message else R.string.card_none_found_message),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaluTheme.palette.inkMuted,
                                )
                            }
                        }
                    }
                }
                itemsIndexed(found, key = { _, entity -> entity.entityId }) { index, entity ->
                    LazyBand(index, found.size) {
                        BandRow(
                            title = entity.friendlyName,
                            state = entity.entityId,
                            stateLines = 1,
                            glyph = Icons.symbol(iconOf(entity)),
                            onClick = { add(entity.friendlyName, Cards.card(entity, Cards.Texts(context))) },
                        )
                    }
                }
            }
        }
        Toasts(snackbars, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }

    naming?.let { option ->
        NameDialog(
            title = stringResource(option.title),
            confirm = stringResource(R.string.action_create),
            initial = name,
            onConfirm = { text ->
                naming = null
                if (option == CardKind.HEADING) {
                    add(text, Cards.sectionTitle(text))
                } else {
                    val starter = inPlace(resources.getString(R.string.modules_starter))
                    onOwn(graph.library.add(BlockKind.MODULE, text, starter, after))
                }
            },
            onDismiss = { naming = null },
        )
    }
}

private fun iconOf(entity: EntityState): String = when (entity.domain) {
    "light" -> "lightbulb"
    "fan" -> "fan"
    "switch" -> "power"
    "climate" -> "thermostat"
    "scene" -> "palette"
    "script" -> "script"
    "media_player" -> "music"
    "camera" -> "camera"
    "sensor", "binary_sensor" -> when (entity.deviceClass()) {
        "temperature" -> "temperature"
        "humidity" -> "humidity"
        else -> "sensor"
    }
    else -> "toggle"
}
