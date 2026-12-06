package io.github.hazymorning.zuhause.home

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.GroupLayout
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.RoomLayout
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.layout.formOf
import io.github.hazymorning.zuhause.layout.generatedForm
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.roomSummary

/**
 * Home: the favourites and the rooms it shows, and its [sections] in their order, those left out of it not among them:
 * its rooms, its favourites, its weather and the sections of the user's own. Its cards have the size they have on
 * Home. The [weather] outside, where the home has one, [isWeatherUnavailable] while its control is out of reach. While
 * the home or its layout is not there yet ([isLoading]), Home keeps their places.
 */
data class HomeUiState(
    val name: String,
    val favourites: List<CardUiState>,
    val rooms: List<RoomSummary>,
    val sections: List<HomeBlock> = emptyList(),
    val weather: Weather? = null,
    val isWeatherUnavailable: Boolean = false,
    val isLoading: Boolean = false,
)

/**
 * One of Home's sections as it shows: its rooms, its favourites, its weather or one of the user's own, which holds
 * [cards]. It is headed by the user's [name] for it, or the one it was made with, else by what it is, and shows what
 * it holds in its [form].
 */
data class HomeBlock(
    val section: Section,
    val name: String? = null,
    val form: SectionForm = section.generatedForm,
    val cards: List<CardUiState> = emptyList(),
)

fun homeUiState(state: AppState): HomeUiState {
    val home = state.home
    val layout = state.layout
    if (home == null || layout == null) {
        return HomeUiState(
            name = home?.name.orEmpty(),
            favourites = emptyList(),
            rooms = emptyList(),
            isLoading = true,
        )
    }
    val roomNames = layout.shownRooms().associate { it.id to it.name }
    // A card on Home in the size it has there.
    val homeCard = { card: CardLayout ->
        cardUiState(card, home, roomName = card.room?.let(roomNames::get)).copy(size = card.homeSize)
    }
    return HomeUiState(
        name = home.name,
        favourites = layout.favourites.map(homeCard),
        rooms = state.roomSummaries(layout.homeRooms(), home),
        sections =
        layout.sections.filter { it.isShown }.map { shown ->
            HomeBlock(
                section = shown.section,
                name = shown.name,
                form = layout.formOf(shown.section),
                cards = shown.cards.map(homeCard),
            )
        },
        weather = home.weather,
        isWeatherUnavailable = home.weather?.let { home.states[it.control] == ControlState.Unavailable } == true,
    )
}

/**
 * What the shown rooms measure as one [reading] for the home, such as its temperature: their median, the reading of
 * the typical room, which a garden or a balcony among the rooms does not pull away as it would a mean; null when no
 * room measures any.
 */
fun inside(rooms: List<RoomSummary>, reading: (RoomSummary) -> Double?): Double? {
    val sorted = rooms.mapNotNull(reading).sorted()
    if (sorted.isEmpty()) return null
    val middle = sorted.size / 2
    return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2
}

/** The rooms Home shows: those the app shows that were not taken off Home alone. */
fun HomeLayout.homeRooms(): List<RoomLayout> = shownRooms().filter { it.id !in removedRooms }

/** The rooms the app shows, on Lights, in search and as tabs: not hidden, and More only while it holds a shown card. */
fun HomeLayout.shownRooms(): List<RoomLayout> = editableRooms().filter { !it.isHidden }

/** The rooms there are to show: the hidden ones too, which the list behind edit mode's Add brings back. */
fun HomeLayout.editableRooms(): List<RoomLayout> =
    rooms.filter { room -> room.id != RoomId.More || room.shownCards().isNotEmpty() }

/** The sections of a room's page: its groups that were not taken off the page alone. */
fun RoomLayout.pageGroups(): List<GroupLayout> = groups.filter { !it.isHidden && it.id !in removedGroups }

/**
 * The cards a room's page shows: those the room shows, in the sections of its page, that were not taken off it alone.
 */
fun RoomLayout.pageCards(): List<CardLayout> {
    val inSections = pageGroups().flatMap { group -> group.cards.map { it.key } }.toSet()
    return shownCards().filter { it.key in inSections && it.key !in removed }
}

/** The cards a room shows, on Lights and in search as on its page: neither hidden nor left out. */
fun RoomLayout.shownCards(): List<CardLayout> = editableCards().filter { !it.isHidden }

/** The cards a room has to show: the hidden ones too, which the list behind Add brings back; never those left out. */
fun RoomLayout.editableCards(): List<CardLayout> =
    groups.filter { !it.isHidden }.flatMap { group -> group.cards.filter { it.leftOut == null } }

/** The summaries of [rooms], each with the picture the user chose for it. */
fun AppState.roomSummaries(rooms: List<RoomLayout>, home: Home): List<RoomSummary> {
    val own = ownPictures()
    return rooms.map { room ->
        roomSummary(room = room, home = home, ownPicture = own[room.id])
    }
}

/** The picture the user chose for each room that has one: the latest the changes name. */
fun AppState.ownPictures(): Map<RoomId, String> =
    changes.changes
        .filterIsInstance<LayoutChange.SetBackdrop>()
        .mapNotNull { change -> change.room?.let { it to change.image } }
        .toMap()
        .filterValues { it.isNotEmpty() }
