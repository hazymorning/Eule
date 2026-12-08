package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.control.Labelled
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.sheet.EditPlace

/**
 * The first part of an edit sheet: what holds on the page the sheet was opened from alone, under words that say so,
 * such as a card's size there and taking it off. What holds everywhere stands apart under it.
 */
@Composable
internal fun OnThisPage(content: @Composable ColumnScope.() -> Unit) {
    Labelled(stringResource(R.string.edit_on_this_page)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.item), content = content)
    }
}

/**
 * The row that takes a sheet's subject off the page the sheet was opened from, and only off that page, a row as every
 * action of an edit sheet is; the sheet then leaves ([onDone]), so that what changed shows. The list behind Add brings
 * the subject back.
 */
@Composable
internal fun RemoveRow(onRemove: () -> Unit, onDone: () -> Unit) {
    SettingsGroup(
        rows =
        listOf {
            ListRow(
                title = stringResource(R.string.edit_remove_from_page),
                isPlain = true,
                onTap = {
                    onRemove()
                    onDone()
                },
            )
        },
    )
}

/**
 * Takes [subject] off the page it was tapped on ([place]) alone: a card out of the favourites, out of a section of the
 * user's own on Home or off the page of its room, anything out of a tab's own list.
 */
internal fun App.takeOff(place: EditPlace, subject: LayoutKey) {
    when (place) {
        EditPlace.Favourites -> (subject as? LayoutKey.Card)?.let { setFavourite(it.card, isFavourite = false) }
        is EditPlace.Own -> setShownIn(Container.OwnSection(place.section), subject, isShown = false)
        EditPlace.Room -> (subject as? LayoutKey.Card)?.let { setOnRoomPage(it.card, isShown = false) }
        EditPlace.Lights -> setShownIn(Container.Lights, subject, isShown = false)
        EditPlace.Music -> setShownIn(Container.Music, subject, isShown = false)
        EditPlace.Remote -> setShownIn(Container.Remote, subject, isShown = false)
    }
}
