package io.github.hazymorning.zuhause.card

import io.github.hazymorning.zuhause.haclient.Capabilities
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.design.component.CardSize as DesignCardSize

/**
 * One card as Home's favourites and a room show it (architecture decision 5.3.5): the state of its main control, or
 * the expectation of a command under way, and whether a command on it is pending or failed. [subjects] are what a
 * command from it counts as a use of: the card and its room.
 */
data class CardUiState(
    val key: CardKey,
    val type: CardType,
    val kind: ControlKind?,
    val name: String,
    val size: DesignCardSize,
    val controls: List<ControlId>,
    val state: ControlState,
    val unit: String?,
    val capabilities: Capabilities,
    val isPending: Boolean,
    val isError: Boolean,
    val roomName: String?,
    val subjects: List<LayoutKey>,
)

/** [card] in [home]; [roomName] is shown on Home, where a card's room is not otherwise clear. */
fun cardUiState(card: CardLayout, home: Home, size: DesignCardSize, roomName: String?): CardUiState {
    val main = home.controls[card.mainControl]
    return CardUiState(
        key = card.key,
        type = card.cardType,
        kind = main?.kind,
        name = card.name ?: main?.name.orEmpty(),
        size = size,
        controls = card.controls,
        state = home.states[card.mainControl] ?: ControlState.Unknown,
        unit = main?.unit,
        capabilities = main?.capabilities ?: Capabilities(),
        isPending = card.controls.any { it in home.pending },
        isError = card.controls.any { it in home.errors },
        roomName = roomName,
        subjects = listOfNotNull(LayoutKey.Card(card.key), card.room?.let(LayoutKey::Room)),
    )
}
