package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.nameInRoom
import io.github.hazymorning.zuhause.card.roomBesides
import io.github.hazymorning.zuhause.design.control.Labelled
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.feature.Pages
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.feature.players
import io.github.hazymorning.zuhause.features
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.lights.lightsUiState
import io.github.hazymorning.zuhause.playerRows
import io.github.hazymorning.zuhause.room.roomName
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * A speaker without a card of its own on Music, or a TV on the remote, in edit mode: under its glyph, name and room as
 * its card shows them, what holds everywhere, the rows the blocks offer for it ([playerRows]), such as the players it
 * shows as one with; at the foot, in its words, taking it off that page, which ends with [onDone]. Null once it is
 * gone.
 */
@Composable
internal fun playerEditPage(app: App, key: SheetKey.EditPlayer, onDone: () -> Unit, pages: Pages): EditPage? {
    val subject = LayoutKey.Player(key.control)
    val player by app.state.collectUiState { state -> players(state).find { it.id == key.control } }
    val shown = player ?: return null
    return EditPage(
        title = nameInRoom(shown.name, shown.room, LocalConfiguration.current.locales[0]),
        subtitle = roomBesides(shown.name, shown.room),
        glyph = if (shown.isTv) Glyph.Tv else Glyph.Speaker,
        actions = listOf(removeHere(onRemove = { app.takeOff(key.place, subject) }, onDone = onDone)),
    ) {
        val rows = features.playerRows(app, pages, shown.id)
        if (rows.isNotEmpty()) Labelled(stringResource(R.string.edit_everywhere)) { SettingsGroup(rows = rows) }
    }
}

/**
 * A source of a TV on the remote in edit mode, there to take it off the remote: its one action, at its foot in its
 * words on the control's face, as taking off is everywhere, never in the accent; it ends with [onDone].
 */
@Composable
internal fun sourceEditPage(app: App, key: SheetKey.EditSource, onDone: () -> Unit): EditPage {
    val subject = LayoutKey.Source(key.tv, key.source)
    val tv by app.state.collectUiState { state -> players(state).find { it.id == key.tv }?.name }
    return EditPage(
        title = key.source,
        subtitle = tv,
        glyph = Glyph.Tv,
        actions = listOf(removeHere(onRemove = { app.takeOff(EditPlace.Remote, subject) }, onDone = onDone)),
    )
}

/**
 * A room on Lights in edit mode, from its heading there, to take it off Lights with all its lights: its one action, at
 * its foot in its words on the control's face, as taking off is everywhere, which ends with [onDone]; the list behind
 * Add brings each light back. Null once Lights shows the room no more.
 */
@Composable
internal fun lightsRoomEditPage(app: App, key: SheetKey.EditLightsRoom, onDone: () -> Unit): EditPage? {
    val rooms by app.state.collectUiState { state -> lightsUiState(state).rooms.map { it.summary } }
    val room = rooms.find { it.id == key.room } ?: return null
    return EditPage(
        title = roomName(room),
        subtitle = tabName(Tab.Lights),
        glyph = Glyph.Lights,
        actions = listOf(removeHere(onRemove = { app.removeFromLights(key.room) }, onDone = onDone)),
    )
}
