package io.github.hazymorning.zuhause.sheet

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.areControlsDisabled
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.design.component.StatusPart
import io.github.hazymorning.zuhause.home.StatusKind
import io.github.hazymorning.zuhause.home.kind
import io.github.hazymorning.zuhause.home.statusCards
import io.github.hazymorning.zuhause.home.statusParts
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.design.component.CardSize as DesignCardSize

/**
 * What a status sheet shows (components 7.11): its parts and, per room in room order, the room's name (null for More)
 * and the concerned cards.
 */
data class StatusSheetUiState(
    val parts: List<StatusPart>,
    val rooms: List<Pair<String?, List<CardUiState>>>,
    val isDisabled: Boolean,
)

/** The status sheet of [kinds]; null when none of them is left to show. */
fun statusSheetUiState(state: AppState, kinds: List<StatusKind>): StatusSheetUiState? {
    val home = state.home
    val layout = state.layout
    if (home == null || layout == null) return null
    val parts = statusParts(layout.statusCards, home).filter { it.kind in kinds }
    val cards = statusCards(layout.statusCards, home, kinds).groupBy { it.room }
    val small = DesignCardSize.Small
    val shown = { card: CardLayout -> cardUiState(card = card, home = home, size = small, roomName = null) }
    val rooms = layout.rooms.mapNotNull { room -> cards[room.id]?.let { room.name to it.map(shown) } }
    return if (parts.isEmpty()) {
        null
    } else {
        StatusSheetUiState(
            parts = parts,
            rooms = rooms,
            isDisabled = state.areControlsDisabled,
        )
    }
}
