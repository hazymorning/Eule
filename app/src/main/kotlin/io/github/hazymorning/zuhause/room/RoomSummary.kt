package io.github.hazymorning.zuhause.room

import io.github.hazymorning.zuhause.backdrop.BackdropUiState
import io.github.hazymorning.zuhause.design.component.RoomLight
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.RoomLayout

/**
 * What a room card, a room tile and a room's header show of a room: its name (null for More), its room light, its
 * temperature and humidity, and its backdrop. They read the same states as the room's cards, so they move with a tap.
 */
data class RoomSummary(
    val id: RoomId,
    val name: String?,
    val light: RoomLight?,
    val lights: List<ControlId>,
    val dimmableLights: List<ControlId>,
    val isLightPending: Boolean,
    val isLightError: Boolean,
    val temperature: Double?,
    val humidity: Int?,
    val backdrop: BackdropUiState,
) {
    /** A tap on the room light: every light off when one is on, else every light on. */
    val toggleLight: Command
        get() = if (light?.isOn == true) Command.TurnOff(lights) else Command.TurnOn(lights)
}

/** A brightness for the room light: the lights that can set it take it. */
fun RoomSummary.brightness(percent: Int): Command = Command.SetBrightness(dimmableLights, percent)

fun roomSummary(room: RoomLayout, home: Home, backdrop: BackdropUiState): RoomSummary {
    val lights = room.roomLight
    val dimmable = lights.filter { home.controls[it]?.run { capabilities.canSetBrightness } == true }
    return RoomSummary(
        id = room.id,
        name = room.name,
        light = lights.takeIf { it.isNotEmpty() }?.let { roomLight(it, dimmable, home) },
        lights = lights,
        dimmableLights = dimmable,
        isLightPending = lights.any { it in home.pending },
        isLightError = lights.any { it in home.errors },
        temperature = room.temperatureSources.firstNotNullOfOrNull { home.number(it) },
        humidity = room.humiditySources.firstNotNullOfOrNull { home.number(it) }?.toInt(),
        backdrop = backdrop,
    )
}

private fun roomLight(lights: List<ControlId>, dimmable: List<ControlId>, home: Home): RoomLight {
    val states = lights.map { home.states[it] }
    val on = states.filterIsInstance<ControlState.Light>().filter { it.isOn }
    val brightness = on.mapNotNull { it.brightness }
    return RoomLight(
        on = on.size,
        count = lights.size,
        brightness = if (brightness.isEmpty()) null else brightness.average().toInt(),
        dimmable = dimmable.size,
        isUnavailable = states.all { it == ControlState.Unavailable },
    )
}

private fun Home.number(control: ControlId): Double? = (states[control] as? ControlState.Value)?.number
