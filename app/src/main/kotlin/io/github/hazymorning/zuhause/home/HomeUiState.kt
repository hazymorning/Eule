package io.github.hazymorning.zuhause.home

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.backdrop.backdropUiState
import io.github.hazymorning.zuhause.backdrop.generatedRoomSeeds
import io.github.hazymorning.zuhause.backdrop.roomTones
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.design.component.StatusPart
import io.github.hazymorning.zuhause.design.theme.RoomTone
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.haclient.nextEvent
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.RoomLayout
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.roomSummary
import java.time.Instant
import java.time.ZoneId

/** Home: the briefing, today's weather, the favourites and the rooms. */
data class HomeUiState(
    val briefing: Briefing,
    val weather: WeatherUiState?,
    val favourites: List<CardUiState>,
    val rooms: List<RoomSummary>,
)

fun homeUiState(state: AppState): HomeUiState {
    val home = state.home
    val layout = state.layout
    if (home == null || layout == null) {
        return HomeUiState(briefing = Briefing(), weather = null, favourites = emptyList(), rooms = emptyList())
    }
    val rooms = layout.shownRooms()
    val roomNames = rooms.associate { it.id to it.name }
    return HomeUiState(
        briefing = briefing(layout, home),
        weather = weatherUiState(home).takeIf { layout.weather != null },
        favourites = layout.favourites.map { cardUiState(it, home, roomName = it.room?.let(roomNames::get)) },
        rooms = state.roomSummaries(rooms, home),
    )
}

/** The rooms Home, the room grid and Lights show: not hidden, and More only while it holds a shown card. */
fun HomeLayout.shownRooms(): List<RoomLayout> =
    rooms.filter { room -> !room.isHidden && (room.id != RoomId.More || room.shownCards().isNotEmpty()) }

/** The cards a room shows: neither hidden nor left out. */
fun RoomLayout.shownCards(): List<CardLayout> =
    groups.filter { !it.isHidden }.flatMap { group -> group.cards.filter { !it.isHidden && it.leftOut == null } }

/** The summaries of [rooms], each with its picture's record and its tone. */
fun AppState.roomSummaries(rooms: List<RoomLayout>, home: Home): List<RoomSummary> {
    val seeds = generatedRoomSeeds(home.rooms, changes)
    val tones = roomTones(home.rooms, changes)
    return rooms.map { room ->
        roomSummary(
            room = room,
            home = home,
            backdrop = backdropUiState(room.id, seeds),
            tone = tones[room.id] ?: RoomTone.WarmSand,
        )
    }
}

private fun briefing(layout: HomeLayout, home: Home): Briefing {
    val parts = statusParts(layout.statusCards, home)
    val open = parts.filterIsInstance<StatusPart.Open>().firstOrNull()
    return Briefing(
        event = home.nextEvent(Instant.now(), ZoneId.systemDefault()),
        openDoors = open?.doors.orEmpty(),
        openWindows = open?.windows.orEmpty(),
        lightsOn = parts.filterIsInstance<StatusPart.LightsOn>().firstOrNull()?.count ?: 0,
        hasLights = layout.statusCards.any { it.cardType == CardType.Light },
    )
}
