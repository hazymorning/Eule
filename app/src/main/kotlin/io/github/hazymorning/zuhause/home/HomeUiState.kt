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
 * Home: the favourites and the rooms, the hidden ones among them; edit mode lists those and the [removedFavourites],
 * each with the room it is in, last. The rooms and the favourites each lie in the form edit mode gave them
 * ([roomsForm], [favouritesForm]): a grid, or a row that scrolls sideways. The [weather] outside, where the home has
 * one, [isWeatherUnavailable] while its control is out of reach. While the home or its layout is not there yet
 * ([isLoading]), Home keeps their places.
 */
data class HomeUiState(
    val name: String,
    val favourites: List<CardUiState>,
    val rooms: List<RoomSummary>,
    val removedFavourites: List<CardUiState> = emptyList(),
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
    val allNames = layout.rooms.associate { it.id to it.name }
    return HomeUiState(
        name = home.name,
        favourites = layout.favourites.map { cardUiState(it, home, roomName = it.room?.let(roomNames::get)) },
        rooms = state.roomSummaries(layout.editableRooms(), home),
        removedFavourites =
        layout.removedFavourites.map { cardUiState(it, home, roomName = it.room?.let(allNames::get)) },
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
    val sorted = rooms.filter { !it.isHidden }.mapNotNull(reading).sorted()
    if (sorted.isEmpty()) return null
    val middle = sorted.size / 2
    return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2
}

/** The rooms Home, the room grid and Lights show: not hidden, and More only while it holds a shown card. */
fun HomeLayout.shownRooms(): List<RoomLayout> = editableRooms().filter { !it.isHidden }

/** The rooms edit mode shows: the hidden ones too, under Removed, so that they can be shown again. */
fun HomeLayout.editableRooms(): List<RoomLayout> =
    rooms.filter { room -> room.id != RoomId.More || room.shownCards().isNotEmpty() }

/** The cards a room shows: neither hidden nor left out. */
fun RoomLayout.shownCards(): List<CardLayout> = editableCards().filter { !it.isHidden }

/** The cards a room shows in edit mode: the hidden ones too, faintly; never those left out. */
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
