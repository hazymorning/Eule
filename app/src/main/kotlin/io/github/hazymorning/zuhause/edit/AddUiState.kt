package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.navigation.MOST_TABS
import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.choosablePlaces
import io.github.hazymorning.zuhause.feature.players
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Control
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.editableCards
import io.github.hazymorning.zuhause.home.editableRooms
import io.github.hazymorning.zuhause.home.pageCards
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.GroupId
import io.github.hazymorning.zuhause.layout.GroupTopic
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.RoomLayout
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.topic
import io.github.hazymorning.zuhause.media.musicUiState
import io.github.hazymorning.zuhause.sheet.AddPlace
import io.github.hazymorning.zuhause.tabs

/** Something the list behind edit mode's Add puts on a page or takes off it. */
internal sealed interface AddItem {
    data class Room(val room: RoomId) : AddItem

    data class Card(val card: CardKey) : AddItem

    /** A control that is the main one of no card yet: put on a page, it gets a card of its own. */
    data class Control(val control: ControlId) : AddItem

    data class Player(val control: ControlId) : AddItem

    data class Source(val tv: ControlId, val name: String) : AddItem

    data class Tab(val tab: ShownTab) : AddItem

    /** A section of the page: one of Home's, or one of a room's. */
    data class Part(val section: Section) : AddItem
}

/**
 * A row of the list: what it stands for, its [name], over one quiet [detail] where its group does not say it, such
 * as its room, whether it stands on the page ([isOn]), and whether the row takes a tap, which a place does not while
 * the menu is full. A section that names itself has no [name] of the user's but its [topic], or is one of Home's.
 */
internal data class AddRow(
    val item: AddItem,
    val name: String?,
    val isOn: Boolean,
    val detail: String? = null,
    val isEnabled: Boolean = true,
    val topic: GroupTopic? = null,
)

/** What a group of the list is headed with. */
internal sealed interface AddHeading {
    /** What was taken off the page last. */
    data object Recent : AddHeading

    data object Rooms : AddHeading

    /** A room by its name. */
    data class Named(val name: String) : AddHeading

    /** A section of a room, by the user's name for it, else by its [topic]. */
    data class Part(val name: String?, val topic: GroupTopic?) : AddHeading

    /** The sections of the page, with the way to a new one. */
    data object Sections : AddHeading

    /** What a search found. */
    data object Matches : AddHeading

    data object Speakers : AddHeading

    data object Tvs : AddHeading

    /** A TV's sources, named after it ([tv]) once more than one TV has any. */
    data class Sources(val tv: String?) : AddHeading

    /** The pages a tab can lead to. */
    data object Pages : AddHeading
}

/** Rows under a heading; [more] counts the rows a search found beyond those it lists. */
internal data class AddGroup(val heading: AddHeading, val rows: List<AddRow>, val more: Int = 0)

/**
 * The list behind edit mode's Add for one page: its [groups], and whether it [isSearched], which the lists that grow
 * long are.
 */
internal data class AddUiState(val groups: List<AddGroup>, val isSearched: Boolean = false)

/**
 * All that can stand on the page [place], ticked while it does. Without a [query], what was taken off last leads, then
 * everything the page chooses from in its groups: Home's rooms and each room's cards, a room's cards by section, the
 * lights by room, Music's speakers, the remote's TVs and their sources, the menu's places. With one, the lists that
 * are searched show what matches every word of it by name and room instead, from the whole home where the page can
 * take anything; [more] names More.
 */
internal fun addUiState(state: AppState, place: AddPlace, query: String, more: String): AddUiState {
    val home = state.home
    val layout = state.layout
    if (home == null || layout == null) return AddUiState(emptyList())
    val list = AddList(state = state, home = home, layout = layout, more = more, words = wordsOf(query))
    return when (place) {
        AddPlace.Home -> AddUiState(list.favourites(withRooms = true), isSearched = true)
        AddPlace.Favourites -> AddUiState(list.favourites(withRooms = false), isSearched = true)
        is AddPlace.Room -> AddUiState(list.room(place.room), isSearched = true)
        is AddPlace.Of -> list.section(place.section)
        AddPlace.Lights -> AddUiState(list.lights(), isSearched = true)
        AddPlace.Music -> AddUiState(list.speakers())
        AddPlace.Remote -> AddUiState(list.remote())
        AddPlace.Menu -> AddUiState(list.menu())
    }
}

private fun wordsOf(query: String): List<String> = query.lowercase().split(' ').filter { it.isNotBlank() }

/**
 * The name of [room], null for More: as the layout has it, or, for a room made a moment ago, before self-setup has
 * placed it, by the change that made it.
 */
