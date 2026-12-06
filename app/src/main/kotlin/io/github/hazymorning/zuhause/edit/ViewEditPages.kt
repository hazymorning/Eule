package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.lights.lightsUiState
import io.github.hazymorning.zuhause.media.players
import io.github.hazymorning.zuhause.room.roomName
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * A speaker without a card of its own on Music, or a TV on the remote, in edit mode: under its name and room as its
 * card shows them, what holds on that page, its place among Music's speakers and taking it off, which ends with
 * [onDone], and the players it shows as one with. Null once it is gone.
 */
@Composable
internal fun playerEditPage(
    app: App,
    key: SheetKey.EditPlayer,
    onDone: () -> Unit,
    onOpenBundle: (ControlId) -> Unit,
): EditPage? {
    val subject = LayoutKey.Player(key.control)
    val player by app.state.collectUiState { state -> players(state).find { it.id == key.control } }
    val place by app.state.collectUiState { state -> placeOf(state.orderAt(key.place, subject), subject) }
    val shown = player ?: return null
    return EditPage(title = shown.name, subtitle = shown.room) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
            OnThisPage {
                place?.let { at ->
                    PlaceKeys(place = at, towards = Towards.Ends) { by -> app.moveAt(key.place, subject, by) }
                }
                RemoveKey(onRemove = { app.takeOff(key.place, subject) }, onDone = onDone)
            }
            BundleLink(app = app, main = shown.id, onOpen = onOpenBundle)
        }
    }
}

/** A source of a TV on the remote in edit mode: taking it off the remote, which ends with [onDone]. */
@Composable
internal fun sourceEditPage(app: App, key: SheetKey.EditSource, onDone: () -> Unit): EditPage {
    val subject = LayoutKey.Source(key.tv, key.source)
    val tv by app.state.collectUiState { state -> players(state).find { it.id == key.tv }?.name }
    return EditPage(title = key.source, subtitle = tv) {
        OnThisPage { RemoveKey(onRemove = { app.takeOff(EditPlace.Remote, subject) }, onDone = onDone) }
    }
}

/**
 * A room on Lights in edit mode, from its heading there: its place among the rooms of Lights, and taking it off
 * Lights with all its lights, which ends with [onDone]; the list behind Add brings each light back. Null once Lights
 * shows the room no more.
 */
@Composable
internal fun lightsRoomEditPage(app: App, key: SheetKey.EditLightsRoom, onDone: () -> Unit): EditPage? {
    val subject = LayoutKey.Room(key.room)
    val rooms by app.state.collectUiState { state -> lightsUiState(state).rooms.map { it.summary } }
    val room = rooms.find { it.id == key.room } ?: return null
    val order = rooms.map { LayoutKey.Room(it.id) }
    return EditPage(title = roomName(room), subtitle = tabName(Tab.Lights)) {
        OnThisPage {
            placeOf(order, subject)?.let { at ->
                PlaceKeys(place = at, towards = Towards.Ends) { by ->
                    val to = at.at + by
                    val moved = (order - subject).toMutableList().apply { add(to, subject) }
                    app.move(subject, Container.Lights, moved.getOrNull(to + 1))
                }
            }
            RemoveKey(onRemove = { app.removeFromLights(key.room) }, onDone = onDone)
        }
    }
}

// Where [subject] stands in [order]; null where it is not among it.
private fun placeOf(order: List<LayoutKey>, subject: LayoutKey): PagePlace? =
    PagePlace(at = order.indexOf(subject), of = order.size).takeIf { subject in order }
