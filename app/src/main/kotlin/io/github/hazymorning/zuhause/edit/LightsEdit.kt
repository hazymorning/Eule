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
 * Lights in edit mode ([isEditing]): its rooms move by their headings, as sections do ([onMoveRoom], before the room
 * they now lie before), its lights within their room; a tap on a room's heading opens what changes the room there
 * ([onRoom]), a tap on a light the light's sheet, and a light set down on the edit bar leaves Lights alone.
 */
data class LightsEdit(
    val isEditing: Boolean = false,
    val lights: GridActions<CardKey> = GridActions(),
    val onRoom: (RoomId) -> Unit = {},
    val onMoveRoom: (room: RoomId, before: RoomId?) -> Unit = { _, _ -> },
    val onMoveLight: (room: RoomId, light: CardKey, before: CardKey?, after: CardKey?) -> Unit = { _, _, _, _ -> },
)

/** Lights' edit mode on the app: the rooms take an order of Lights' own, a light moves within its room. */
@Composable
fun rememberLightsEdit(app: App, sheets: Sheets): LightsEdit {
    val isEditing = LocalEditMode.current.isOn
    return remember(app, sheets, isEditing) {
        LightsEdit(
            isEditing = isEditing,
            lights =
            GridActions(
                onTap = { sheets.open(SheetKey.EditCard(it, EditPlace.Lights)) },
                onRemove = { app.takeOff(EditPlace.Lights, LayoutKey.Card(it)) },
            ),
            onRoom = { room -> sheets.open(SheetKey.EditLightsRoom(room)) },
            onMoveRoom = { room, before ->
                app.move(LayoutKey.Room(room), Container.Lights, before?.let(LayoutKey::Room))
            },
            onMoveLight = { room, light, before, after ->
                app.moveInRoom(room = room, card = light, before = before, after = after)
            },
        )
    }
}
