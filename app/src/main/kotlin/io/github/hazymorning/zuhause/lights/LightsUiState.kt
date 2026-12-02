package io.github.hazymorning.zuhause.lights

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.home.roomSummaries
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms

/** Lights: every light card by room. */
data class LightsUiState(val rooms: List<LightsRoom>) {
    val lights: List<CardUiState> get() = rooms.flatMap { it.cards }
    val lightsOn: List<CardUiState> get() = lights.filter { it.isOn }
}

fun lightsUiState(state: AppState): LightsUiState {
    val home = state.home
    val layout = state.layout
    if (home == null || layout == null) return LightsUiState(emptyList())
    val rooms = layout.shownRooms()
    val summaries = state.roomSummaries(rooms, home)
    return LightsUiState(
        rooms.zip(summaries).mapNotNull { (room, summary) ->
            val cards = room.shownCards().filter { it.cardType == CardType.Light }
            LightsRoom(summary, cards.map { cardUiState(it, home, roomName = null) }).takeIf { cards.isNotEmpty() }
        },
    )
}

val CardUiState.isOn: Boolean get() = (state as? ControlState.Light)?.isOn == true
