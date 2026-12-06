package io.github.hazymorning.zuhause.card

import io.github.hazymorning.zuhause.haclient.Capabilities
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.CommandError
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.changedAt
import io.github.hazymorning.zuhause.haclient.lastRun
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.layout.LayoutKey
import java.time.Instant

/**
 * One card as Home, a room, Lights and Favourites show it: the state of its main control, or the expectation of a
 * command under way, and whether a command on it is pending or why it failed. [subjects] are what a command from it
 * counts as a use of: the card and its room. [size] is as the layout has it, and so is [icon], the name of the glyph
 * the user chose for it in place of its own; null without one. [changedAt] is when the main control's state last
 * changed, such as when a light went on; null where the home has not told it. [lastRun] is when a scene or a script
 * last ran; null before its first run.
 */
data class CardUiState(
    val key: CardKey,
    val main: ControlId,
    val type: CardType,
    val kind: ControlKind?,
    val name: String,
    val controls: List<ControlId>,
    val state: ControlState,
    val unit: String?,
    val capabilities: Capabilities,
    val isPending: Boolean,
    val error: CommandError?,
    val roomName: String?,
    val subjects: List<LayoutKey>,
    val size: CardSize = CardSize.Small,
    val icon: String? = null,
    val changedAt: Instant? = null,
    val lastRun: Instant? = null,
) {
    val isError: Boolean get() = error != null
}

/** [card] in [home]; [roomName] is shown where a card's room is not otherwise clear. */
fun cardUiState(card: CardLayout, home: Home, roomName: String?): CardUiState {
    val main = home.controls[card.mainControl]
    return CardUiState(
        key = card.key,
        main = card.mainControl,
        type = card.cardType,
        kind = main?.kind,
        name = card.name ?: main?.name.orEmpty(),
        controls = card.controls,
        state = home.states[card.mainControl] ?: ControlState.Unknown,
        unit = main?.unit,
        capabilities = main?.capabilities ?: Capabilities(),
        isPending = card.controls.any { it in home.pending },
        error = card.controls.firstNotNullOfOrNull { home.errors[it] },
        roomName = roomName,
        subjects = listOfNotNull(LayoutKey.Card(card.key), card.room?.let(LayoutKey::Room)),
        size = card.size,
        icon = card.icon,
        changedAt = home.changedAt(card.mainControl),
        lastRun = home.lastRun(card.mainControl),
    )
}

/** Whether [this] lies across the row of a grid, as a card larger than a tile does on the page it is sized for. */
val CardUiState.isWide: Boolean get() = size != CardSize.Small
