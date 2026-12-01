package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.RoomId

/** What one reset drops. */
public sealed interface ResetScope {
    public data class Card(public val card: CardKey) : ResetScope

    public data class Room(public val room: RoomId) : ResetScope

    public data object Home : ResetScope

    public data object Everything : ResetScope
}

/** The changes left after a reset of [scope], compacted. The proposal answer and use are never part of it. */
public fun List<LayoutChange>.reset(scope: ResetScope, generated: GeneratedLayout): List<LayoutChange> {
    val changes = compact(generated)
    val kept =
        when (scope) {
            ResetScope.Everything -> emptyList()
            ResetScope.Home -> changes.filterNot { it.isHomeWide }
            is ResetScope.Card -> changes.withoutCard(scope.card)
            is ResetScope.Room -> changes.withoutRoom(scope.room, Arrangement(generated, changes))
        }
    return kept.compact(generated)
}

/** How many changes a reset of [scope] drops or alters. */
public fun List<LayoutChange>.count(scope: ResetScope, generated: GeneratedLayout): Int {
    val kept = reset(scope, generated).toSet()
    return compact(generated).count { it !in kept }
}

private val LayoutChange.isHomeWide: Boolean
    get() =
        when (this) {
            is LayoutChange.Move -> into == Container.Home || into == Container.Favourites
            is LayoutChange.Hide -> fromFavouritesOnly || subject is LayoutKey.Room
            is LayoutChange.Show -> subject is LayoutKey.Room
            is LayoutChange.AddCard -> into == Container.Favourites
            is LayoutChange.SetBackdrop -> room == null
            is LayoutChange.Pin, is LayoutChange.Unpin, is LayoutChange.SetAccent -> true
            is LayoutChange.Resize, is LayoutChange.Rename, is LayoutChange.SetIcon, is LayoutChange.SetImage -> false
            is LayoutChange.CreateRoom, is LayoutChange.CreateGroup -> false
        }

// A card reset drops the card's own changes and takes it out of every user order, so the others keep theirs.
private fun List<LayoutChange>.withoutCard(card: CardKey): List<LayoutChange> {
    val key = LayoutKey.Card(card)
    return filterNot { key in it.subjects }.map { it.without(setOf(key)) }
}

// A room reset drops the moves into the room and its groups, the changes of the cards and groups in it and of the room
// itself, but not its hide or show, which belong to Home. Cards placed elsewhere from it come home.
private fun List<LayoutChange>.withoutRoom(room: RoomId, arrangement: Arrangement): List<LayoutChange> {
    val groups = arrangement.groupsIn(room).map { LayoutKey.Group(it) }
    val cards =
        arrangement.cardLayouts.values
            .filter { it.room == room }
            .map { LayoutKey.Card(it.key) }
    val inRoom = (groups + cards + LayoutKey.Room(room)).toSet()
    val dropped = filter { it.isIn(inRoom) }.toSet()
    return filterNot { it in dropped }.map { change ->
        val placed = (change as? LayoutChange.Move)?.placed.orEmpty()
        change.without(placed.filterValues { it == room }.keys)
    }
}

// Whether a room reset drops this change, [inRoom] being the room, its groups and its cards.
private fun LayoutChange.isIn(inRoom: Set<LayoutKey>): Boolean {
    val isAbout = subjects.any { it in inRoom }
    return when (this) {
        is LayoutChange.Move -> into.owner in inRoom
        is LayoutChange.Hide, is LayoutChange.Show -> isAbout && subjects.none { it is LayoutKey.Room }
        is LayoutChange.Pin, is LayoutChange.Unpin -> false
        is LayoutChange.Resize, is LayoutChange.Rename, is LayoutChange.SetIcon, is LayoutChange.SetImage -> isAbout
        is LayoutChange.AddCard, is LayoutChange.CreateRoom, is LayoutChange.CreateGroup -> isAbout
        is LayoutChange.SetBackdrop, is LayoutChange.SetAccent -> isAbout
    }
}

// The room a container's groups belong to, or the group its cards belong to.
private val Container.owner: LayoutKey?
    get() =
        when (this) {
            is Container.InRoom -> LayoutKey.Room(room)
            is Container.InGroup -> LayoutKey.Group(group)
            Container.Home, Container.Favourites -> null
        }

private fun LayoutChange.without(keys: Set<LayoutKey>): LayoutChange =
    if (this is LayoutChange.Move) copy(order = order - keys, moved = moved - keys, placed = placed - keys) else this
