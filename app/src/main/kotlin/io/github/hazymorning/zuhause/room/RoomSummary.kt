package io.github.hazymorning.zuhause.room

import io.github.hazymorning.zuhause.design.theme.RoomTone
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.CommandError
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.RoomLayout

/**
 * What a room card, a room tile, a room's hero and its light card show of a room: its name (null for More), its
 * floor, its lights as one, its temperature and humidity, and its picture or tone. They read the same states as the
 * room's cards, so they move with a tap. [ownPicture] is the picture the user chose, which goes before Home
 * Assistant's; edit mode shows a hidden room faintly.
 */
data class RoomSummary(
    val id: RoomId,
    val name: String?,
    val floor: String?,
    val lights: List<ControlId>,
    val dimmableLights: List<ControlId>,
    val lightsOn: Int,
    /** The lights that are on, each with its brightness where it can be set: what "All off" turns off. */
    val lit: Map<ControlId, Int?> = emptyMap(),
    val brightness: Int?,
    val isLightPending: Boolean,
    val lightError: CommandError?,
    val temperature: Double?,
    val humidity: Int?,
    /** The key of its stored picture; null without one. */
    val picture: String?,
    val tone: RoomTone,
    val ownPicture: String? = null,
    val isHidden: Boolean = false,
) {
    val hasLights: Boolean get() = lights.isNotEmpty()
    val isLightOn: Boolean get() = lightsOn > 0

    /** A tap on the room's light switch: every light off when one is on, else every light on. */
    val toggleLight: Command
        get() = if (isLightOn) Command.TurnOff(lights) else Command.TurnOn(lights)

    /** What a command on the room's lights counts as a use of. */
    val subjects: List<LayoutKey> get() = listOf(LayoutKey.Room(id))
}

/** A brightness for the room's lights: the lights that can set it take it. */
fun RoomSummary.brightness(percent: Int): Command = Command.SetBrightness(dimmableLights, percent)

fun roomSummary(room: RoomLayout, home: Home, tone: RoomTone, ownPicture: String? = null): RoomSummary {
    val lights = room.roomLight
    val on = lights.mapNotNull { home.states[it] as? ControlState.Light }.filter { it.isOn }
    val brightness = on.mapNotNull { it.brightness }
    val level = home.rooms.find { it.id == room.id }?.level
    val dimmable = lights.filter { home.controls[it]?.run { capabilities.canSetBrightness } == true }
    return RoomSummary(
        id = room.id,
        name = room.name,
        floor = home.levels.find { it.id == level }?.name,
        lights = lights,
        dimmableLights = dimmable,
        lightsOn = on.size,
        lit =
        lights
            .mapNotNull { id -> (home.states[id] as? ControlState.Light)?.takeIf { it.isOn }?.let { id to it } }
            .associate { (id, light) -> id to light.brightness?.takeIf { id in dimmable } },
        brightness = if (brightness.isEmpty()) null else brightness.average().toInt(),
        isLightPending = lights.any { it in home.pending },
        lightError = lights.firstNotNullOfOrNull { home.errors[it] },
        temperature = room.temperatureSources.firstNotNullOfOrNull { home.number(it) },
        humidity = room.humiditySources.firstNotNullOfOrNull { home.number(it) }?.toInt(),
        picture = home.rooms.find { it.id == room.id }?.let(::pictureKey),
        tone = tone,
        ownPicture = ownPicture,
        isHidden = room.isHidden,
    )
}

private fun Home.number(control: ControlId): Double? = (states[control] as? ControlState.Value)?.number
