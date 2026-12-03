package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.navigation.moved
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.canUndo
import io.github.hazymorning.zuhause.setTabs
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets
import io.github.hazymorning.zuhause.tabs

/**
 * Home's edit mode on the app: moves change the layout at once, taps and the headings' actions open the sheets. A
 * favourite's sheet takes it out of the favourites alone, a room's hides the room; each comes back from its sheet under
 * Hidden. The bottom bar's tabs move here and choose their glyphs in their sheets.
 */
@Composable
fun rememberHomeEdit(app: App, sheets: Sheets): HomeEdit {
    val bar = rememberEditBar(app)
    val tabs by app.state.collectUiState { it.tabs }
    return remember(app, sheets, bar, tabs) {
        HomeEdit(
            bar = bar,
            favourites =
            GridActions(
                onTap = { sheets.open(SheetKey.EditCard(it, EditPlace.Favourites)) },
                onMove = { card, before, _ ->
                    app.move(LayoutKey.Card(card), Container.Favourites, before?.let(LayoutKey::Card))
                },
            ),
            rooms =
            GridActions(
                onTap = { sheets.open(SheetKey.EditRoom(it, canOpen = true)) },
                onMove = { room, before, _ ->
                    app.move(LayoutKey.Room(room), Container.Home, before?.let(LayoutKey::Room))
                },
            ),
            tabs = tabs,
            tabActions =
            GridActions(
                onTap = { sheets.open(SheetKey.EditTab(it.name)) },
                onMove = { tab, before, after -> app.setTabs(tabs.moved(tab, before, after)) },
            ),
            onAddCard = { sheets.open(SheetKey.AddCard(room = null)) },
            onNewRoom = { sheets.open(SheetKey.NewRoom) },
            onReset = { sheets.open(SheetKey.Reset(room = null)) },
        )
    }
}

/** A room's edit mode on the app, as Home's; a card's sheet hides the card in the room. */
@Composable
fun rememberRoomEdit(app: App, sheets: Sheets, room: RoomId): RoomEdit {
    val bar = rememberEditBar(app)
    return remember(app, sheets, room, bar) {
        RoomEdit(
            bar = bar,
            cards =
            GridActions(
                onTap = { sheets.open(SheetKey.EditCard(it, EditPlace.Room)) },
                onMove = { card, before, after ->
                    app.moveInRoom(room = room, card = card, before = before, after = after)
                },
            ),
            onRoom = { sheets.open(SheetKey.EditRoom(room, canOpen = false)) },
            onAddCard = { sheets.open(SheetKey.AddCard(room)) },
            onReset = { sheets.open(SheetKey.Reset(room)) },
        )
    }
}

@Composable
internal fun rememberEditBar(app: App): EditBar {
    val mode = LocalEditMode.current
    val canUndo by app.state.collectUiState { it.changes.canUndo }
    val isEditing = mode.isOn
    return remember(app, mode, isEditing, canUndo) {
        EditBar(
            isEditing = isEditing,
            canUndo = canUndo,
            onEdit = mode::enter,
            onDone = mode::leave,
            onUndo = app::undo,
        )
    }
}
