package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.change
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.canUndo
import io.github.hazymorning.zuhause.layout.setFavourite
import io.github.hazymorning.zuhause.layout.undone
import java.util.UUID

/**
 * Undoes the latest edit step: the changes as they were before it. There is no redo. What the step had done, for the
 * note that says so; null where there was none to undo.
 */
fun App.undo(): EditStep? {
    val undone = state.value.changes
    if (!undone.canUndo) return null
    reduce { it.copy(changes = it.changes.undone()) }
    return editStep(before = state.value.changes, after = undone)
}

/** A name of the user's own for a card or a room; an empty one, or the automatic one, brings the automatic one back. */
fun App.rename(subject: LayoutKey, name: String) {
    change(LayoutChange.Rename(subject, name.trim()))
}

/** [card] in [size] on one page: its room's where [view] is null, or Home ([Container.HomeSections]). */
fun App.resize(card: CardKey, size: CardSize, view: Container? = null) {
    change(LayoutChange.Resize(card, size, view))
}

/** The glyph [card] wears in place of its own; null brings its own back. */
fun App.setGlyph(card: CardKey, glyph: Glyph?) {
    change(LayoutChange.SetIcon(card, glyph?.name.orEmpty()))
}

/** Shows or hides a card or a room. */
fun App.setShown(subject: LayoutKey, isShown: Boolean) {
    change(if (isShown) LayoutChange.Show(subject) else LayoutChange.Hide(subject))
}

/** Brings [subject] back into [view], a tab's own list, or takes it out of there alone. */
fun App.setShownIn(view: Container, subject: LayoutKey, isShown: Boolean) {
    change(if (isShown) LayoutChange.ShowIn(subject, view) else LayoutChange.HideIn(subject, view))
}

/**
 * Takes [card] off the page of its room alone, where it stays the room's, or brings it back there, also where it was
 * hidden everywhere, with its section where that was taken off the page.
 */
fun App.setOnRoomPage(card: CardKey, isShown: Boolean) {
    edit { _, state ->
        val shown = state.layout?.run { statusCards.find { it.key == card } }
        val room = state.layout?.rooms?.find { it.id == shown?.room }
        val view = room?.id?.let(Container::InRoom)
        val subject = LayoutKey.Card(card)
        val group = room?.groups?.find { group -> group.cards.any { it.key == card } }?.id
        when {
            view == null -> emptyList()
            !isShown -> listOf(LayoutChange.HideIn(subject, view))
            else -> {
                listOfNotNull(
                    LayoutChange.Show(subject).takeIf { shown?.isHidden == true },
                    LayoutChange.ShowIn(subject, view),
                    group?.takeIf { it in room.removedGroups }?.let { LayoutChange.ShowIn(LayoutKey.Group(it), view) },
                )
            }
        }
    }
}

/** Takes [room] off Home alone, or brings it back there, also where it was hidden everywhere. */
fun App.setOnHome(room: RoomId, isShown: Boolean) {
    edit { _, state ->
        val subject = LayoutKey.Room(room)
        val isHidden = state.layout?.run { rooms.find { it.id == room }?.isHidden } == true
        if (isShown) {
            listOfNotNull(LayoutChange.Show(subject).takeIf { isHidden }, LayoutChange.ShowIn(subject, Container.Home))
        } else {
            listOf(LayoutChange.HideIn(subject, Container.Home))
        }
    }
}

/** Takes every light of [room] out of Lights alone, as one edit step. */
fun App.removeFromLights(room: RoomId) {
    edit { _, state ->
        val lights = state.layout?.run { rooms.find { it.id == room }?.shownCards() }.orEmpty()
        lights
            .filter { it.cardType == CardType.Light }
            .map { LayoutChange.HideIn(LayoutKey.Card(it.key), Container.Lights) }
    }
}

/**
 * Makes [card] a favourite, after the others, or takes it out of the favourites, as one edit step. From the first such
 * step the favourites are the user's own, so taking one out brings no other in.
 */
fun App.setFavourite(card: CardKey, isFavourite: Boolean) {
    edit { generated, state -> generated.setFavourite(state.changes.changes, card, isFavourite) }
}

/** A room's own picture, a file of the own pictures; null brings Home Assistant's picture back. */
fun App.setRoomPicture(room: RoomId, picture: String?) {
    change(LayoutChange.SetBackdrop(room, picture.orEmpty()))
}

/** A room of the app's own named [name], placed after the rooms of the floors; the cards named after it move in. */
fun App.createRoom(name: String): RoomId {
    val room = RoomId(CREATED_ROOM + UUID.randomUUID())
    change(LayoutChange.CreateRoom(room, name, words = listOf(name)))
    return room
}

private const val CREATED_ROOM = "created/"