internal fun AppState.nameOf(room: RoomId): String? =
    layout?.run { rooms.find { it.id == room }?.name }
        ?: changes.changes
            .filterIsInstance<LayoutChange.CreateRoom>()
            .find { it.room == room }
            ?.name

// What every list is built from: the home, its layout, More's name and the words searched for, if any.
private class AddList(
    val state: AppState,
    val home: Home,
    val layout: HomeLayout,
    val more: String,
    val words: List<String>,
) {
    val isSearching: Boolean get() = words.isNotEmpty()
    private val roomNames = layout.rooms.associate { it.id to (it.name ?: more) }
    private val cardOf = layout.statusCards.associateBy { it.mainControl }

    private val devices = home.devices.associateBy { it.id }

    // A control by its own name, or its device's where it has none.
    fun nameOf(control: Control): String = control.name.ifEmpty { devices[control.device]?.name.orEmpty() }

    fun nameOf(card: CardLayout): String = card.name ?: home.controls[card.mainControl]?.let(::nameOf).orEmpty()

    fun roomOf(card: CardLayout): String? = card.room?.let(roomNames::get)

    fun nameOf(room: RoomLayout): String = room.name ?: more

    fun matches(vararg texts: String?): Boolean {
        val text = texts.filterNotNull().joinToString(" ").lowercase()
        return words.all { it in text }
    }

    // Every control of the home that matches the search, each as its card where it is a card's main one: named as its
    // card is, else by its own name or its device's, with the room it shows in; those of [first] lead, then by room in
    // the rooms' order and by name. [isOn] says whether a row stands on the page.
    fun found(first: RoomId? = null, isOn: (CardLayout?) -> Boolean): AddGroup {
        val order = layout.rooms.map { it.id }
        val shownIn = layout.statusCards.flatMap { card -> card.controls.map { it to card.room } }.toMap()
        val rows =
            home.controls.values
                .mapNotNull { control ->
                    val card = cardOf[control.id]
                    val room = shownIn[control.id] ?: control.room
                    val name = card?.let(::nameOf) ?: nameOf(control)
                    val roomName = room?.let(roomNames::get)
                    val row =
                        AddRow(
                            item = card?.let { AddItem.Card(it.key) } ?: AddItem.Control(control.id),
                            name = name,
                            isOn = isOn(card),
                            detail = roomName.takeIf { room != first },
                        )
                    (row to room).takeIf { name.isNotBlank() && matches(name, roomName) }
                }.sortedWith(
                    compareBy(
                        { (_, room) -> room != first },
                        { (_, room) -> order.indexOf(room).takeIf { it >= 0 } ?: order.size },
                        { (row) -> row.name.orEmpty().lowercase() },
                    ),
                ).map { it.first }
        val shown = rows.take(Counts.searchResults)
        return AddGroup(AddHeading.Matches, shown, more = rows.size - shown.size)
    }
}

// Home, or all favourites: what was taken out of the favourites last, and off Home; Home's sections, each ticked while
// Home shows it; Home's rooms, likewise; then every shown room's cards, each ticked while it is a favourite.
private fun AddList.favourites(withRooms: Boolean): List<AddGroup> {
    val favourites = layout.favourites.map { it.key }.toSet()
    val onHome = { room: RoomLayout -> !room.isHidden && room.id !in layout.removedRooms }
    val card = { shown: CardLayout, detail: String? ->
        AddRow(AddItem.Card(shown.key), name = nameOf(shown), isOn = shown.key in favourites, detail = detail)
    }
    val room = { shown: RoomLayout -> AddRow(AddItem.Room(shown.id), name = nameOf(shown), isOn = onHome(shown)) }
    val rooms = layout.editableRooms()
    if (isSearching) {
        val found = found { it != null && it.key in favourites }
        val foundRooms = rooms.filter { withRooms && matches(nameOf(it)) }.map(room)
        return listOf(AddGroup(AddHeading.Rooms, foundRooms), found).filter { it.rows.isNotEmpty() }
    }
    val takenOff =
        layout.removedFavourites.takeLast(RECENT).reversed().map { card(it, roomOf(it)) } +
            rooms.filter { withRooms && it.id in layout.removedRooms.takeLast(RECENT) }.map(room)
    val byRoom =
        layout.shownRooms().map { shown ->
            AddGroup(AddHeading.Named(nameOf(shown)), shown.shownCards().map { card(it, null) })
        }
    val sections =
        layout.sections.map { shown ->
            AddRow(item = AddItem.Part(shown.section), name = shown.name, isOn = shown.isShown)
        }
    val groups =
        listOf(AddGroup(AddHeading.Recent, takenOff)) +
            listOfNotNull(AddGroup(AddHeading.Sections, sections).takeIf { withRooms }) +
            listOfNotNull(AddGroup(AddHeading.Rooms, rooms.map(room)).takeIf { withRooms }) +
            byRoom
    // The rooms' and the sections' groups show even while they are empty, as they hold the ways to new ones.
    return groups.filter { it.rows.isNotEmpty() || it.heading == AddHeading.Rooms || it.heading == AddHeading.Sections }
}

