package io.github.hazymorning.zuhause.home

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.areControlsDisabled
import io.github.hazymorning.zuhause.backdrop.BackdropUiState
import io.github.hazymorning.zuhause.backdrop.backdropUiState
import io.github.hazymorning.zuhause.backdrop.generatedRoomSeeds
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.connectionNotice
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.ConnectionNotice
import io.github.hazymorning.zuhause.design.component.StatusPart
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.RoomLayout
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.roomSummary
import java.time.LocalDate
import java.time.ZoneId

/** Home (screens 1): the notice or greeting, the status line, the favourites, the weather and the room row. */
data class HomeUiState(
    val notice: ConnectionNotice?,
    val statusParts: List<StatusPart>,
    val favourites: List<CardUiState>,
    val weather: WeatherUiState?,
    val rooms: List<RoomSummary>,
    val isDisabled: Boolean,
    val backdrop: BackdropUiState,
) {
    /** Home Assistant has nothing this app shows (screens 11.3). */
    val isEmpty: Boolean get() = favourites.isEmpty() && rooms.isEmpty() && weather == null
}

fun homeUiState(state: AppState): HomeUiState {
    val home = state.home
    val layout = state.layout
    val seeds = generatedRoomSeeds(home?.rooms.orEmpty(), state.changes)
    val rooms = layout?.shownRooms().orEmpty()
    val roomNames = rooms.associate { it.id to it.name }
    val zone = ZoneId.systemDefault()
    return HomeUiState(
        notice = state.connectionNotice(),
        statusParts = if (home != null && layout != null) statusParts(layout.statusCards, home) else emptyList(),
        favourites =
        if (home != null && layout != null) favourites(layout, home, roomNames) else emptyList(),
        weather = home?.let { weatherUiState(it, LocalDate.now(zone), zone) }?.takeIf { layout?.weather != null },
        rooms =
        if (home == null) {
            emptyList()
        } else {
            rooms.map { roomSummary(it, home, state.backdropUiState(it.id, seeds)) }
        },
        isDisabled = state.areControlsDisabled,
        backdrop = state.backdropUiState(room = null, seeds = seeds),
    )
}

/** The rooms Home and All rooms show: not hidden, and More only while it holds a shown card. */
fun HomeLayout.shownRooms(): List<RoomLayout> =
    rooms.filter { room -> !room.isHidden && (room.id != RoomId.More || room.shownCards().isNotEmpty()) }

/** The cards a room shows outside edit mode: neither hidden nor left out. */
fun RoomLayout.shownCards(): List<CardLayout> =
    groups.filter { !it.isHidden }.flatMap { group -> group.cards.filter { !it.isHidden && it.leftOut == null } }

// Favourites show Small, whatever size they have in their room, with their room's name.
private fun favourites(layout: HomeLayout, home: Home, roomNames: Map<RoomId, String?>): List<CardUiState> =
    layout.favourites.map { card ->
        cardUiState(card = card, home = home, size = CardSize.Small, roomName = card.room?.let(roomNames::get))
    }
