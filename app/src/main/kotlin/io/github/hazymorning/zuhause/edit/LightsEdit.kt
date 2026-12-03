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
 * Lights in edit mode: its rooms move by their grips, its lights within their room; a tap on a room's heading opens
 * the room's sheet ([onRoom]), a tap on a light, a hidden one too, the light's.
 */
data class LightsEdit(
    val bar: EditBar = EditBar(),
    val rooms: GridActions<RoomId> = GridActions(),
    val lights: GridActions<CardKey> = GridActions(),
    val onRoom: (RoomId) -> Unit = {},
    val onMoveLight: (room: RoomId, light: CardKey, before: CardKey?, after: CardKey?) -> Unit = { _, _, _, _ -> },
)

/** Lights' edit mode on the app: the rooms take an order of Lights' own, a light moves within its room. */
@Composable
fun rememberLightsEdit(app: App, sheets: Sheets): LightsEdit {
    val bar = rememberEditBar(app)
    return remember(app, sheets, bar) {
        LightsEdit(
            bar = bar,
            rooms =
            GridActions(
                onMove = { room, before, _ ->
                    app.move(LayoutKey.Room(room), Container.Lights, before?.let(LayoutKey::Room))
                },
            ),
            lights = GridActions(onTap = { sheets.open(SheetKey.EditCard(it, EditPlace.Lights)) }),
            onRoom = { sheets.open(SheetKey.EditRoom(it, canOpen = true)) },
            onMoveLight = { room, light, before, after ->
                app.moveInRoom(room = room, card = light, before = before, after = after)
            },
        )
    }
}
