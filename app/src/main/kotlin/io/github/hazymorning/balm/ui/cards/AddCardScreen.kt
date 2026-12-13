package io.github.hazymorning.balm.ui.cards

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.balm.AppGraph
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.content.BalmStyle
import io.github.hazymorning.balm.content.Cards
import io.github.hazymorning.balm.content.Cards.deviceClass
import io.github.hazymorning.balm.data.Block
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.ha.EntityState
import io.github.hazymorning.balm.ui.Card
import io.github.hazymorning.balm.ui.Field
import io.github.hazymorning.balm.ui.Header
import io.github.hazymorning.balm.ui.ListRow
import io.github.hazymorning.balm.ui.QuietButton
import io.github.hazymorning.balm.ui.StateMessage
import io.github.hazymorning.balm.ui.Toasts
import io.github.hazymorning.balm.ui.blocks.NameDialog
import io.github.hazymorning.balm.ui.theme.Icons
import io.github.hazymorning.balm.ui.theme.Space
import kotlinx.coroutines.launch

enum class CardKind(val title: Int, val hint: Int, val icon: String, val domains: Set<String>) {
    LIGHT(R.string.card_light, R.string.card_light_hint, "lightbulb", setOf("light")),
    SWITCH(R.string.card_switch, R.string.card_switch_hint, "power", setOf("switch", "input_boolean", "fan", "automation", "siren", "humidifier")),
    THERMOSTAT(R.string.card_thermostat, R.string.card_thermostat_hint, "thermostat", setOf("climate")),
    READING(R.string.card_reading, R.string.card_reading_hint, "sensor", setOf("sensor", "binary_sensor")),
    STARTER(R.string.card_starter, R.string.card_starter_hint, "palette", setOf("scene", "script")),
    MEDIA(R.string.card_media, R.string.card_media_hint, "music", setOf("media_player")),
    CAMERA(R.string.card_camera, R.string.card_camera_hint, "camera", setOf("camera")),
    HEADING(R.string.card_heading, R.string.card_heading_hint, "add", emptySet()),
    OWN(R.string.card_own, R.string.card_own_hint, "add", emptySet()),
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
    var query by rememberSaveable { mutableStateOf("") }
    var naming by rememberSaveable { mutableStateOf<CardKind?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    // Cards made for the Balm style look plain on a dashboard without it.
    val styled = library.enabled(BlockKind.STYLE).any { it.content.contains(BalmStyle.MARK) }
    val entities = catalog?.entities.orEmpty()

    fun inPlace(content: String): String {
        val views = after?.let { library[it] }?.let { Cards.viewsOf(it.content) }.orEmpty()
        return if (views.isEmpty()) content else Cards.inViews(content, views)
    }

    fun add(name: String, content: String) {
        onAdded(graph.library.add(BlockKind.MODULE, name, inPlace(content), after))
    }

    BackHandler(enabled = kind != null) {
        kind = null
        query = ""
    }

    Box(Modifier.fillMaxSize()) {
        val chosen = kind
        if (chosen == null) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Space.xxl)) {
                item { Header(title = stringResource(R.string.card_add), subtitle = stringResource(R.string.card_add_hint), onBack = onBack) }
                if (!styled) {
                    item {
                        Card(Modifier.padding(horizontal = Space.l).padding(bottom = Space.l).fillMaxWidth()) {
                            Column(Modifier.padding(Space.xl), verticalArrangement = Arrangement.spacedBy(Space.m)) {
                                Text(stringResource(R.string.card_style_missing), style = MaterialTheme.typography.bodyMedium)
                                QuietButton(stringResource(R.string.card_style_add), onClick = {
                                    val texts = Cards.Texts(context)
                                    graph.library.addAll(
                                        listOf(
                                            Block(kind = BlockKind.STYLE, name = texts.string(R.string.example_style), content = BalmStyle.STYLESHEET),
                                            Block(kind = BlockKind.SCRIPT, name = texts.string(R.string.example_script), content = BalmStyle.SCRIPT),
                                            Block(kind = BlockKind.MODULE, name = texts.string(R.string.example_icons), content = BalmStyle.ICONS),
                                        ),
                                    )
                                    scope.launch { snackbars.showSnackbar(resources.getString(R.string.card_style_added)) }
                                })
                            }
                        }
                    }
                }
                item {
                    Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                        CardKind.entries.forEach { option ->
                            val count = entities.count { it.domain in option.domains }
                            if (option.domains.isNotEmpty() && catalog != null && count == 0) return@forEach
                            ListRow(
                                title = stringResource(option.title),
                                subtitle = stringResource(option.hint),
                                icon = Icons.symbol(option.icon),
                                onClick = {
                                    when (option) {
                                        CardKind.HEADING, CardKind.OWN -> {
                                            naming = option
                                            name = if (option == CardKind.OWN) resources.getString(R.string.modules_default_name, library.of(BlockKind.MODULE).size + 1) else ""
                                        }
                                        else -> kind = option
                                    }
                                },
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
            val found = remember(candidates, query) {
                val words = query.trim().lowercase().split(' ').filter { it.isNotEmpty() }
                candidates.filter { (entity, name) -> words.all { name.contains(it) || entity.entityId.contains(it) } }.map { it.first }
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Space.xxl)) {
                item {
                    Header(
                        title = stringResource(chosen.title),
                        subtitle = stringResource(R.string.card_choose_entity),
                        onBack = {
                            kind = null
                            query = ""
                        },
                    )
                }
                item {
                    Field(
                        value = query,
                        onValueChange = { query = it },
                        label = stringResource(R.string.card_search),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        modifier = Modifier.padding(horizontal = Space.l).padding(bottom = Space.l),
                    )
                }
                if (found.isEmpty()) {
                    item {
                        StateMessage(
                            title = stringResource(if (catalog == null) R.string.card_no_catalog else R.string.card_none_found),
                            message = stringResource(if (catalog == null) R.string.card_no_catalog_message else R.string.card_none_found_message),
                            icon = Icons.Search,
                            modifier = Modifier.heightIn(min = 280.dp),
                        )
                    }
                }
                items(found, key = { it.entityId }) { entity ->
                    Card(Modifier.padding(horizontal = Space.l).padding(bottom = Space.s).fillMaxWidth()) {
                        ListRow(
                            title = entity.friendlyName,
                            subtitle = entity.entityId,
                            icon = Icons.symbol(iconOf(entity)),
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
            value = name,
            onValueChange = { name = it },
            onConfirm = {
                val text = name.trim()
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
