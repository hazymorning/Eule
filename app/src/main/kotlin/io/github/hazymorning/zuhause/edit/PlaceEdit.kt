package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.sheet.EditPlace

/**
 * The last button of an edit sheet: it hides its subject where it was tapped ([place]), or, while it [isShown] not,
 * shows it there again, in words that say where: out of the favourites, in the room, or in Lights, Music or the remote
 * alone. A tap ends with [onDone], so that the sheet leaves and what changed shows.
 */
@Composable
internal fun ShownButton(place: EditPlace, isShown: Boolean, onChange: (isShown: Boolean) -> Unit, onDone: () -> Unit) {
    val tab = place.tab
    val text =
        when {
            place == EditPlace.Favourites -> {
                stringResource(if (isShown) R.string.edit_favourite_remove else R.string.edit_favourite_add)
            }

            tab != null -> {
                stringResource(if (isShown) R.string.edit_hide_in else R.string.edit_show_in, tabName(tab))
            }

            else -> {
                stringResource(if (isShown) R.string.edit_hide else R.string.edit_show)
            }
        }
    WideButton(
        text = text,
        onTap = {
            onChange(!isShown)
            onDone()
        },
        isQuiet = true,
    )
}

/** Shows or hides [subject] at [place]: a card among the favourites or in its room, anything in a tab's own list. */
internal fun App.setShownAt(place: EditPlace, subject: LayoutKey, isShown: Boolean) {
    when (place) {
        EditPlace.Favourites -> (subject as? LayoutKey.Card)?.let { setFavourite(it.card, isShown) }
        EditPlace.Room -> setShown(subject, isShown)
        EditPlace.Lights -> setShownIn(Container.Lights, subject, isShown)
        EditPlace.Music -> setShownIn(Container.Music, subject, isShown)
        EditPlace.Remote -> setShownIn(Container.Remote, subject, isShown)
    }
}

// The tab whose own list [this] is, if it is one.
private val EditPlace.tab: Tab?
    get() =
        when (this) {
            EditPlace.Lights -> Tab.Lights
            EditPlace.Music -> Tab.Music
            EditPlace.Remote -> Tab.Remote
            EditPlace.Favourites, EditPlace.Room -> null
        }
