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
    val changed = ChangedLayout(generated, changes)
    val kept =
        when (scope) {
            ResetScope.Everything -> emptyList()
            ResetScope.Home -> changes.filterNot { it.isHomeWide }
            is ResetScope.Card -> changed.index.withoutCard(scope.card)
            is ResetScope.Room -> changed.withoutRoom(scope.room)
        }
    return kept.compact(generated)
}

/** How many changes a reset of [scope] drops or alters, of those the user made ([counted]). */
public fun List<LayoutChange>.count(scope: ResetScope, generated: GeneratedLayout): Int {
    val kept = reset(scope, generated).toSet()
    return compact(generated).counted(generated).count { it !in kept }
}

/**
 * These changes without those that only restate what the app shows anyway, so a count of them is a count of what the
 * user changed: the mark that keeps the favourites as the user's own, and the pins of the app's own favourites written
 * with it.
 */
public fun List<LayoutChange>.counted(generated: GeneratedLayout): List<LayoutChange> {
    val own = ChangedLayout(generated, emptyList()).order(Container.Favourites).toSet()
    return filterNot { change ->
        change == LayoutChange.KeepFavourites || (change is LayoutChange.Pin && LayoutKey.Card(change.card) in own)
    }
}

private val LayoutChange.isHomeWide: Boolean
    get() =
        when (this) {
            is LayoutChange.Move -> into.isOnHome
            is LayoutChange.Hide -> fromFavouritesOnly || subject is LayoutKey.Room
            is LayoutChange.Show -> subject is LayoutKey.Room
            is LayoutChange.HideIn -> view.isOnHome
            is LayoutChange.ShowIn -> view.isOnHome
            is LayoutChange.AddCard -> into == Container.Favourites
            is LayoutChange.SetBackdrop -> room == null
            is LayoutChange.SetForm -> section.current !is Section.Group
            is LayoutChange.Resize -> view == Container.HomeSections
            is LayoutChange.Rename -> subject is LayoutKey.Block
            is LayoutChange.Pin, is LayoutChange.Unpin, is LayoutChange.SetAccent, LayoutChange.KeepFavourites -> true
            is LayoutChange.SetCorners -> true
            is LayoutChange.CreateSection -> true
            is LayoutChange.SetIcon, is LayoutChange.SetImage -> false
            is LayoutChange.CreateRoom, is LayoutChange.CreateGroup -> false
            is LayoutChange.Bundle, is LayoutChange.Unbundle -> false
        }

// Whether the container is Home's or a part of it: its rooms, its favourites, its sections and those of the user's own.
private val Container.isOnHome: Boolean
    get() =
        when (this) {
            Container.Home, Container.Favourites, Container.HomeSections, is Container.OwnSection -> true
            is Container.InRoom, is Container.InGroup, Container.Lights, Container.Music, Container.Remote -> false
        }

// A card reset drops the card's own changes and takes it out of every user order, so the others keep theirs.
private fun ChangeIndex.withoutCard(card: CardKey): List<LayoutChange> {
    val key = LayoutKey.Card(card)
    return latest.filterNot { key in it.subjects }.map { without(stored(it), setOf(key)) }
}

// A room reset drops the moves into the room and its groups, the changes of the cards and groups in it and of the room
// itself, but not its hide or show, which belong to Home. Cards placed elsewhere from it come home.
private fun ChangedLayout.withoutRoom(room: RoomId): List<LayoutChange> {
    val groups = groupsIn(room).map { LayoutKey.Group(it) }
    val cards =
        cardLayouts.values
            .filter { it.room == room }
            .map { LayoutKey.Card(it.key) }
    val inRoom = (groups + cards + LayoutKey.Room(room)).toSet()
    return index.latest.filterNot { it.isIn(inRoom) }.map { change ->
        val placed = (change as? LayoutChange.Move)?.placed.orEmpty()
        index.without(index.stored(change), placed.filterValues { it == room }.keys)
    }
}

// Whether a room reset drops this change, [inRoom] being the room, its groups and its cards. What a tab or Home
// leaves out belongs to them; what the room's own page leaves out, to the room.
private fun LayoutChange.isIn(inRoom: Set<LayoutKey>): Boolean {
    val isAbout = subjects.any { it in inRoom }
    return when (this) {
        is LayoutChange.Move -> into.owner in inRoom
        is LayoutChange.Hide, is LayoutChange.Show -> isAbout && subjects.none { it is LayoutKey.Room }
        is LayoutChange.Pin, is LayoutChange.Unpin -> false
        is LayoutChange.HideIn -> view.owner in inRoom
        is LayoutChange.ShowIn -> view.owner in inRoom
        is LayoutChange.Resize -> isAbout && view == null
        is LayoutChange.Rename, is LayoutChange.SetIcon, is LayoutChange.SetImage -> isAbout
        is LayoutChange.AddCard, is LayoutChange.CreateRoom, is LayoutChange.CreateGroup -> isAbout
        is LayoutChange.CreateSection -> false
        is LayoutChange.SetBackdrop, is LayoutChange.SetAccent, is LayoutChange.SetForm -> isAbout
        is LayoutChange.SetCorners -> isAbout
        is LayoutChange.Bundle, is LayoutChange.Unbundle -> false
        LayoutChange.KeepFavourites -> false
    }
}

// The room a container's groups belong to, or the group its cards belong to.
private val Container.owner: LayoutKey?
    get() =
        when (this) {
            is Container.InRoom -> LayoutKey.Room(room)
            is Container.InGroup -> LayoutKey.Group(group)
            Container.Home, Container.Favourites, Container.Lights, Container.Music, Container.Remote -> null
            Container.HomeSections, is Container.OwnSection -> null
        }
