package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * The layout shown: the generated layout plus the user's changes. [statusCards] holds every card, hidden or not;
 * [removedFavourites] the cards taken out of the favourites, in the order they were taken out. [lights], [music] and
 * [remote] are how those tabs arrange their own lists.
 */
public data class HomeLayout(
    public val rooms: List<RoomLayout>,
    public val favourites: List<CardLayout>,
    public val weather: ControlId?,
    public val statusCards: List<CardLayout>,
    public val removedFavourites: List<CardLayout> = emptyList(),
    public val lights: ViewLayout = ViewLayout(),
    public val music: ViewLayout = ViewLayout(),
    public val remote: ViewLayout = ViewLayout(),
)

/** The generated layout with [changes] applied: placements, visibility, order, names, then favourites. */
public fun GeneratedLayout.with(changes: List<LayoutChange>): HomeLayout = ChangedLayout(this, changes).layout()

/** The edit step that drops [subject] into [into] before [before], or at its end; empty when nothing moves. */
public fun GeneratedLayout.move(
    changes: List<LayoutChange>,
    subject: LayoutKey,
    into: Container,
    before: LayoutKey?,
): List<LayoutChange> {
    val changed = ChangedLayout(this, changes)
    val from = if (into.places) changed.containerOf(subject) else into
    val shown = changed.order(into)
    val rest = shown - subject
    val at = rest.indexOf(before).takeIf { it >= 0 } ?: rest.size
    val order = rest.take(at) + subject + rest.drop(at)
    if (from == into && order == shown) return emptyList()
    // The favourites and a tab's list place nothing, so a card dragged there keeps its own container.
    val isPlaced = into.places && changed.generatedContainer(subject) != into
    val generatedRoom = changed.generatedContainer(subject)?.takeIf { isPlaced }?.let(changed::roomOf)
    val kept = changed.moveOf(into, order)
    val destination =
        kept.copy(
            moved = kept.moved - subject + subject,
            placed = kept.placed + listOfNotNull(generatedRoom?.let { subject to it }),
        )
    val source = from?.takeIf { it != into }?.let { changed.moveOf(it, changed.order(it) - subject) }
    val card = (subject as? LayoutKey.Card)?.card
    val pin = card.takeIf { into == Container.Favourites && it !in changed.index.pins }?.let(LayoutChange::Pin)
    return listOfNotNull(source, destination, pin)
}

/**
 * The edit step of Add card for [control] into a group or the favourites: the card it is the main control of, shown
 * and moved there or pinned, or else a card of its own.
 */
public fun GeneratedLayout.addCard(
    changes: List<LayoutChange>,
    control: ControlId,
    into: Container,
): List<LayoutChange> {
    val existing = cards.values.find { it.unit.main.id == control }
    val card = existing?.key ?: return listOf(LayoutChange.AddCard(control, into))
    val changed = ChangedLayout(this, changes)
    val key = LayoutKey.Card(card)
    val show = listOf(LayoutChange.Show(key)).takeIf { !changed.isShown(card) }.orEmpty()
    val place =
        when {
            into == changed.containerOf(key) -> emptyList()
            into != Container.Favourites -> move(changes = changes + show, subject = key, into = into, before = null)
            card in changed.index.pins -> emptyList()
            else -> listOf(LayoutChange.Pin(card))
        }
    return show + place
}

// The move that leaves [container] in [order], with what earlier moves into it recorded about the items still there.
private fun ChangedLayout.moveOf(container: Container, order: List<LayoutKey>): LayoutChange.Move {
    val earlier = index.moveInto(container)
    return LayoutChange.Move(
        into = container,
        order = order,
        moved = earlier?.moved.orEmpty().filter { it in order },
        placed = earlier?.placed.orEmpty().filterKeys { it in order },
    )
}
