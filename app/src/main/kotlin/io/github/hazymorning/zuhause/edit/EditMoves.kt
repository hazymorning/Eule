package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.GeneratedLayout
import io.github.hazymorning.zuhause.layout.GroupId
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.addCard
import io.github.hazymorning.zuhause.layout.move
import io.github.hazymorning.zuhause.layout.topic
import io.github.hazymorning.zuhause.layout.with
import java.util.UUID

/** Drops [subject] into [into] before [before], or at its end: a favourite among the favourites, a room among rooms. */
fun App.move(subject: LayoutKey, into: Container, before: LayoutKey?) {
    edit { generated, state ->
        generated.move(changes = state.changes.changes, subject = subject, into = into, before = before)
    }
}

/**
 * Moves [card] within its section of [room], before [before] or, at the section's end, after [after]. It joins the
 * group of the card it lands beside.
 */
fun App.moveInRoom(room: RoomId, card: CardKey, before: CardKey?, after: CardKey?) {
    edit { generated, state ->
        val group = (before ?: after)?.let { state.groupOf(room, it) }
        if (group == null) {
            emptyList()
        } else {
            generated.move(
                changes = state.changes.changes,
                subject = LayoutKey.Card(card),
                into = Container.InGroup(group),
                before = before?.let(LayoutKey::Card),
            )
        }
    }
}

/** Moves [card] to the end of [room], into the group there that takes its type. */
fun App.moveToRoom(card: CardKey, room: RoomId) {
    edit { generated, state ->
        val type = state.layout?.run { statusCards.find { it.key == card }?.cardType }
        val place = type?.let { state.placeFor(room, it) }
        if (place == null) {
            emptyList()
        } else {
            place.made +
                generated.move(
                    changes = state.changes.changes + place.made,
                    subject = LayoutKey.Card(card),
                    into = Container.InGroup(place.group),
                    before = null,
                )
        }
    }
}

/**
 * Adds [control] as a card at the end of [room], in its section [group] or else the one its kind belongs in, on whose
 * page it then shows, also where its card or that section was taken off the page before; or among the favourites when
 * [room] is null.
 */
fun App.addCard(control: ControlId, room: RoomId?, group: GroupId? = null) {
    edit { generated, state ->
        val changes = state.changes.changes
        val type = state.home?.run { controls[control]?.cardType }
        val removed = state.layout?.rooms?.find { it.id == room }?.removedGroups.orEmpty()
        val place =
            when {
                room == null -> null
                group != null -> {
                    Place(
                        group = group,
                        made =
                        listOfNotNull(
                            LayoutChange.ShowIn(LayoutKey.Group(group), Container.InRoom(room)).takeIf {
                                group in removed
                            },
                        ),
                    )
                }

                type == null -> null
                else -> state.placeFor(room, type)
            }
        val existing = state.layout?.run { statusCards.find { it.mainControl == control }?.key }
        val card = existing ?: CardKey.OfControl(control)
        when {
            room == null -> generated.addCard(changes, control, Container.Favourites)
            place == null -> emptyList()
            else -> {
                place.made +
                    generated.addCard(changes + place.made, control, Container.InGroup(place.group)) +
                    LayoutChange.ShowIn(LayoutKey.Card(card), Container.InRoom(room))
            }
        }
    }
}

/** One edit step from the generated layout and the state, recorded at once, so that Undo takes it back as one. */
internal fun App.edit(step: (GeneratedLayout, AppState) -> List<LayoutChange>) {
    reduce { state ->
        val generated = state.generated
        val changes = generated?.let { step(it, state) }.orEmpty()
        if (generated == null || changes.isEmpty()) {
            state
        } else {
            state.copy(changes = state.changes.with(changes, generated))
        }
    }
}

// Where a card goes in a room: the group [group], which the changes [made] make first for a room without one yet.
private data class Place(val group: GroupId, val made: List<LayoutChange>)

// The group of [room] that takes a card of [type]: the one of its topic, else the unnamed one, else the first.
private fun AppState.placeFor(room: RoomId, type: CardType): Place? {
    val groups = layout?.rooms?.find { it.id == room }?.groups
    val group = groups?.run { find { it.topic == type.topic } ?: find { it.topic == null } ?: firstOrNull() }
    val made = GroupId(UUID.randomUUID().toString())
    return when {
        groups == null -> null
        group != null -> Place(group = group.id, made = emptyList())
        else -> Place(group = made, made = listOf(LayoutChange.CreateGroup(made, room, name = "")))
    }
}

private fun AppState.groupOf(room: RoomId, card: CardKey): GroupId? =
    layout
        ?.rooms
        ?.find { it.id == room }
        ?.groups
        ?.find { group -> group.cards.any { it.key == card } }
        ?.id
