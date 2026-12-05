package io.github.hazymorning.zuhause.home

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.layout.CardLayout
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
 * Home: the favourites and the rooms it shows. The rooms and the favourites each lie in the form edit mode gave them
 * ([roomsForm], [favouritesForm]): a grid, or a row that scrolls sideways. The [weather] outside, where the home has
 * one, [isWeatherUnavailable] while its control is out of reach. While the home or its layout is not there yet
 * ([isLoading]), Home keeps their places.
 */
data class HomeUiState(
    val name: String,
    val favourites: List<CardUiState>,
    val rooms: List<RoomSummary>,
    val roomsForm: SectionForm = Section.Rooms.generatedForm,
    val favouritesForm: SectionForm = Section.Favourites.generatedForm,
    val weather: Weather? = null,
    val isWeatherUnavailable: Boolean = false,
    val isLoading: Boolean = false,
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
    return HomeUiState(
        name = home.name,
        favourites = layout.favourites.map { cardUiState(it, home, roomName = it.room?.let(roomNames::get)) },
        rooms = state.roomSummaries(layout.homeRooms(), home),
        roomsForm = layout.formOf(Section.Rooms),
        favouritesForm = layout.formOf(Section.Favourites),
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

/** The cards a room's page shows: those the room shows that were not taken off its page alone. */
fun RoomLayout.pageCards(): List<CardLayout> = shownCards().filter { it.key !in removed }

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
