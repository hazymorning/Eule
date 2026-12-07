package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.RoomId

/**
 * The layout shown: the generated layout plus the user's changes. [statusCards] holds every card, hidden or not;
 * [removedFavourites] the cards taken out of the favourites, in the order they were taken out, and [removedRooms] the
 * rooms taken off Home alone, which show everywhere else. [sections] are Home's sections in their order, those left
 * out of Home among them. [lights], [music] and [remote] are how those tabs arrange their own lists, and [forms] the
 * form of each section the user gave one, a room's section by its group.
 */
public data class HomeLayout(
    public val rooms: List<RoomLayout>,
    public val favourites: List<CardLayout>,
    public val weather: ControlId?,
    public val statusCards: List<CardLayout>,
    public val removedFavourites: List<CardLayout> = emptyList(),
    public val removedRooms: List<RoomId> = emptyList(),
    public val sections: List<HomeSection> = generatedHomeSections.map { HomeSection(it) },
    public val lights: ViewLayout = ViewLayout(),
    public val music: ViewLayout = ViewLayout(),
    public val remote: ViewLayout = ViewLayout(),
    public val forms: Map<Section, SectionForm> = emptyMap(),
)

/**
 * A section of Home: its rooms, its favourites, its weather, or one of the user's own, which holds the [cards] put in
 * it. [name] is the user's name for it, else the one a section of the user's own was made with ([generatedName]); null
 * where the section is named by itself. [isShown] is false for a section left out of Home, which the list behind Add
 * brings back.
 */
public data class HomeSection(
    public val section: Section,
    public val name: String? = null,
    public val cards: List<CardLayout> = emptyList(),
    public val isShown: Boolean = true,
    public val generatedName: String? = null,
)

/** Home's sections as a new home has them: its rooms, its favourites, then its weather. */
internal val generatedHomeSections: List<Section> = listOf(Section.Rooms, Section.Favourites, Section.Weather)

/** The form [section] shows in: the user's, or the one it has by itself. */
public fun HomeLayout.formOf(section: Section): SectionForm = forms[section] ?: section.generatedForm

/** Every card of the layout: the rooms', the favourites and the status cards. */
public fun HomeLayout.allCards(): Sequence<CardLayout> =
    rooms.asSequence().flatMap { room -> room.groups.flatMap { it.cards } } + favourites + statusCards

/**
 * The card whose sheet tells of [control] in [home]: the one it stands on, else its device's, as the card of a lock
 * tells of its battery and a lamp's of its update; null where the layout shows neither.
 */
public fun HomeLayout.cardShowing(control: ControlId, home: Home): CardKey? {
    val cards = allCards()
    cards.firstOrNull { control in it.controls }?.let { return it.key }
    val device = home.controls[control]?.device ?: return null
    return cards.firstOrNull { it.key == CardKey.OfDevice(device) }?.key
        ?: cards.firstOrNull { home.controls[it.mainControl]?.device == device }?.key
}

/** The generated layout with [changes] applied: placements, visibility, order, names, then favourites. */
public fun GeneratedLayout.with(changes: List<LayoutChange>): HomeLayout = ChangedLayout(this, changes).layout()

/**
 * The edit step that drops [subject] into [into] before [before], or at its end; empty when nothing moves. A move among
 * the favourites makes them the user's own first ([keptFavourites]).
 */
public fun GeneratedLayout.move(
    changes: List<LayoutChange>,
    subject: LayoutKey,
    into: Container,
    before: LayoutKey?,
): List<LayoutChange> =
    if (into == Container.Favourites) {
        keepingFavourites(changes) { kept -> moveStep(kept, subject, into, before) }
    } else {
        moveStep(changes, subject, into, before)
    }

private fun GeneratedLayout.moveStep(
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
 * and moved there or pinned, or else a card of its own. One added to the favourites makes them the user's own first
 * ([keptFavourites]), and comes after them.
 */
public fun GeneratedLayout.addCard(
    changes: List<LayoutChange>,
    control: ControlId,
    into: Container,
): List<LayoutChange> =
    if (into == Container.Favourites) {
        keepingFavourites(changes) { kept -> addCardStep(kept, control, into) }
    } else {
        addCardStep(changes, control, into)
    }

/**
 * The edit step that makes [card] a favourite, after the others, or takes it out of the favourites, also where use
 * would bring it in. It makes the favourites the user's own first ([keptFavourites]), so taking one out brings no
 * other in. Empty when it is so already.
 */
public fun GeneratedLayout.setFavourite(
    changes: List<LayoutChange>,
    card: CardKey,
    isFavourite: Boolean,
): List<LayoutChange> =
    keepingFavourites(changes) { kept ->
        val changed = ChangedLayout(this, kept)
        val key = LayoutKey.Card(card)
        val isShown = key in changed.order(Container.Favourites)
        when {
            isFavourite == isShown -> emptyList()
            isFavourite -> listOf(LayoutChange.Pin(card))
            else -> listOf(LayoutChange.Hide(key, fromFavouritesOnly = true))
        }
    }

/**
 * What makes the favourites the user's own before their first change of them: a pin for each favourite shown, in its
 * order, then [LayoutChange.KeepFavourites]; empty once they are. Nothing on Home changes by it, but from then on the
 * favourites are what the user chose: use brings no card in, and none takes the place of one taken out.
 */
internal fun GeneratedLayout.keptFavourites(changes: List<LayoutChange>): List<LayoutChange> {
    val changed = ChangedLayout(this, changes)
    if (changed.index.keepsFavourites) return emptyList()
    val shown = changed.order(Container.Favourites).mapNotNull { (it as? LayoutKey.Card)?.card }
    return shown.map(LayoutChange::Pin) + LayoutChange.KeepFavourites
}

// [step] on the favourites kept as the user's own, with what keeps them first; empty when the step changes nothing.
private fun GeneratedLayout.keepingFavourites(
    changes: List<LayoutChange>,
    step: (List<LayoutChange>) -> List<LayoutChange>,
): List<LayoutChange> {
    val kept = keptFavourites(changes)
    val changed = step(changes + kept)
    return if (changed.isEmpty()) emptyList() else kept + changed
}

private fun GeneratedLayout.addCardStep(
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
