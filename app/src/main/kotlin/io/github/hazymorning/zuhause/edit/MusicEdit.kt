package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/** Music in edit mode: its speakers move, leave Music alone and come back. */
data class MusicEdit(
    val bar: EditBar = EditBar(),
    val speakers: GridActions<ControlId> = GridActions(),
    val onRestore: (ControlId) -> Unit = {},
)

/**
 * Music's edit mode on the app: the speakers take an order of Music's own and a badge takes one out of Music alone; a
 * tap changes a speaker's card, where it has one.
 */
@Composable
fun rememberMusicEdit(app: App, sheets: Sheets): MusicEdit {
    val bar = rememberEditBar(app)
    return remember(app, sheets, bar) {
        MusicEdit(
            bar = bar,
            speakers =
            GridActions(
                onTap = { control ->
                    app.cardOf(control)?.let { sheets.open(SheetKey.EditCard(it, isFavourite = false)) }
                },
                onMove = { speaker, before, _ ->
                    app.move(LayoutKey.Player(speaker), Container.Music, before?.let(LayoutKey::Player))
                },
                onRemove = { app.setShownIn(Container.Music, LayoutKey.Player(it), isShown = false) },
            ),
            onRestore = { app.setShownIn(Container.Music, LayoutKey.Player(it), isShown = true) },
        )
    }
}

// The card a player is the main control of, if it has one.
private fun App.cardOf(control: ControlId) =
    state.value.layout
        ?.statusCards
        ?.find { it.mainControl == control }
        ?.key