// A room's page: what was taken off it last, its sections, each ticked while the page shows it, with the way to a new
// one, then every card the room has by section, each ticked while the page shows it. A search finds any control of the
// home, the room's own first; one from elsewhere is ticked to bring it in. A room made a moment ago has nothing yet
// but what a search brings in.
private fun AddList.room(id: RoomId): List<AddGroup> {
    val room = layout.rooms.find { it.id == id }
    val onPage = room?.pageCards().orEmpty().map { it.key }.toSet()
    val isOnPage = { card: CardLayout? -> card != null && card.key in onPage }
    if (isSearching) return listOf(found(first = id, isOn = isOnPage)).filter { it.rows.isNotEmpty() }
    if (room == null) return listOf(AddGroup(AddHeading.Sections, emptyList()))
    val cards = room.editableCards().associateBy { it.key }
    val row = { card: CardLayout -> AddRow(AddItem.Card(card.key), name = nameOf(card), isOn = isOnPage(card)) }
    val takenOff = room.removed.takeLast(RECENT).reversed().mapNotNull(cards::get).map(row)
    val groups = room.groups.filter { !it.isHidden }
    val sections =
        groups.map { group ->
            AddRow(
                item = AddItem.Part(Section.Group(group.id)),
                name = group.name,
                isOn = group.id !in room.removedGroups,
                topic = group.topic ?: group.cards.firstOrNull()?.cardType?.topic,
            )
        }
    val bySection =
        groups.map { group ->
            val topic = group.topic ?: group.cards.firstOrNull()?.cardType?.topic
            AddGroup(AddHeading.Part(group.name, topic), group.cards.mapNotNull { cards[it.key] }.map(row))
        }
    val listed = listOf(AddGroup(AddHeading.Recent, takenOff), AddGroup(AddHeading.Sections, sections)) + bySection
    return listed.filter { it.rows.isNotEmpty() || it.heading == AddHeading.Sections }
}

// The cards one section can hold, each ticked while it holds it, or for Home's rooms the rooms: a room's section takes
// the room's cards and, by a search, any other; one of the user's own on Home any card; the favourites theirs.
private fun AddList.section(section: Section): AddUiState =
    when (section) {
        is Section.Group -> AddUiState(group(section.group), isSearched = true)
        is Section.Own -> AddUiState(own(section.id), isSearched = true)
        Section.Favourites -> AddUiState(favourites(withRooms = false), isSearched = true)
        Section.Rooms -> AddUiState(homeRooms())
        Section.Weather, is Section.InRoom -> AddUiState(emptyList())
    }

// A room's section: the room's cards by section, each ticked while this section shows it on the page.
private fun AddList.group(id: GroupId): List<AddGroup> {
    val room = layout.rooms.find { room -> room.groups.any { it.id == id } } ?: return emptyList()
    val onPage = room.pageCards().map { it.key }.toSet()
    val inSection = room.groups.first { it.id == id }.cards.map { it.key }.filter { it in onPage }.toSet()
    val isIn = { card: CardLayout? -> card != null && card.key in inSection }
    if (isSearching) return listOf(found(first = room.id, isOn = isIn)).filter { it.rows.isNotEmpty() }
    val row = { card: CardLayout -> AddRow(AddItem.Card(card.key), name = nameOf(card), isOn = isIn(card)) }
    return room.groups
        .filter { !it.isHidden }
        .map { group ->
            val topic = group.topic ?: group.cards.firstOrNull()?.cardType?.topic
            AddGroup(AddHeading.Part(group.name, topic), group.cards.filter { it.leftOut == null }.map(row))
        }.filter { it.rows.isNotEmpty() }
}

// A section of the user's own on Home: every shown room's cards, each ticked while the section holds it.
private fun AddList.own(id: GroupId): List<AddGroup> {
    val held = layout.sections.find { it.section == Section.Own(id) }?.cards.orEmpty().map { it.key }.toSet()
    val isIn = { card: CardLayout? -> card != null && card.key in held }
    if (isSearching) {
        val found = found(isOn = isIn)
        return listOf(found.copy(rows = found.rows.filter { it.item is AddItem.Card })).filter { it.rows.isNotEmpty() }
    }
    return layout.shownRooms().map { room ->
        val rows = room.shownCards().map { AddRow(AddItem.Card(it.key), name = nameOf(it), isOn = isIn(it)) }
        AddGroup(AddHeading.Named(nameOf(room)), rows)
    }.filter { it.rows.isNotEmpty() }
}

