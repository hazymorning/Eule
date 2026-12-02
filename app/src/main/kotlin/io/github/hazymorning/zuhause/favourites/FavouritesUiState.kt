package io.github.hazymorning.zuhause.favourites

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms

/**
 * Favourites: the favourites, pinned ones included, then the scenes and scripts that are not among them; edit mode
 * lists the cards taken out of the favourites last, each with the room it is in.
 */
data class FavouritesUiState(
    val favourites: List<CardUiState>,
    val scenes: List<CardUiState>,
    val removed: List<CardUiState> = emptyList(),
)

fun favouritesUiState(state: AppState): FavouritesUiState {
    val home = state.home
    val layout = state.layout
    if (home == null || layout == null) return FavouritesUiState(emptyList(), emptyList())
    val rooms = layout.shownRooms()
    val roomNames = rooms.associate { it.id to it.name }
    val allNames = layout.rooms.associate { it.id to it.name }
    val favourites = layout.favourites.map { cardUiState(it, home, roomName = it.room?.let(roomNames::get)) }
    val keys = favourites.map { it.key }.toSet()
    val scenes =
        rooms.flatMap { room ->
            room
                .shownCards()
                .filter { it.cardType == CardType.Scene && it.key !in keys }
                .map { cardUiState(it, home, roomName = room.name) }
        }
    val removed = layout.removedFavourites.map { cardUiState(it, home, roomName = it.room?.let(allNames::get)) }
    return FavouritesUiState(favourites = favourites, scenes = scenes, removed = removed)
}
