package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId

/** The generated layout with one list of changes, worked out item by item (§8.7, apply). */
internal class ChangedLayout(val generated: GeneratedLayout, changes: List<LayoutChange>) {
    val index = ChangeIndex(changes, generated.linkedKeys)
    val rooms: Map<RoomId, GeneratedRoom> = generated.rooms.associateBy { it.id }

    /** Every group, generated or created, with the room it was made in. */
    val groups: Map<GroupId, Pair<GeneratedGroup, RoomId>> =
        (generatedGroups() + index.createdGroups.filter { it.room in rooms }.map { it.group() to it.room })
            .distinctBy { it.first.id }
            .associateBy { it.first.id }

    /** Cards of their own for controls that have none, with the group or the favourites they were added to. */
    val added: Map<CardKey, Pair<GeneratedCard, Container>> =
        index.added
            .filter { CardKey.OfControl(it.control) !in generated.cards && it.control in generated.home.controls }
            .mapNotNull { addedCard(it) }
            .toMap()
    val cards: Map<CardKey, GeneratedCard> = generated.cards + added.mapValues { it.value.first }

    // The latest move of each item in a room or a group; the order of the favourites or of a tab places nothing.
    private val latestMove =
        index.moves
            .filter { it.into.places }
            .flatMap { move -> move.order.map { item -> item to move } }
            .toMap()

    private val members: Map<Container, List<LayoutKey>> by lazy {
        val rooms = generated.rooms.map { LayoutKey.Room(it.id) }
        val generatedMembers =
            listOf(Container.Home to rooms) +
                groups.values.map { (group, room) -> Container.InRoom(room) to listOf(LayoutKey.Group(group.id)) } +
                groups.values.map { (group, _) -> Container.InGroup(group.id) to group.presentCards() } +
                added.map { (key, value) -> value.second to listOf(LayoutKey.Card(key)) }
        val staying =
            generatedMembers.flatMap { (container, items) ->
                items.filter { item -> containerOf(item) == container }.map { item -> container to item }
            }
        val placed =
            latestMove.keys.mapNotNull { item ->
                containerOf(item)?.takeIf { it != generatedContainer(item) }?.let { container -> container to item }
            }
        (staying + placed).groupBy({ it.first }, { it.second }).mapValues { (_, items) -> items.distinct() }
    }

    val cardLayouts: Map<CardKey, CardLayout> by lazy { cards.keys.associateWith(::cardLayout) }

    /** The sections of the user's own on Home, by their ids, with the names they were made with. */
    val ownSections: Map<GroupId, String> = index.createdSections.associate { it.section to it.name }

    // Home's sections as generated, then those of the user's own in the order they were made.
    private val homeSections: List<LayoutKey> by lazy {
        (generatedHomeSections + ownSections.keys.map(Section::Own)).map(LayoutKey::Block)
    }

    // The speakers, TVs and receivers, as Music and the remote list them.
    private val players: List<LayoutKey> by lazy {
        generated.home.controls.values
            .filter { it.cardType == CardType.Media && !it.isAuxiliary }
            .map { LayoutKey.Player(it.id) }
    }

    val roomLayouts: List<RoomLayout> by lazy {
        order(Container.Home).mapNotNull { key -> roomLayout(rooms.getValue((key as LayoutKey.Room).room)) }
    }

    private val favouriteKeys: List<LayoutKey> by lazy {
        val shownRooms = roomLayouts.filter { !it.isHidden && it.leftOut == null }
        val isEligible = { card: CardLayout ->
            !card.isHidden && LayoutKey.Card(card.key) !in index.hiddenFromFavourites
        }
        val eligibleCards =
            shownRooms
                .flatMap { room -> room.groups.filter { !it.isHidden }.flatMap { it.cards } }
                .filter { card -> isEligible(card) && card.leftOut == null }
        val pinned =
            cardLayouts.values
                .filter { card -> card.isPinned && isPresent(card.key) && isEligible(card) }
                .sortedBy { index.pins.indexOf(it.key) }
        // The user's own favourites are the pinned cards alone; the app's are filled by use and plausibility, as many
        // as their form shows.
        val form = index.forms[Section.Favourites] ?: Section.Favourites.generatedForm
        val chosen =
            if (index.keepsFavourites) {
                pinned
            } else {
                favourites(
                    rooms = shownRooms.map { it.id },
                    cards = eligibleCards,
                    pinned = pinned,
                    input = generated.input,
                    slots = generated.input.favouriteSlots.getValue(form),
                    controlsOf = ::controlsOf,
                )
            }
        chosen.map { LayoutKey.Card(it.key) }
    }

