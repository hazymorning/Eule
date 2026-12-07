package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.card.cardGlyph
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.card.ownGlyph
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.editableRooms
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardLayout

/**
 * A card as its edit sheet shows it: the name shown and the automatic one, the glyph it wears and its own, whether it
 * is among the favourites, and the rooms it can move to.
 */
internal data class CardEditUiState(
    val card: CardLayout,
    val name: String,
    val automaticName: String,
    val glyph: Glyph,
    val ownGlyph: Glyph,
    val isFavourite: Boolean,
    val rooms: List<Room>,
) {
    /** A room the card can move to; [name] is null for More. */
    data class Room(val id: RoomId, val name: String?)
}

internal fun cardEditUiState(state: AppState, key: CardKey): CardEditUiState? {
    val home = state.home
    val layout = state.layout
    val card = layout?.run { statusCards.find { it.key == key } }
    if (home == null || layout == null || card == null) return null
    val control = home.controls[card.mainControl]?.name.orEmpty()
    val shown = cardUiState(card, home, roomName = null)
    return CardEditUiState(
        card = card,
        name = card.name ?: control,
        automaticName = card.generatedName ?: control,
        glyph = cardGlyph(shown),
        ownGlyph = ownGlyph(shown),
        isFavourite = layout.favourites.any { it.key == key },
        rooms = layout.editableRooms().map { CardEditUiState.Room(id = it.id, name = it.name) },
    )
}
