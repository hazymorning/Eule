package io.github.hazymorning.zuhause.lights

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.home.roomSummaries
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.layout.LayoutKey

/**
 * Lights: every light card by room, each naming its room, the rooms in Lights' own order. A room whose lights were all
 * taken out of Lights stays among the [rooms] for edit mode; [shownRooms] are those with a light to show.
 */
data class LightsUiState(val rooms: List<LightsRoom>) {
    val shownRooms: List<LightsRoom> get() = rooms.filter { it.cards.isNotEmpty() }
    val lights: List<CardUiState> get() = rooms.flatMap { it.cards }
    val lightsOn: List<CardUiState> get() = lights.filter { it.isOn }

    /** The lights taken out of Lights, by room. */
    val removed: List<CardUiState> get() = rooms.flatMap { it.removed }
}

fun lightsUiState(state: AppState): LightsUiState {
    val home = state.home
    val layout = state.layout
    if (home == null || layout == null) return LightsUiState(emptyList())
    val place =
        layout.lights.order
            .withIndex()
            .associate { (index, key) -> key to index }
    val rooms = layout.shownRooms().sortedBy { place[LayoutKey.Room(it.id)] ?: Int.MAX_VALUE }
    val summaries = state.roomSummaries(rooms, home)
    return LightsUiState(
        rooms.zip(summaries).mapNotNull { (room, summary) ->
            val lights = room.shownCards().filter { it.cardType == CardType.Light }
            val (removed, cards) = lights.partition { LayoutKey.Card(it.key) in layout.lights.hidden }
            LightsRoom(
                summary = summary,
                cards = cards.map { cardUiState(it, home, roomName = room.name) },
                removed = removed.map { cardUiState(it, home, roomName = room.name) },
            ).takeIf { lights.isNotEmpty() }
        },
    )
}

val CardUiState.isOn: Boolean get() = (state as? ControlState.Light)?.isOn == true
