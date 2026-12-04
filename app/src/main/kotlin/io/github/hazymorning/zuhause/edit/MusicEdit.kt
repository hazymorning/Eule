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
 * Music in edit mode: its speakers move, a tap opens a speaker's sheet, a hidden one's too, and Bundle opens the
 * bundles page.
 */
data class MusicEdit(
    val bar: EditBar = EditBar(),
    val speakers: GridActions<ControlId> = GridActions(),
    val onBundles: () -> Unit = {},
)

/**
 * Music's edit mode on the app: the speakers take an order of Music's own; a tap opens the sheet of a speaker's card,
 * or, for a speaker without one, the speaker's, each able to hide it in Music alone.
 */
@Composable
fun rememberMusicEdit(app: App, sheets: Sheets, onBundles: () -> Unit): MusicEdit {
    val bar = rememberEditBar(app)
    return remember(app, sheets, bar, onBundles) {
        MusicEdit(
            bar = bar,
            onBundles = onBundles,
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
