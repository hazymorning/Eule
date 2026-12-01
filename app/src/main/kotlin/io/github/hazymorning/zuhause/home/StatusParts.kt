package io.github.hazymorning.zuhause.home

import io.github.hazymorning.zuhause.design.component.StatusPart
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.LockPhase
import io.github.hazymorning.zuhause.layout.CardLayout

/**
 * The status line's parts (screens 1.3), warnings first: every generated card counts, hidden and left-out ones too;
 * an unavailable control matches no part.
 */
fun statusParts(cards: List<CardLayout>, home: Home): List<StatusPart> {
    val named = cards.map { card -> StatusCard(card, home) }
    val detected = { kinds: Set<ControlKind> -> named.filter { it.isDetected && it.kind in kinds }.map { it.name } }
    val locks = { phases: Set<LockPhase> -> named.filter { it.lockPhase in phases }.map { it.name } }
    val doors = named.filter { it.isOpenDoor }.map { it.name }
    val windows = detected(setOf(ControlKind.Window))
    val lightsOn = named.count { it.isLightOn }
    return listOfNotNull(
        detected(setOf(ControlKind.Moisture)).ifNotEmpty(StatusPart::Water),
        detected(setOf(ControlKind.Smoke)).ifNotEmpty(StatusPart::Smoke),
        detected(setOf(ControlKind.Gas, ControlKind.CarbonMonoxide)).ifNotEmpty(StatusPart::Gas),
        locks(setOf(LockPhase.Jammed)).ifNotEmpty(StatusPart::Jammed),
        locks(setOf(LockPhase.Unlocked, LockPhase.Open)).ifNotEmpty(StatusPart::Unlocked),
        StatusPart.Open(doors = doors, windows = windows).takeIf { doors.isNotEmpty() || windows.isNotEmpty() },
        StatusPart.LightsOn(lightsOn).takeIf { lightsOn > 0 },
    )
}

val StatusPart.kind: StatusKind
    get() =
        when (this) {
            is StatusPart.Water -> StatusKind.Water
            is StatusPart.Smoke -> StatusKind.Smoke
            is StatusPart.Gas -> StatusKind.Gas
            is StatusPart.Jammed -> StatusKind.Jammed
            is StatusPart.Unlocked -> StatusKind.Unlocked
            is StatusPart.Open -> StatusKind.Open
            is StatusPart.LightsOn -> StatusKind.LightsOn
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

    private val isOpenWindow: Boolean = isDetected && kind == ControlKind.Window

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

private fun <T> List<String>.ifNotEmpty(part: (List<String>) -> T): T? = takeIf { it.isNotEmpty() }?.let(part)