    /** Whether the card exists: generated and not absorbed into a group card unless shown, or added. */
    fun isPresent(card: CardKey): Boolean {
        val unit = generated.cards[card]?.unit ?: return card in added
        return unit.absorbedBy == null || LayoutKey.Card(card) in index.shown
    }

    fun isShown(card: CardKey): Boolean {
        val subject = LayoutKey.Card(card)
        return isPresent(card) && subject !in index.hidden && (cards[card]?.leftOut == null || subject in index.shown)
    }

    fun generatedContainer(item: LayoutKey): Container? =
        when (item) {
            is LayoutKey.Card -> added[item.card]?.second ?: generated.groupOf(item.card)?.let(Container::InGroup)
            is LayoutKey.Group -> groups[item.group]?.let { Container.InRoom(it.second) }
            is LayoutKey.Room -> Container.Home.takeIf { item.room in rooms }
            is LayoutKey.Block -> Container.HomeSections
            is LayoutKey.Player, is LayoutKey.Source -> null
        }

    fun roomOf(container: Container): RoomId? =
        when (container) {
            is Container.InGroup -> groups[container.group]?.second
            is Container.InRoom -> container.room
            Container.Home, Container.Favourites, Container.Lights, Container.Music, Container.Remote -> null
            Container.HomeSections, is Container.OwnSection -> null
        }

    fun groupsIn(room: RoomId): List<GroupId> = order(Container.InRoom(room)).map { (it as LayoutKey.Group).group }

    /** Where [item] is: where the user put it, unless the server moved its device since or that place is gone. */
    fun containerOf(item: LayoutKey): Container? {
        val generatedContainer = generatedContainer(item)
        val move = latestMove[item]?.takeIf { generatedContainer != null && it.into != generatedContainer }
        val isLive = move != null && move.placed[item] == generatedContainer?.let(::roomOf)
        val topic = (item as? LayoutKey.Card)?.let { cards[it.card]?.topic }
        return move?.takeIf { isLive }?.let { destination(it.into, topic) } ?: generatedContainer
    }

    /**
     * The items of [container] in the order shown: the user's order for the moved items, generation's for the rest.
     * Lights orders the rooms, Music and the remote the players, in the server's order before any move.
     */
    fun order(container: Container): List<LayoutKey> {
        val items =
            when (container) {
                Container.Favourites -> favouriteKeys
                Container.Lights -> order(Container.Home)
                Container.Music, Container.Remote -> players
                Container.Home, is Container.InRoom, is Container.InGroup -> members[container].orEmpty()
                Container.HomeSections -> homeSections
                is Container.OwnSection -> ownCards(container)
            }
        val move = index.moveInto(container) ?: return items
        val moved = move.moved.toSet()
        val flowing = items.filter { it !in moved }.iterator()
        return items.inOrderOf(move.order).map { if (it in moved) it else flowing.next() }
    }

    fun layout(): HomeLayout =
        HomeLayout(
            rooms = roomLayouts,
            favourites = order(Container.Favourites).mapNotNull { cardLayouts[(it as LayoutKey.Card).card] },
            weather = generated.home.weatherControls.firstOrNull(),
            statusCards = cardLayouts.values.toList(),
            removedFavourites = removedFavourites(),
            removedRooms = leftOutOf(Container.Home).mapNotNull { key -> (key as? LayoutKey.Room)?.room },
            sections = homeSectionLayouts(),
            lights = viewLayout(Container.Lights),
            music = viewLayout(Container.Music),
            remote = viewLayout(Container.Remote),
            forms = index.forms,
        )

    // The cards taken out of the favourites that could be brought back: present, and neither hidden nor left out.
    private fun removedFavourites(): List<CardLayout> =
        index.hiddenFromFavourites
            .mapNotNull { key -> (key as? LayoutKey.Card)?.let { cardLayouts[it.card] } }
            .filter { card -> isPresent(card.key) && !card.isHidden && card.leftOut == null }

