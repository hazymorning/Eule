package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/**
 * Home's edit mode on the app: moves change the layout at once; a card set down on the edit bar leaves the favourites
 * or a section of the user's own, a room Home, each alone, and comes back by the list behind Add. A tap on a card opens
 * its sheet, a tap on a room the room ([onOpenRoom]).
 */
@Composable
fun rememberHomeEdit(app: App, sheets: Sheets, onOpenRoom: (RoomId) -> Unit): HomeEdit {
    val isEditing = LocalEditMode.current.isOn
    val open by rememberUpdatedState(onOpenRoom)
    return remember(app, sheets, isEditing) {
        HomeEdit(
            isEditing = isEditing,
            favourites =
            GridActions(
                onTap = { sheets.open(SheetKey.EditCard(it, EditPlace.Favourites)) },
                onMove = { card, before, _ ->
                    app.move(LayoutKey.Card(card), Container.Favourites, before?.let(LayoutKey::Card))
                },
                onRemove = { app.takeOff(EditPlace.Favourites, LayoutKey.Card(it)) },
            ),
            rooms =
            GridActions(
                onTap = { open(it) },
                onMove = { room, before, _ ->
                    app.move(LayoutKey.Room(room), Container.Home, before?.let(LayoutKey::Room))
                },
                onRemove = { app.setOnHome(it, isShown = false) },
            ),
            own = { section ->
                val place = EditPlace.Own(section)
                GridActions(
                    onTap = { sheets.open(SheetKey.EditCard(it, place)) },
                    onMove = { card, before, _ ->
                        app.moveOnHome(card, from = Section.Own(section), to = Section.Own(section), before = before)
                    },
                    onRemove = { app.takeOff(place, LayoutKey.Card(it)) },
                )
            },
            onMoveCard = { card, from, to, before -> app.moveOnHome(card, from, to, before) },
            onMoveSection = { section, before -> app.moveHomeSection(section, before) },
            onSection = { sheets.open(SheetKey.EditSection(it)) },
            onNewSection = { sheets.open(SheetKey.NewSection(room = null, isFromList = false)) },
            onReset = { sheets.open(SheetKey.Reset(room = null)) },
        )
    }
}

/**
 * A room's edit mode on the app, as Home's: a card or a section moved changes the layout at once, a card set down on
 * the edit bar leaves the room's page alone.
 */
@Composable
fun rememberRoomEdit(app: App, sheets: Sheets, room: RoomId): RoomEdit {
    val isEditing = LocalEditMode.current.isOn
    return remember(app, sheets, room, isEditing) {
        RoomEdit(
            isEditing = isEditing,
            cards =
            GridActions(
                onTap = { sheets.open(SheetKey.EditCard(it, EditPlace.Room)) },
                onMove = { card, before, after ->
                    app.moveInRoom(room = room, card = card, before = before, after = after)
                },
                onRemove = { app.takeOff(EditPlace.Room, LayoutKey.Card(it)) },
            ),
            onMoveCard = { card, section, before -> app.moveCard(card, section, before) },
            onMoveSection = { section, before -> app.moveSection(room, section, before) },
            onSection = { sheets.open(SheetKey.EditSection(it)) },
            onNewSection = { sheets.open(SheetKey.NewSection(room, isFromList = false)) },
            onRoom = { sheets.open(SheetKey.EditRoom(room)) },
            onReset = { sheets.open(SheetKey.Reset(room)) },
        )
    }
}
