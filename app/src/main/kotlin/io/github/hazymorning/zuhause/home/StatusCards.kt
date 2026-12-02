package io.github.hazymorning.zuhause.home

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.LockPhase
import io.github.hazymorning.zuhause.layout.CardLayout

/** The briefing's part from live states: the open doors and windows and how many lights are on. */
fun briefingParts(cards: List<CardLayout>, home: Home): Briefing {
    val named = cards.map { card -> StatusCard(card, home) }
    return Briefing(
        openDoors = named.filter { it.isOpenDoor }.map { it.name },
        openWindows = named.filter { it.isOpenWindow }.map { it.name },
        lightsOn = named.count { it.isLightOn },
        hasLights = cards.any { it.cardType == CardType.Light },
    )
}

/** The cards a status sheet of [kinds] shows (components 7.11), hidden and left-out ones included. */
fun statusCards(cards: List<CardLayout>, home: Home, kinds: Collection<StatusKind>): List<CardLayout> =
    cards.filter { StatusCard(it, home).statusKind in kinds }

private class StatusCard(card: CardLayout, home: Home) {
    private val main = home.controls[card.mainControl]
    private val state = home.states[card.mainControl]
    val name: String = card.name ?: main?.name.orEmpty()
    val kind: ControlKind? = main?.kind
    val isDetected: Boolean =
        card.cardType == CardType.Detector && (state as? ControlState.Detector)?.isDetected == true
    val lockPhase: LockPhase? = (state as? ControlState.Lock)?.phase
    val isLightOn: Boolean = card.cardType == CardType.Light && (state as? ControlState.Light)?.isOn == true

    private val isDoorDetected: Boolean = isDetected && kind in doorKinds
    private val isGarageDoorOpen: Boolean =
        card.cardType == CardType.Cover && kind == ControlKind.GarageDoor && state.isNotClosed()

    // Door and garage detectors that detect, and garage doors that are not closed.
    val isOpenDoor: Boolean = isDoorDetected || isGarageDoorOpen

    val isOpenWindow: Boolean = isDetected && kind == ControlKind.Window

    val statusKind: StatusKind? =
        when {
            isDetected && kind == ControlKind.Moisture -> StatusKind.Water
            isDetected && kind == ControlKind.Smoke -> StatusKind.Smoke
            isDetected && (kind == ControlKind.Gas || kind == ControlKind.CarbonMonoxide) -> StatusKind.Gas
            lockPhase == LockPhase.Jammed -> StatusKind.Jammed
            lockPhase == LockPhase.Unlocked || lockPhase == LockPhase.Open -> StatusKind.Unlocked
            isOpenDoor || isOpenWindow -> StatusKind.Open
            isLightOn -> StatusKind.LightsOn
            else -> null
        }
}

private val doorKinds = setOf(ControlKind.Door, ControlKind.Opening, ControlKind.GarageDoor)

private fun ControlState?.isNotClosed(): Boolean = this is ControlState.Cover && phase != CoverPhase.Closed
