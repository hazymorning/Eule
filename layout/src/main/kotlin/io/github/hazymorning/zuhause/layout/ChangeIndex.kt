package io.github.hazymorning.zuhause.layout

/**
 * The latest change of each slot, keyed by the merged card where linked devices made one, looked up by subject. Each
 * is stored with the keys it was written with, so it follows its device if the link goes.
 */
internal class ChangeIndex(changes: List<LayoutChange>, private val linkedKeys: Map<CardKey, CardKey>) {
    val latest: List<LayoutChange> =
        changes.map { it.merged(linkedKeys) }.let { all ->
            val last = all.withIndex().associate { it.value.slot to it.index }
            all.filterIndexed { index, change -> last[change.slot] == index }
        }
    private val storedOf = changes.associateBy { it.merged(linkedKeys) }
    val moves: List<LayoutChange.Move> = latest.filterIsInstance<LayoutChange.Move>()
    private val hides = latest.filterIsInstance<LayoutChange.Hide>().groupBy({ it.fromFavouritesOnly }, { it.subject })
    val hidden: Set<LayoutKey> = hides[false].orEmpty().toSet()
    val hiddenFromFavourites: Set<LayoutKey> = hides[true].orEmpty().toSet()
    val shown: Set<LayoutKey> = latest.filterIsInstance<LayoutChange.Show>().mapTo(mutableSetOf()) { it.subject }

    /** What each tab leaves out of its own list, in the order it was left out. */
    val hiddenIn: Map<Container, Set<LayoutKey>> =
        latest
            .filterIsInstance<LayoutChange.HideIn>()
            .groupBy({ it.view }, { it.subject })
            .mapValues { (_, subjects) -> subjects.toSet() }

    /** What was put in each list that holds only what is put in it, a section of the user's own, in that order. */
    val shownIn: Map<Container, List<LayoutKey>> =
        latest.filterIsInstance<LayoutChange.ShowIn>().groupBy({ it.view }, { it.subject })
    private val renames = latest.filterIsInstance<LayoutChange.Rename>().filter { it.name.isNotBlank() }
    val names: Map<LayoutKey, String> = renames.associate { it.subject to it.name }
    val icons: Map<CardKey, String> = latest.filterIsInstance<LayoutChange.SetIcon>().associate { it.card to it.icon }
    val images: Map<CardKey, String> =
        latest.filterIsInstance<LayoutChange.SetImage>().associate {
            it.card to it.image
        }
    private val resizes = latest.filterIsInstance<LayoutChange.Resize>().groupBy { it.view }

    /** The sizes cards were given on the page of their room, and on Home. */
    val sizes: Map<CardKey, CardSize> = resizes[null].orEmpty().associate { it.card to it.size }
    val homeSizes: Map<CardKey, CardSize> =
        resizes[Container.HomeSections].orEmpty().associate { it.card to it.size }
    val pins: List<CardKey> = latest.filterIsInstance<LayoutChange.Pin>().map { it.card }

    /** The form of each section the user gave one, a room's section by its group. */
    val forms: Map<Section, SectionForm> =
        latest.filterIsInstance<LayoutChange.SetForm>().associate { it.section.current to it.form }

    /** Whether the favourites are the user's own: the pinned cards and no others ([LayoutChange.KeepFavourites]). */
    val keepsFavourites: Boolean = LayoutChange.KeepFavourites in latest
    val added: List<LayoutChange.AddCard> = latest.filterIsInstance<LayoutChange.AddCard>()
    val createdGroups: List<LayoutChange.CreateGroup> = latest.filterIsInstance<LayoutChange.CreateGroup>()
    val createdSections: List<LayoutChange.CreateSection> = latest.filterIsInstance<LayoutChange.CreateSection>()

    fun moveInto(container: Container): LayoutChange.Move? = moves.lastOrNull { it.into == container }

    /** A change of [latest] as it was written. */
    fun stored(change: LayoutChange): LayoutChange = storedOf.getValue(change)

    /** A stored [change] without the items whose merged key is one of [keys]. */
    fun without(change: LayoutChange, keys: Set<LayoutKey>): LayoutChange {
        if (change !is LayoutChange.Move) return change
        val isKept = { key: LayoutKey -> key.merged(linkedKeys) !in keys }
        return change.copy(
            order = change.order.filter(isKept),
            moved = change.moved.filter(isKept),
            placed = change.placed.filterKeys(isKept),
        )
    }
}