    private fun viewLayout(view: Container): ViewLayout =
        ViewLayout(order = order(view), hidden = index.hiddenIn[view].orEmpty())

    /** What the user left out of [view] alone, in the order it was left out, of what is still there. */
    fun leftOutOf(view: Container): List<LayoutKey> {
        val there = order(view).toSet()
        return index.hiddenIn[view].orEmpty().filter { it in there }
    }

    // The cards put in a section of the user's own that are there to show: present, neither hidden nor left out.
    private fun ownCards(section: Container.OwnSection): List<LayoutKey> =
        index.shownIn[section].orEmpty().filter { key ->
            val card = (key as? LayoutKey.Card)?.card
            card != null && isShown(card) && cardLayouts[card]?.isHidden == false
        }

    // Home's sections in their order, each with its name, an own one's cards, and whether Home shows it.
    private fun homeSectionLayouts(): List<HomeSection> {
        val leftOut = index.hiddenIn[Container.HomeSections].orEmpty()
        return order(Container.HomeSections).map { key ->
            val section = (key as LayoutKey.Block).section
            val own = (section as? Section.Own)?.id
            HomeSection(
                section = section,
                name = index.names[key] ?: own?.let(ownSections::get),
                generatedName = own?.let(ownSections::get),
                cards =
                own
                    ?.let { order(Container.OwnSection(it)) }
                    .orEmpty()
                    .mapNotNull { cardLayouts[(it as LayoutKey.Card).card] },
                isShown = key !in leftOut,
            )
        }
    }

    private fun GeneratedGroup.presentCards(): List<LayoutKey> = cards.filter(::isPresent).map { LayoutKey.Card(it) }
}

// A group that is gone while its room exists means the card's [topic] group there, else the room's unnamed or first
// group; generated ids start with the room.
private fun ChangedLayout.destination(into: Container, topic: GroupTopic?): Container? {
    if (into is Container.InRoom) return into.takeIf { into.room in rooms }
    val group = (into as Container.InGroup).group
    val room = rooms.keys.filter { group.value.startsWith("${it.value}/") }.maxByOrNull { it.value.length }
    val inRoom = groups.values.filter { it.second == room }.map { it.first }
    val unnamed = inRoom.find { it.id.value.endsWith("/all") }
    val replacement = inRoom.find { it.topic == topic } ?: unnamed ?: inRoom.firstOrNull()
    return if (group in groups) into else replacement?.let { Container.InGroup(it.id) }
}

private fun ChangedLayout.roomLayout(room: GeneratedRoom): RoomLayout? {
    val key = LayoutKey.Room(room.id)
    val groupLayouts = groupsIn(room.id).map(::groupLayout)
    val inShownGroups = groupLayouts.filter { !it.isHidden }.flatMap { it.cards }
    val shown = inShownGroups.filter { !it.isHidden && it.leftOut == null }
    val isMore = room.id == RoomId.More
    val isAlwaysShown = isMore || room.room.isCreated || room.room.isProposal || key in index.shown
    val lights = shown.filter { it.cardType == CardType.Light }.map { it.mainControl }
    val isControllable = { card: CardLayout -> card.cardType.isControllable }
    val layout =
        RoomLayout(
            id = room.id,
            name = index.names[key] ?: room.name,
            generatedName = room.name,
            isCreated = room.room.isCreated,
            leftOut = LeftOutReason.NoControllableCard.takeIf { !isAlwaysShown && shown.none(isControllable) },
            isHidden = key in index.hidden,
            groups = groupLayouts,
            roomLight = if (isMore) emptyList() else lights,
            temperatureSources = room.temperatureSources,
            humiditySources = room.humiditySources,
            removed = removedIn(room.id, groupLayouts),
            removedGroups =
            index.hiddenIn[Container.InRoom(room.id)]
                .orEmpty()
                .mapNotNull { (it as? LayoutKey.Group)?.group }
                .filter { group -> groupLayouts.any { it.id == group } },
        )
    return layout.takeIf { !isMore || shown.isNotEmpty() }
}

