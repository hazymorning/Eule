package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/**
 * Music in edit mode ([isEditing]): its speakers move, a tap opens a speaker's sheet, and a speaker set down on the
 * edit bar leaves Music alone.
 */
data class MusicEdit(val isEditing: Boolean = false, val speakers: GridActions<ControlId> = GridActions())

/**
 * Music's edit mode on the app: the speakers take an order of Music's own; a tap opens the sheet of a speaker's card,
 * or, for a speaker without one, the speaker's.
 */
@Composable
fun rememberMusicEdit(app: App, sheets: Sheets): MusicEdit {
    val isEditing = LocalEditMode.current.isOn
    return remember(app, sheets, isEditing) {
        MusicEdit(
            isEditing = isEditing,
            speakers =
            GridActions(
                onTap = { control ->
                    val card = app.cardOf(control)
                    sheets.open(
                        if (card != null) {
                            SheetKey.EditCard(card, EditPlace.Music)
                        } else {
                            SheetKey.EditPlayer(control, EditPlace.Music)
                        },
                    )
                },
                onMove = { speaker, before, _ ->
                    app.move(LayoutKey.Player(speaker), Container.Music, before?.let(LayoutKey::Player))
                },
                onRemove = { app.takeOff(EditPlace.Music, LayoutKey.Player(it)) },
            ),
        )
    }
}

// The card a player is the main control of, if it has one.
private fun App.cardOf(control: ControlId) =
    state.value.layout
        ?.statusCards
        ?.find { it.mainControl == control }
        ?.key