// Of the changes that set the same thing, only the latest counts. A pin and a hide from the favourites only both say
// whether the card is a favourite, so the later one wins.
private val LayoutChange.slot: Pair<String, Any?>
    get() =
        when (this) {
            is LayoutChange.Move -> "move" to into
            is LayoutChange.Resize -> "resize" to (card to view)
            is LayoutChange.Hide -> (if (fromFavouritesOnly) "pin" else "visibility") to subject
            is LayoutChange.Show -> "visibility" to subject
            is LayoutChange.HideIn -> "view" to (view to subject)
            is LayoutChange.ShowIn -> "view" to (view to subject)
            is LayoutChange.Rename -> "rename" to subject
            is LayoutChange.SetIcon -> "icon" to card
            is LayoutChange.SetImage -> "image" to card
            is LayoutChange.AddCard -> "add" to control
            is LayoutChange.CreateRoom -> "room" to room
            is LayoutChange.CreateGroup -> "group" to group
            is LayoutChange.CreateSection -> "section" to section
            is LayoutChange.Pin -> "pin" to LayoutKey.Card(card)
            is LayoutChange.Unpin -> "pin" to LayoutKey.Card(card)
            is LayoutChange.SetBackdrop -> "backdrop" to room
            is LayoutChange.SetAccent -> "accent" to null
            is LayoutChange.SetCorners -> "corners" to null
            is LayoutChange.SetForm -> "form" to section.current
            LayoutChange.KeepFavourites -> "favourites" to null
            is LayoutChange.Bundle -> "bundle" to bundle.main
            is LayoutChange.Unbundle -> "bundle" to main
        }

// A change written for a linked device applies to the card the linked devices make together.
private fun LayoutChange.merged(linkedKeys: Map<CardKey, CardKey>): LayoutChange =
    when (this) {
        is LayoutChange.Move -> {
            copy(
                order = order.map { it.merged(linkedKeys) }.distinct(),
                moved = moved.map { it.merged(linkedKeys) }.distinct(),
                placed = placed.mapKeys { it.key.merged(linkedKeys) },
            )
        }

        is LayoutChange.Resize -> {
            copy(card = card.merged(linkedKeys))
        }

        is LayoutChange.Hide -> {
            copy(subject = subject.merged(linkedKeys))
        }

        is LayoutChange.Show -> {
            copy(subject = subject.merged(linkedKeys))
        }

        is LayoutChange.HideIn -> {
            copy(subject = subject.merged(linkedKeys))
        }

        is LayoutChange.ShowIn -> {
            copy(subject = subject.merged(linkedKeys))
        }

        is LayoutChange.Rename -> {
            copy(subject = subject.merged(linkedKeys))
        }

        is LayoutChange.SetIcon -> {
            copy(card = card.merged(linkedKeys))
        }

        is LayoutChange.SetImage -> {
            copy(card = card.merged(linkedKeys))
        }

        is LayoutChange.Pin -> {
            copy(card = card.merged(linkedKeys))
        }

        is LayoutChange.Unpin -> {
            copy(card = card.merged(linkedKeys))
        }

        is LayoutChange.AddCard, is LayoutChange.CreateRoom, is LayoutChange.CreateGroup -> {
            this
        }

        is LayoutChange.CreateSection -> {
            this
        }

        is LayoutChange.SetBackdrop, is LayoutChange.SetAccent, LayoutChange.KeepFavourites -> {
            this
        }

        is LayoutChange.SetCorners -> {
            this
        }

        is LayoutChange.SetForm -> {
            this
        }

        is LayoutChange.Bundle, is LayoutChange.Unbundle -> {
            this
        }
    }

private fun LayoutKey.merged(linkedKeys: Map<CardKey, CardKey>): LayoutKey =
    if (this is LayoutKey.Card) LayoutKey.Card(card.merged(linkedKeys)) else this

private fun CardKey.merged(linkedKeys: Map<CardKey, CardKey>): CardKey = linkedKeys[this] ?: this
