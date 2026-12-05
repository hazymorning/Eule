package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/**
 * Lights in edit mode ([isEditing]): its rooms move by their grips, its lights within their room; a tap on a room's
 * heading or grip opens what changes the room there ([onRoom]), a tap on a light the light's sheet, and a light set
 * down on the edit bar leaves Lights alone.
 */
data class LightsEdit(
    val isEditing: Boolean = false,
    val rooms: GridActions<RoomId> = GridActions(),
    val lights: GridActions<CardKey> = GridActions(),
    val onRoom: (RoomId) -> Unit = {},
    val onMoveLight: (room: RoomId, light: CardKey, before: CardKey?, after: CardKey?) -> Unit = { _, _, _, _ -> },
)

/** Lights' edit mode on the app: the rooms take an order of Lights' own, a light moves within its room. */
@Composable
fun rememberLightsEdit(app: App, sheets: Sheets): LightsEdit {
    val isEditing = LocalEditMode.current.isOn
    return remember(app, sheets, isEditing) {
        val openRoom = { room: RoomId -> sheets.open(SheetKey.EditLightsRoom(room)) }
        LightsEdit(
            isEditing = isEditing,
            rooms =
            GridActions(
                onTap = openRoom,
                onMove = { room, before, _ ->
                    app.move(LayoutKey.Room(room), Container.Lights, before?.let(LayoutKey::Room))
                },
            ),
            lights =
            GridActions(
                onTap = { sheets.open(SheetKey.EditCard(it, EditPlace.Lights)) },
                onRemove = { app.takeOff(EditPlace.Lights, LayoutKey.Card(it)) },
            ),
            onRoom = openRoom,
            onMoveLight = { room, light, before, after ->
                app.moveInRoom(room = room, card = light, before = before, after = after)
            },
        )
    }
}
