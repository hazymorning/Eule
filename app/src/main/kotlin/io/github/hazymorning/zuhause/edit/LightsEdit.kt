package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/** Lights in edit mode: its rooms move, its lights leave Lights alone and come back. */
data class LightsEdit(
    val bar: EditBar = EditBar(),
    val rooms: GridActions<RoomId> = GridActions(),
    val lights: GridActions<CardKey> = GridActions(),
    val onRestore: (CardKey) -> Unit = {},
)

/** Lights' edit mode on the app: the rooms take an order of Lights' own, a badge takes a light out of Lights alone. */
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
            lights =
            GridActions(
                onTap = { sheets.open(SheetKey.EditCard(it, isFavourite = false)) },
                onRemove = { app.setShownIn(Container.Lights, LayoutKey.Card(it), isShown = false) },
            ),
            onRestore = { app.setShownIn(Container.Lights, LayoutKey.Card(it), isShown = true) },
        )
    }
}
