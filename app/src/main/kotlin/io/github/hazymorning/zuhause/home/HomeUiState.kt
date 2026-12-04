package io.github.hazymorning.zuhause.home

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.design.theme.RoomTone
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.RoomLayout
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.roomSummary
import io.github.hazymorning.zuhause.room.roomTones

/**
 * Home: the briefing, the favourites and the rooms, the hidden ones among them; edit mode lists those and the
 * [removedFavourites], each with the room it is in, last. [isRoomGrid] shows all rooms as a grid. The [weather]
 * outside, where the home has one, [isWeatherUnavailable] while its control is out of reach.
 */
data class HomeUiState(
    val name: String,
    val briefing: Briefing,
    val favourites: List<CardUiState>,
    val rooms: List<RoomSummary>,
    val removedFavourites: List<CardUiState> = emptyList(),
    val isRoomGrid: Boolean = false,
    val weather: Weather? = null,
    val isWeatherUnavailable: Boolean = false,
)

fun homeUiState(state: AppState): HomeUiState {
    val home = state.home
    val layout = state.layout
    if (home == null || layout == null) {
        return HomeUiState(
            name = home?.name.orEmpty(),
            briefing = Briefing(),
            favourites = emptyList(),
            rooms = emptyList(),
            isRoomGrid = state.changes.isRoomGrid,
        )
    }
    val roomNames = layout.shownRooms().associate { it.id to it.name }
    val allNames = layout.rooms.associate { it.id to it.name }
    return HomeUiState(
        name = home.name,
        briefing = briefing(layout, home),
        favourites = layout.favourites.map { cardUiState(it, home, roomName = it.room?.let(roomNames::get)) },
        rooms = state.roomSummaries(layout.editableRooms(), home),
        removedFavourites =
        layout.removedFavourites.map { cardUiState(it, home, roomName = it.room?.let(allNames::get)) },
        isRoomGrid = state.changes.isRoomGrid,
        weather = home.weather,
        isWeatherUnavailable = home.weather?.let { home.states[it.control] == ControlState.Unavailable } == true,
    )
}

/**
 * The home's temperature: the median of the shown rooms' temperatures, the warmth of the typical room, which a garden
 * or a balcony among the rooms does not pull down as it would a mean; null when no room measures one.
 */
fun insideTemperature(rooms: List<RoomSummary>): Double? {
    val sorted = rooms.filter { !it.isHidden }.mapNotNull { it.temperature }.sorted()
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

/** The summaries of [rooms], each with its tone and the picture the user chose for it. */
fun AppState.roomSummaries(rooms: List<RoomLayout>, home: Home): List<RoomSummary> {
    val tones = roomTones(home.rooms, changes)
    val own = ownPictures()
    return rooms.map { room ->
        roomSummary(room = room, home = home, tone = tones[room.id] ?: RoomTone.Stone, ownPicture = own[room.id])
    }
}

/** The picture the user chose for each room that has one: the latest the changes name. */
fun AppState.ownPictures(): Map<RoomId, String> =
    changes.changes
        .filterIsInstance<LayoutChange.SetBackdrop>()
        .mapNotNull { change -> change.room?.let { it to change.image } }
        .toMap()
        .filterValues { it.isNotEmpty() }

private fun briefing(layout: HomeLayout, home: Home): Briefing = briefingParts(layout.statusCards, home)
