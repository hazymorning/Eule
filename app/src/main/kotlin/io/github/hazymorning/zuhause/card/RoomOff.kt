package io.github.hazymorning.zuhause.card

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.MediaPhase

/**
 * What a room's power button turns off: its [lights] that are on, each with its brightness where it has one, and its
 * [players] that are on; [isPending] while one of them waits for the home. [isActive] while a light is on or a player
 * plays; a player that is only switched on, idle, leaves the room at rest.
 */
data class RoomOff(
    val lights: Map<ControlId, Int?>,
    val players: List<PlayerOff>,
    val isPending: Boolean,
    val isActive: Boolean,
)

/** How a player goes off ([off]) and how it comes back ([back]): switched off and on, or paused and played on. */
data class PlayerOff(val off: Command, val back: Command)

/**
 * What turns off the room whose shown cards are [cards]: the lights that are on, the players that can be switched
 * off while they are on, and the others while they play, paused; null while nothing is on. Outlets and other switches
 * stay as they are, as one of them may keep a fridge or the router running.
 */
fun roomOff(cards: List<CardUiState>): RoomOff? {
    val lights = cards.filter { it.type == CardType.Light }
    val players = cards.filter { it.type == CardType.Media }
    val lit = litLights(lights)
    val off = players.mapNotNull(::playerOff)
    if (lit.isEmpty() && off.isEmpty()) return null
    return RoomOff(
        lights = lit,
        players = off,
        isPending = (lights + players).any { it.isPending },
        isActive = lit.isNotEmpty() || players.any { (it.state as? ControlState.Media)?.phase == MediaPhase.Playing },
    )
}

/** Whether the room whose shown cards are [cards] has anything its power button turns off: a light or a player. */
fun canTurnOff(cards: List<CardUiState>): Boolean = cards.any { it.type == CardType.Light || it.type == CardType.Media }

private fun playerOff(card: CardUiState): PlayerOff? {
    val phase = (card.state as? ControlState.Media)?.phase ?: return null
    val player = listOf(card.main)
    return when {
        phase != MediaPhase.Off && card.capabilities.canSwitch ->
            PlayerOff(off = Command.TurnOff(player), back = Command.TurnOn(player))
        phase == MediaPhase.Playing && card.capabilities.canPause ->
            PlayerOff(off = Command.Pause(player), back = Command.Play(player))
        else -> null
    }
}
