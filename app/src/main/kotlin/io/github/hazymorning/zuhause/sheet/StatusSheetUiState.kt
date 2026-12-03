package io.github.hazymorning.zuhause.sheet

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.home.StatusKind
import io.github.hazymorning.zuhause.home.statusCards

/**
 * The house at a glance: per kind that applies, warnings first, the cards concerned, a name that repeats carrying its
 * room; then the [weather] outside, where the home has one, which [isWeatherUnavailable] while its control is out of
 * reach.
 */
data class StatusSheetUiState(
    val homeName: String,
    val sections: List<Pair<StatusKind, List<CardUiState>>>,
    val weather: Weather? = null,
    val isWeatherUnavailable: Boolean = false,
)

fun statusSheetUiState(state: AppState): StatusSheetUiState? {
    val home = state.home
    val layout = state.layout
    if (home == null || layout == null) return null
    val roomNames = layout.rooms.associate { it.id to it.name }
    val sections =
        StatusKind.entries.mapNotNull { kind ->
            statusCards(layout.statusCards, home, listOf(kind))
                .takeIf { it.isNotEmpty() }
                ?.let { cards -> kind to cards.map { cardUiState(it, home, roomName = roomNames[it.room]) } }
        }
    val repeated =
        sections
            .flatMap { it.second }
            .groupBy { it.name }
            .filterValues { it.size > 1 }
            .keys
    val named =
        sections.map { (kind, cards) ->
            kind to cards.map { card -> if (card.name in repeated) card.copy(name = card.roomQualifiedName) else card }
        }
    val weather = home.weather
    return StatusSheetUiState(
        homeName = home.name,
        sections = named,
        weather = weather,
        isWeatherUnavailable = weather != null && home.states[weather.control] == ControlState.Unavailable,
    )
}

// "Ceiling · Living Room": a name that more than one card of the sheet has, told apart by the room.
private val CardUiState.roomQualifiedName: String
    get() = listOfNotNull(name, roomName).joinToString(Formats.SEPARATOR)