// The cards of [groups], the room's, that were taken off the room's page alone, in the order they were taken off.
private fun ChangedLayout.removedIn(room: RoomId, groups: List<GroupLayout>): List<CardKey> {
    val inRoom = groups.flatMap { group -> group.cards.map { it.key } }.toSet()
    return index.hiddenIn[Container.InRoom(room)]
        .orEmpty()
        .mapNotNull { key -> (key as? LayoutKey.Card)?.card }
        .filter { it in inRoom }
}

private fun ChangedLayout.groupLayout(id: GroupId): GroupLayout {
    val group = groups.getValue(id).first
    return GroupLayout(
        id = id,
        topic = group.topic,
        name = index.names[LayoutKey.Group(id)] ?: group.name,
        generatedName = group.name,
        isHidden = LayoutKey.Group(id) in index.hidden,
        cards = order(Container.InGroup(id)).mapNotNull { cardLayouts[(it as LayoutKey.Card).card] },
    )
}

private fun ChangedLayout.cardLayout(key: CardKey): CardLayout {
    val card = cards.getValue(key)
    val subject = LayoutKey.Card(key)
    val shownAs = card.unit.absorbedBy?.takeIf { !isPresent(key) } ?: key
    val isFavouriteOnly = added[key]?.second == Container.Favourites
    val room = if (isFavouriteOnly) null else containerOf(LayoutKey.Card(shownAs))?.let(::roomOf)
    val type = card.unit.main.cardType
    val rules = generated.input.sizeRules
    val allowed = rules.allowed[type].orEmpty()
    val generatedSize = rules.generated[type] ?: CardSize.Small
    val generatedName = card.nameIn(rooms[room]?.words ?: WordSet.None)
    return CardLayout(
        key = key,
        cardType = type,
        mainControl = card.unit.main.id,
        controls = card.unit.controls.map { it.id },
        includes = card.unit.includes,
        room = room,
        generatedRoom = if (key in added) room else card.room,
        name = index.names[subject] ?: generatedName,
        generatedName = generatedName,
        icon = index.icons[key]?.takeIf { it.isNotBlank() },
        image = index.images[key],
        size = index.sizes[key]?.takeIf { it in allowed } ?: generatedSize,
        generatedSize = generatedSize,
        homeSize = index.homeSizes[key]?.takeIf { it in allowed } ?: HOME_SIZE,
        allowedSizes = allowed,
        leftOut = card.leftOut?.takeIf { subject !in index.shown },
        isHidden = subject in index.hidden,
        isPinned = key in index.pins || isFavouriteOnly,
        isAdded = key in added,
    )
}

// An added card with where it goes: the favourites, its group, or, if that group is gone, where its place went.
private fun ChangedLayout.addedCard(change: LayoutChange.AddCard): Pair<CardKey, Pair<GeneratedCard, Container>>? {
    val control = generated.home.controls.getValue(change.control)
    val into =
        when (change.into) {
            Container.Favourites -> change.into
            is Container.InGroup -> destination(change.into, control.cardType.topic)
            Container.Home, is Container.InRoom, Container.Lights, Container.Music, Container.Remote -> null
            Container.HomeSections, is Container.OwnSection -> null
        } ?: return null
    val device = generated.home.devices.find { it.id == control.device }
    val unit = CardUnit(key = CardKey.OfControl(control.id), controls = listOf(control), device = device, room = null)
    val room = (into as? Container.InGroup)?.let { groups.getValue(it.group).second }
    return unit.key to (GeneratedCard(unit, room ?: RoomId.More, leftOut = null) to into)
}

private fun ChangedLayout.generatedGroups(): List<Pair<GeneratedGroup, RoomId>> =
    generated.rooms.flatMap { room -> room.groups.map { it to room.id } }

// The controls a card stands for: its own, and the members of the group its main control is.
private fun ChangedLayout.controlsOf(card: CardLayout): Set<ControlId> =
    card.controls.toSet() + cards.getValue(card.key).includedControls

private fun LayoutChange.CreateGroup.group(): GeneratedGroup =
    GeneratedGroup(id = group, topic = topic, name = name.ifBlank { null }, cards = emptyList())
