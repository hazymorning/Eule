package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.editableRooms
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.sheet.EditPlace

/**
 * A card as its edit sheet shows it: the name shown and the automatic one, its place among the favourites, and whether
 * it shows where it was tapped ([isShownHere]).
 */
data class CardEditUiState(
    val card: CardLayout,
    val name: String,
    val automaticName: String,
    val isFavourite: Boolean,
    val isShownHere: Boolean,
    val rooms: List<Room>,
) {
    /** A room the card can move to; [name] is null for More. */
    data class Room(val id: RoomId, val name: String?)
}

fun cardEditUiState(state: AppState, key: CardKey, place: EditPlace): CardEditUiState? {
    val home = state.home
    val layout = state.layout
    val card = layout?.run { statusCards.find { it.key == key } }
    if (home == null || layout == null || card == null) return null
    val control = home.controls[card.mainControl]?.name.orEmpty()
    val isFavourite = layout.favourites.any { it.key == key }
    val player = LayoutKey.Player(card.mainControl)
    return CardEditUiState(
        card = card,
        name = card.name ?: control,
        automaticName = card.generatedName ?: control,
        isFavourite = isFavourite,
        isShownHere =
        when (place) {
            EditPlace.Favourites -> isFavourite
            EditPlace.Room -> !card.isHidden
            EditPlace.Lights -> LayoutKey.Card(key) !in layout.lights.hidden
            EditPlace.Music -> player !in layout.music.hidden
            EditPlace.Remote -> player !in layout.remote.hidden
        },
        rooms = layout.editableRooms().map { CardEditUiState.Room(id = it.id, name = it.name) },
    )
}
