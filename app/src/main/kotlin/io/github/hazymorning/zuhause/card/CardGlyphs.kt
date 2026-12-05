package io.github.hazymorning.zuhause.card

import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.LockPhase

/** The outline glyph of a card: the one the user chose for it, else its own. */
fun cardGlyph(card: CardUiState): Glyph = cardGlyphChoices.find { it.name == card.icon } ?: ownGlyph(card)

/**
 * The glyphs a card can wear in place of its own, as its edit sheet offers them: one for each kind of thing a home
 * holds.
 */
val cardGlyphChoices: List<Glyph> =
    listOf(
        Glyph.Lights, Glyph.LightFloor, Glyph.Outlet, Glyph.Energy,
        Glyph.Heating, Glyph.Thermostat, Glyph.Humidity, Glyph.Air,
        Glyph.Blind, Glyph.Garage, Glyph.DoorClosed, Glyph.Window,
        Glyph.Speaker, Glyph.Tv, Glyph.Receiver, Glyph.Music,
        Glyph.Scene, Glyph.Illuminance, Glyph.Sensor, Glyph.Motion,
        Glyph.Presence, Glyph.LockClosed, Glyph.Camera, Glyph.Vacuum,
    )

/** A card's own outline glyph, by its type and kind. */
fun ownGlyph(card: CardUiState): Glyph =
    when (card.type) {
        CardType.Light -> Glyph.Lights
        CardType.Switch -> Glyph.Outlet
        CardType.Climate -> Glyph.Heating
        CardType.Cover -> if (card.kind == ControlKind.GarageDoor) Glyph.Garage else Glyph.Blind
        CardType.Media -> mediaGlyph(card.kind)
        CardType.Scene -> Glyph.Scene
        CardType.Sensor -> sensorGlyph(card.kind)
        CardType.Detector -> detectorGlyph(card.kind, (card.state as? ControlState.Detector)?.isDetected == true)
        CardType.Lock -> lockGlyph((card.state as? ControlState.Lock)?.phase)
        CardType.Camera -> Glyph.Camera
        CardType.Vacuum -> Glyph.Vacuum
        CardType.Generic -> Glyph.Generic
    }

// Kinds without a glyph of their own take the type's general one.
private fun mediaGlyph(kind: ControlKind?): Glyph = mediaGlyphs[kind] ?: Glyph.Speaker

private fun sensorGlyph(kind: ControlKind?): Glyph = sensorGlyphs[kind] ?: Glyph.Sensor

private fun detectorGlyph(kind: ControlKind?, isDetected: Boolean): Glyph =
    if (kind in doorKinds) doorGlyph(isDetected) else detectorGlyphs[kind] ?: Glyph.Sensor

private val mediaGlyphs = mapOf(ControlKind.Tv to Glyph.Tv, ControlKind.Receiver to Glyph.Receiver)

private val sensorGlyphs =
    mapOf(
        ControlKind.Temperature to Glyph.Thermostat,
        ControlKind.Humidity to Glyph.Humidity,
        ControlKind.CarbonDioxide to Glyph.Air,
        ControlKind.Pm25 to Glyph.Air,
        ControlKind.Illuminance to Glyph.Illuminance,
        ControlKind.Outlet to Glyph.Energy,
    )

private val doorKinds = setOf(ControlKind.Door, ControlKind.GarageDoor, ControlKind.Opening)

private val detectorGlyphs =
    mapOf(
        ControlKind.Window to Glyph.Window,
        ControlKind.Motion to Glyph.Motion,
        ControlKind.Occupancy to Glyph.Motion,
        ControlKind.Presence to Glyph.Presence,
        ControlKind.Moisture to Glyph.Leak,
        ControlKind.Smoke to Glyph.Smoke,
        ControlKind.Gas to Glyph.Smoke,
        ControlKind.CarbonMonoxide to Glyph.Smoke,
    )

private fun lockGlyph(phase: LockPhase?): Glyph = if (phase == LockPhase.Locked) Glyph.LockClosed else Glyph.LockOpen

private fun doorGlyph(isOpen: Boolean): Glyph = if (isOpen) Glyph.DoorOpen else Glyph.DoorClosed
