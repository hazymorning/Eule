package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.pageCards
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.GroupId
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.RoomLayout
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.move
import io.github.hazymorning.zuhause.layout.setFavourite
import java.util.UUID

/** Moves the section [group] of [room]'s page before the section [before], or to the page's end. */
fun App.moveSection(room: RoomId, group: GroupId, before: GroupId?) {
    edit { generated, state ->
        generated.move(
            changes = state.changes.changes,
            subject = LayoutKey.Group(group),
            into = Container.InRoom(room),
            before = before?.let(LayoutKey::Group),
        )
    }
}

/** Moves Home's [section] before the section [before], or to Home's end. */
fun App.moveHomeSection(section: Section, before: Section?) {
    edit { generated, state ->
        generated.move(
            changes = state.changes.changes,
            subject = LayoutKey.Block(section),
            into = Container.HomeSections,
            before = before?.let(LayoutKey::Block),
        )
    }
}

/** A section of the user's own at the end of [room]'s page, named [name]; its group. */
fun App.createSection(room: RoomId, name: String): GroupId {
    val group = GroupId(UUID.randomUUID().toString())
    edit { _, _ -> listOf(LayoutChange.CreateGroup(group = group, room = room, name = name.trim())) }
    return group
}

/** A section of the user's own on Home, named [name]: before the weather where that ends Home, else at its end. */
fun App.createHomeSection(name: String): GroupId {
    val id = GroupId(UUID.randomUUID().toString())
    edit { generated, state ->
        val made = LayoutChange.CreateSection(section = id, name = name.trim())
        val last = state.layout?.sections?.lastOrNull { it.isShown }?.section
        val placed =
            if (last == Section.Weather) {
                generated.move(
                    changes = state.changes.changes + made,
                    subject = LayoutKey.Block(Section.Own(id)),
                    into = Container.HomeSections,
                    before = LayoutKey.Block(Section.Weather),
                )
            } else {
                emptyList()
            }
        listOf(made) + placed
    }
    return id
}

/**
 * Takes the section [group] off [room]'s page alone, with every card it shows there, as one edit step: the cards stay
 * the room's and show everywhere else, and the list behind Add brings the section back with them.
 */
fun App.removeSection(room: RoomId, group: GroupId) {
    edit { _, state ->
        val layout = state.roomLayout(room)
        val view = Container.InRoom(room)
        val onPage = layout?.pageCards().orEmpty().map { it.key }.toSet()
        val cards = layout?.groups?.find { it.id == group }?.cards.orEmpty().filter { it.key in onPage }
        listOfNotNull(LayoutChange.HideIn(LayoutKey.Group(group), view).takeIf { layout != null }) +
            cards.map { LayoutChange.HideIn(LayoutKey.Card(it.key), view) }
    }
}

/** Brings the section [group] back to [room]'s page with every card of it taken off the page, as one edit step. */
fun App.restoreSection(room: RoomId, group: GroupId) {
    edit { _, state ->
        val layout = state.roomLayout(room)
        val view = Container.InRoom(room)
        val removed = layout?.removed.orEmpty()
        val cards = layout?.groups?.find { it.id == group }?.cards.orEmpty().filter { it.key in removed }
        listOfNotNull(LayoutChange.ShowIn(LayoutKey.Group(group), view).takeIf { layout != null }) +
            cards.map { LayoutChange.ShowIn(LayoutKey.Card(it.key), view) }
    }
}

/** Shows Home's [section], or takes it off Home alone, where the list behind Add brings it back. */
fun App.setOnHome(section: Section, isShown: Boolean) {
    setShownIn(Container.HomeSections, LayoutKey.Block(section), isShown)
}

/**
 * Moves [card] into the section [group] of a room's page before [before], or at its end, as one edit step: the card
 * shows on that page, and so does the section, also where either was taken off it. A card of another room moves into
 * that room.
 */
fun App.moveCard(card: CardKey, group: GroupId, before: CardKey?) {
    edit { generated, state ->
        val room = state.layout?.rooms?.find { room -> room.groups.any { it.id == group } }
        val view = room?.id?.let(Container::InRoom)
        val moved =
            generated.move(
                changes = state.changes.changes,
                subject = LayoutKey.Card(card),
                into = Container.InGroup(group),
                before = before?.let(LayoutKey::Card),
            )
        val shown =
            if (room == null || view == null) {
                emptyList()
            } else {
                listOfNotNull(
                    LayoutChange.ShowIn(LayoutKey.Card(card), view).takeIf { card in room.removed },
                    LayoutChange.ShowIn(LayoutKey.Group(group), view).takeIf { group in room.removedGroups },
                )
            }
        moved + shown
    }
}

/**
 * Moves [card] among Home's sections of cards, from [from] to [to], the favourites or a section of the user's own,
 * before [before] or at the end there, as one edit step.
 */
fun App.moveOnHome(card: CardKey, from: Section, to: Section, before: CardKey?) {
    edit { generated, state ->
        val changes = state.changes.changes
        val key = LayoutKey.Card(card)
        val next = before?.let(LayoutKey::Card)
        val out =
            when {
                from == to -> emptyList()
                from == Section.Favourites -> generated.setFavourite(changes, card, isFavourite = false)
                from is Section.Own -> listOf(LayoutChange.HideIn(key, Container.OwnSection(from.id)))
                else -> emptyList()
            }
        val into =
            when (to) {
                Section.Favourites -> {
                    val pinned = if (from == to) emptyList() else generated.setFavourite(changes + out, card, true)
                    pinned + generated.move(changes + out + pinned, key, Container.Favourites, next)
                }

                is Section.Own -> {
                    val section = Container.OwnSection(to.id)
                    val put = if (from == to) emptyList() else listOf(LayoutChange.ShowIn(key, section))
                    put + generated.move(changes + out + put, key, section, next)
                }

                else -> {
                    emptyList()
                }
            }
        out + into
    }
}

/** Puts [card] in the section of the user's own [section] on Home, at its end, or takes it out of there. */
fun App.setInSection(section: GroupId, card: CardKey, isIn: Boolean) {
    setShownIn(Container.OwnSection(section), LayoutKey.Card(card), isIn)
}

private fun AppState.roomLayout(room: RoomId): RoomLayout? = layout?.rooms?.find { it.id == room }
