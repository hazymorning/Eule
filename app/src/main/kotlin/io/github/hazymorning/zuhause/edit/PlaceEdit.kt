package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.control.ActionKey
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.home.pageCards
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.media.musicUiState
import io.github.hazymorning.zuhause.media.players
import io.github.hazymorning.zuhause.sheet.EditPlace

/**
 * The first part of an edit sheet: what holds on the page the sheet was opened from alone, under words that say so,
 * such as a card's size there, its place and taking it off. What holds everywhere stands apart under it.
 */
@Composable
internal fun OnThisPage(content: @Composable ColumnScope.() -> Unit) {
    Field(stringResource(R.string.edit_on_this_page)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.grid), content = content)
    }
}

/**
 * The two keys that move a sheet's subject one place among its neighbours, as a drag would: earlier and later
 * ([towards], the way the neighbours run on the page), each resting where there is no further place ([place], its
 * place among how many).
 */
@Composable
internal fun PlaceKeys(place: PagePlace, towards: Towards, onMove: (by: Int) -> Unit) {
    val (earlier, later) =
        when (towards) {
            Towards.Sides -> R.string.edit_move_earlier to R.string.edit_move_later
            Towards.Ends -> R.string.edit_move_up to R.string.edit_move_down
        }
    val isDown = towards == Towards.Ends
    Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.grid)) {
        ActionKey(
            glyph = if (isDown) Glyph.ArrowUp else Glyph.ChevronLeft,
            label = stringResource(earlier),
            onTap = { onMove(-1) },
            modifier = Modifier.weight(1f).fillMaxHeight(),
            isEnabled = place.at > 0,
        )
        ActionKey(
            glyph = if (isDown) Glyph.ArrowDown else Glyph.ChevronRight,
            label = stringResource(later),
            onTap = { onMove(1) },
            modifier = Modifier.weight(1f).fillMaxHeight(),
            isEnabled = place.at < place.of - 1,
        )
    }
}

/** Where something stands among its neighbours on a page: the [at]th of [of], counted from 0. */
internal data class PagePlace(val at: Int, val of: Int)

/** The way neighbours run on a page: side by side, as tiles in their rows, or one under the other, as sections. */
internal enum class Towards { Sides, Ends }

/**
 * The key that takes a sheet's subject off the page the sheet was opened from, and only off that page; the sheet then
 * leaves ([onDone]), so that what changed shows. The list behind Add brings the subject back.
 */
@Composable
internal fun RemoveKey(onRemove: () -> Unit, onDone: () -> Unit) {
    WideButton(
        text = stringResource(R.string.edit_remove_from_page),
        onTap = {
            onRemove()
            onDone()
        },
        isQuiet = true,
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

/**
 * What [subject] is ordered among on the page [place], in the order shown there: the favourites, the cards of a section
 * of the user's own on Home, the cards of its section of its room, the lights of its room on Lights, or Music's
 * speakers. Empty where the page orders nothing, as the remote, or does not show the subject.
 */
internal fun AppState.orderAt(place: EditPlace, subject: LayoutKey): List<LayoutKey> {
    val layout = layout ?: return emptyList()
    val card = (subject as? LayoutKey.Card)?.let { key -> layout.statusCards.find { it.key == key.card } }
    val room = layout.rooms.find { it.id == card?.room }
    val order =
        when (place) {
            EditPlace.Favourites -> layout.favourites.map(::keyOf)
            is EditPlace.Own -> {
                layout.sections.find { it.section == Section.Own(place.section) }?.cards.orEmpty().map(::keyOf)
            }

            EditPlace.Room -> {
                val onPage = room?.pageCards().orEmpty().map { it.key }.toSet()
                val group = room?.groups?.find { group -> group.cards.any { it.key == card?.key } }
                group?.cards.orEmpty().filter { it.key in onPage }.map(::keyOf)
            }

            EditPlace.Lights -> {
                val lights = room?.shownCards().orEmpty().filter { it.cardType == CardType.Light }
                lights.map(::keyOf).filter { it !in layout.lights.hidden }
            }

            EditPlace.Music -> musicUiState(players(this), layout.music).speakers.map { LayoutKey.Player(it.id) }
            EditPlace.Remote -> emptyList()
        }
    return order.takeIf { subject in it }.orEmpty()
}

/** Moves [subject] one place [by] among its neighbours on the page [place], as a drop there would. */
internal fun App.moveAt(place: EditPlace, subject: LayoutKey, by: Int) {
    val order = state.value.orderAt(place, subject)
    val to = order.indexOf(subject) + by
    if (subject !in order || to !in order.indices) return
    val moved = (order - subject).toMutableList().apply { add(to, subject) }
    val before = moved.getOrNull(to + 1)
    val after = moved.getOrNull(to - 1)
    when (place) {
        EditPlace.Favourites -> move(subject, Container.Favourites, before)
        is EditPlace.Own -> move(subject, Container.OwnSection(place.section), before)
        EditPlace.Music -> move(subject, Container.Music, before)
        EditPlace.Room, EditPlace.Lights -> {
            val card = (subject as? LayoutKey.Card)?.card
            val room = state.value.layout?.run { statusCards.find { it.key == card }?.room }
            if (card != null && room != null) {
                moveInRoom(
                    room = room,
                    card = card,
                    before = (before as? LayoutKey.Card)?.card,
                    after = (after as? LayoutKey.Card)?.card,
                )
            }
        }

        EditPlace.Remote -> Unit
    }
}

private fun keyOf(card: CardLayout): LayoutKey = LayoutKey.Card(card.key)
