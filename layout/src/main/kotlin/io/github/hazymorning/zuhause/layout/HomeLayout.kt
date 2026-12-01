package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.ControlId

/** The layout shown: the generated layout plus the user's changes. [statusCards] holds every card, hidden or not. */
public data class HomeLayout(
    public val rooms: List<RoomLayout>,
    public val favourites: List<CardLayout>,
    public val weather: ControlId?,
    public val statusCards: List<CardLayout>,
)

/** The generated layout with [changes] applied: placements, visibility, order, names, then favourites. */
public fun GeneratedLayout.with(changes: List<LayoutChange>): HomeLayout = Arrangement(this, changes).layout()

/** The edit step that drops [item] into [into] before [before], or at its end; empty when nothing moves. */
public fun GeneratedLayout.move(
    changes: List<LayoutChange>,
    item: LayoutKey,
    into: Container,
    before: LayoutKey?,
): List<LayoutChange> {
    val arrangement = Arrangement(this, changes)
    val from = if (into == Container.Favourites) into else arrangement.containerOf(item)
    val shown = arrangement.order(into)
    val rest = shown - item
    val at = rest.indexOf(before).takeIf { it >= 0 } ?: rest.size
    val order = rest.take(at) + item + rest.drop(at)
    if (from == into && order == shown) return emptyList()
    // The favourites place nothing, so a card dragged there keeps its own container.
    val isPlaced = into != Container.Favourites && arrangement.generatedContainer(item) != into
    val generatedRoom = arrangement.generatedContainer(item)?.takeIf { isPlaced }?.let(arrangement::roomOf)
    val kept = arrangement.moveOf(into, order)
    val destination =
        kept.copy(
            moved = kept.moved - item + item,
            placed = kept.placed + listOfNotNull(generatedRoom?.let { item to it }),
        )
    val source = from?.takeIf { it != into }?.let { arrangement.moveOf(it, arrangement.order(it) - item) }
    val card = (item as? LayoutKey.Card)?.card
    val pin = card.takeIf { into == Container.Favourites && it !in arrangement.index.pins }?.let(LayoutChange::Pin)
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
    val arrangement = Arrangement(this, changes)
    val key = LayoutKey.Card(card)
    val show = listOf(LayoutChange.Show(key)).takeIf { !arrangement.isShown(card) }.orEmpty()
    val place =
        when {
            into == arrangement.containerOf(key) -> emptyList()
            into != Container.Favourites -> move(changes = changes + show, item = key, into = into, before = null)
            card in arrangement.index.pins -> emptyList()
            else -> listOf(LayoutChange.Pin(card))
        }
    return show + place
}

// The move that leaves [container] in [order], with what earlier moves into it recorded about the items still there.
private fun Arrangement.moveOf(container: Container, order: List<LayoutKey>): LayoutChange.Move {
    val earlier = index.moveInto(container)
    return LayoutChange.Move(
        into = container,
        order = order,
        moved = earlier?.moved.orEmpty().filter { it in order },
        placed = earlier?.placed.orEmpty().filterKeys { it in order },
    )
}
