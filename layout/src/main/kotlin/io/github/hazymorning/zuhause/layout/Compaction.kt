package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.RoomId

/**
 * These changes with only the latest of each slot, without those that set what generation yields anyway, without
 * placements that lapsed, and with the oldest dormant ones dropped beyond [DORMANT_CAP].
 */
public fun List<LayoutChange>.compact(generated: GeneratedLayout): List<LayoutChange> {
    val base = ChangedLayout(generated, emptyList())
    val current = ChangedLayout(generated, this)
    val kept =
        current.index.latest
            .filterNot { base.isGenerated(it, current) }
            .filterNot { it is LayoutChange.Move && current.isGeneratedOrder(it, base) }
    val excess = (kept.size - DORMANT_CAP).coerceAtLeast(0)
    val dropped = kept.filter(current::isDormant).take(excess).toSet()
    // Each change is judged keyed by the merged card and kept with the keys it was written with.
    return kept.filterNot { it in dropped }.map { change ->
        val stored = current.index.stored(change)
        if (change is LayoutChange.Move) current.index.without(stored, current.lapsedIn(change)) else stored
    }
}

// Whether [change] sets what generation yields anyway; this changed holds no changes. A card's generated name
// depends on the room it ends up in, so a rename is judged in [current].
// What is put in a section of the user's own is the user's, and leaving something out of one is how it is anyway.
private fun ChangedLayout.isGenerated(change: LayoutChange, current: ChangedLayout): Boolean =
    when (change) {
        is LayoutChange.Resize -> {
            change.size == if (change.view == null) cardLayouts[change.card]?.generatedSize else HOME_SIZE
        }

        is LayoutChange.Rename -> change.name.isBlank() || change.name == current.generatedName(change.subject)
        is LayoutChange.Show -> isGeneratedShown(change.subject)
        is LayoutChange.Unpin -> true
        is LayoutChange.ShowIn -> change.view !is Container.OwnSection
        is LayoutChange.HideIn -> change.view is Container.OwnSection
        is LayoutChange.SetIcon -> change.icon.isBlank()
        is LayoutChange.Move, is LayoutChange.Hide, is LayoutChange.SetImage -> false
        is LayoutChange.AddCard, is LayoutChange.CreateRoom, is LayoutChange.CreateGroup, is LayoutChange.Pin -> false
        is LayoutChange.CreateSection -> false
        is LayoutChange.SetBackdrop, is LayoutChange.SetAccent, LayoutChange.KeepFavourites -> false
        is LayoutChange.SetCorners -> false
        is LayoutChange.SetForm -> change.form == change.section.generatedForm
        is LayoutChange.Bundle -> false
        is LayoutChange.Unbundle -> true
    }

private fun ChangedLayout.generatedName(subject: LayoutKey): String? =
    when (subject) {
        is LayoutKey.Card -> cardLayouts[subject.card]?.generatedName
        is LayoutKey.Group -> groups[subject.group]?.run { first.name }
        is LayoutKey.Room -> rooms[subject.room]?.name
        is LayoutKey.Block -> (subject.section as? Section.Own)?.let { ownSections[it.id] }
        is LayoutKey.Player, is LayoutKey.Source -> null
    }

private fun ChangedLayout.isGeneratedShown(subject: LayoutKey): Boolean =
    when (subject) {
        is LayoutKey.Card -> cards[subject.card]?.isVisible == true
        is LayoutKey.Group -> subject.group in groups
        is LayoutKey.Room -> roomLayouts.any { it.id == subject.room && it.leftOut == null }
        is LayoutKey.Player, is LayoutKey.Source, is LayoutKey.Block -> true
    }

// Whether [move], without its lapsed placements, leaves its container as generated.
private fun ChangedLayout.isGeneratedOrder(move: LayoutChange.Move, base: ChangedLayout): Boolean {
    val lapsed = lapsedIn(move)
    return move.placed.keys.all { it in lapsed } && move.order - lapsed == base.order(move.into)
}

// A placement lapses when the server moved the item's device to another room since the drop.
private fun ChangedLayout.lapsedIn(move: LayoutChange.Move): Set<LayoutKey> =
    move.placed.filter { (item, room) -> generatedRoomOf(item).let { it != null && it != room } }.keys

private fun ChangedLayout.generatedRoomOf(item: LayoutKey): RoomId? = generatedContainer(item)?.let(::roomOf)

// A change is dormant while its subject or its container is not in the generated layout.
private fun ChangedLayout.isDormant(change: LayoutChange): Boolean {
    val isMissing = change.subjects.any { subject -> !exists(subject) }
    return when (change) {
        is LayoutChange.Move -> !exists(change.into)
        is LayoutChange.Resize -> isMissing || change.size !in cardLayouts.getValue(change.card).allowedSizes
        is LayoutChange.Hide, is LayoutChange.Show, is LayoutChange.Rename, is LayoutChange.SetIcon -> isMissing
        is LayoutChange.HideIn -> isMissing || !exists(change.view)
        is LayoutChange.ShowIn -> isMissing || !exists(change.view)
        is LayoutChange.SetImage, is LayoutChange.AddCard, is LayoutChange.CreateRoom -> isMissing
        is LayoutChange.CreateGroup, is LayoutChange.Pin, is LayoutChange.Unpin -> isMissing
        is LayoutChange.CreateSection -> false
        is LayoutChange.SetBackdrop, is LayoutChange.SetAccent, is LayoutChange.SetForm -> isMissing
        is LayoutChange.SetCorners -> isMissing
        is LayoutChange.Bundle, is LayoutChange.Unbundle -> isMissing
        LayoutChange.KeepFavourites -> false
    }
}

private fun ChangedLayout.exists(subject: LayoutKey): Boolean =
    when (subject) {
        is LayoutKey.Card -> isPresent(subject.card)
        is LayoutKey.Group -> subject.group in groups
        is LayoutKey.Room -> subject.room in rooms
        is LayoutKey.Player -> subject.control in generated.home.controls
        is LayoutKey.Source -> subject.player in generated.home.controls
        is LayoutKey.Block -> (subject.section as? Section.Own)?.let { it.id in ownSections } ?: true
    }

private fun ChangedLayout.exists(container: Container): Boolean =
    when (container) {
        Container.Home, Container.Favourites, Container.Lights, Container.Music, Container.Remote -> true
        Container.HomeSections -> true
        is Container.InRoom -> container.room in rooms
        is Container.InGroup -> container.group in groups
        is Container.OwnSection -> container.id in ownSections
    }

private const val DORMANT_CAP = 1000
