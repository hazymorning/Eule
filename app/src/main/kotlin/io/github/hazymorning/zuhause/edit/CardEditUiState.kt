package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.editableRooms
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardLayout

/** A card as its edit sheet shows it: the name shown and the automatic one, its place among the favourites. */
data class CardEditUiState(
    val card: CardLayout,
    val name: String,
    val automaticName: String,
    val isFavourite: Boolean,
    val rooms: List<Room>,
) {
    /** A room the card can move to; [name] is null for More. */
    data class Room(val id: RoomId, val name: String?)
}

fun cardEditUiState(state: AppState, key: CardKey): CardEditUiState? {
    val home = state.home
    val layout = state.layout
    val card = layout?.run { statusCards.find { it.key == key } }
    if (home == null || layout == null || card == null) return null
    val control = home.controls[card.mainControl]?.name.orEmpty()
    return CardEditUiState(
        card = card,
        name = card.name ?: control,
        automaticName = card.generatedName ?: control,
        isFavourite = layout.favourites.any { it.key == key },
        rooms = layout.editableRooms().map { CardEditUiState.Room(id = it.id, name = it.name) },
    )
}