// Home's rooms, each ticked while Home shows it, with the way to a new one.
private fun AddList.homeRooms(): List<AddGroup> {
    val rows =
        layout.editableRooms().map { room ->
            AddRow(
                item = AddItem.Room(room.id),
                name = nameOf(room),
                isOn = !room.isHidden && room.id !in layout.removedRooms,
            )
        }
    return listOf(AddGroup(AddHeading.Rooms, rows))
}

// Lights: what was taken out of it last, then every light by room, in Lights' order, each ticked while Lights shows
// it. A search finds among them.
private fun AddList.lights(): List<AddGroup> {
    val hidden = layout.lights.hidden
    val place = layout.lights.order.withIndex().associate { (index, key) -> key to index }
    val rooms = layout.shownRooms().sortedBy { place[LayoutKey.Room(it.id)] ?: Int.MAX_VALUE }
    val row = { card: CardLayout, detail: String? ->
        AddRow(AddItem.Card(card.key), name = nameOf(card), isOn = LayoutKey.Card(card.key) !in hidden, detail = detail)
    }
    val lights = rooms.associateWith { room -> room.shownCards().filter { it.cardType == CardType.Light } }
    if (isSearching) {
        val found = lights.values.flatten().filter { matches(nameOf(it), roomOf(it)) }.map { row(it, roomOf(it)) }
        return listOf(AddGroup(AddHeading.Matches, found)).filter { it.rows.isNotEmpty() }
    }
    val all = lights.values.flatten().associateBy { LayoutKey.Card(it.key) as LayoutKey }
    val takenOff = hidden.toList().takeLast(RECENT).reversed().mapNotNull(all::get).map { row(it, roomOf(it)) }
    val byRoom = lights.map { (room, cards) -> AddGroup(AddHeading.Named(nameOf(room)), cards.map { row(it, null) }) }
    return (listOf(AddGroup(AddHeading.Recent, takenOff)) + byRoom).filter { it.rows.isNotEmpty() }
}

// Music: its speakers, those it lists and then those taken out of it, each with its room.
private fun AddList.speakers(): List<AddGroup> {
    val music = musicUiState(players(state), layout.music)
    val rows =
        (music.speakers + music.removed).map { speaker ->
            AddRow(
                item = AddItem.Player(speaker.id),
                name = speaker.name,
                isOn = speaker in music.speakers,
                detail = speaker.room,
            )
        }
    return listOf(AddGroup(AddHeading.Speakers, rows)).filter { it.rows.isNotEmpty() }
}

// The remote: the TVs, then each TV's sources, under the TV's name once more than one TV has any.
private fun AddList.remote(): List<AddGroup> {
    val hidden = layout.remote.hidden
    val tvs = players(state).filter { it.isTv }
    val withSources = tvs.filter { it.capabilities.canSelectSource && it.media?.sources.orEmpty().isNotEmpty() }
    val tvRows =
        tvs.map { tv ->
            AddRow(AddItem.Player(tv.id), name = tv.name, isOn = LayoutKey.Player(tv.id) !in hidden, detail = tv.room)
        }
    val sources =
        withSources.map { tv ->
            AddGroup(
                heading = AddHeading.Sources(tv.name.takeIf { withSources.size > 1 }),
                rows =
                tv.media?.sources.orEmpty().map { source ->
                    val isOn = LayoutKey.Source(tv.id, source) !in hidden
                    AddRow(AddItem.Source(tv.id, source), name = source, isOn = isOn)
                },
            )
        }
    return (listOf(AddGroup(AddHeading.Tvs, tvRows)) + sources).filter { it.rows.isNotEmpty() }
}

// The bottom menu: the pages a tab can lead to, then the rooms, each ticked while the menu has its tab. Home stays,
// and while the menu is full the places it does not have rest.
private fun AddList.menu(): List<AddGroup> {
    val tabs = state.tabs
    val isFull = tabs.size >= MOST_TABS
    val row = { place: ShownTab ->
        val inMenu = tabs.find { it.key == place.key }
        AddRow(
            item = AddItem.Tab(inMenu ?: place),
            name = place.name.orEmpty(),
            isOn = inMenu != null,
            isEnabled = if (inMenu != null) place.tab != Tab.Home else !isFull,
        )
    }
    val pages = choosablePlaces.map { row(ShownTab(it)) }
    val rooms =
        layout.shownRooms().mapNotNull { room ->
            room.name?.let { row(ShownTab(tab = Tab.Room, room = room.id.value, name = it)) }
        }
    return listOf(AddGroup(AddHeading.Pages, pages), AddGroup(AddHeading.Rooms, rooms)).filter { it.rows.isNotEmpty() }
}

// How many of what was taken off a page last lead its list.
private const val RECENT = 4
