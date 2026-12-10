package io.github.hazymorning.zuhause.room

import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.CommandError
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.RoomLayout

/**
 * What a room card, a room tile and a room's hero show of a room: its name (null for More), its glyph, its floor, its
 * lights as one, its temperature and humidity, and its picture. They read the same states as the
 * room's cards, so they move with a tap. [ownPicture] is the picture the user chose, which goes before Home
 * Assistant's; edit mode shows a hidden room faintly.
 */
data class RoomSummary(
    val id: RoomId,
    val name: String?,
    val floor: String?,
    val lights: List<ControlId>,
    val lightsOn: Int,
    /** The lights that are on, each with its brightness where it can be set: what "All off" turns off. */
    val lit: Map<ControlId, Int?> = emptyMap(),
    val isLightPending: Boolean,
    val lightError: CommandError?,
    val temperature: Double?,
    val humidity: Int?,
    /** The key of its stored picture; null without one. */
    val picture: String?,
    val ownPicture: String? = null,
    /** What its card shows in its top corner ([roomGlyph]); More, which holds what lies in no room, shows the home. */
    val glyph: Glyph = Glyph.Room,
) {
    val hasLights: Boolean get() = lights.isNotEmpty()
    val isLightOn: Boolean get() = lightsOn > 0

    /** A tap on the room's light switch: every light off when one is on, else every light on. */
    val toggleLight: Command
        get() = if (isLightOn) Command.TurnOff(lights) else Command.TurnOn(lights)

    /** What a command on the room's lights counts as a use of. */
    val subjects: List<LayoutKey> get() = listOf(LayoutKey.Room(id))
}

fun roomSummary(room: RoomLayout, home: Home, ownPicture: String? = null): RoomSummary {
    val lights = room.roomLight
    val on = lights.mapNotNull { home.states[it] as? ControlState.Light }.filter { it.isOn }
    val area = home.rooms.find { it.id == room.id }
    val level = area?.level
    val dimmable = lights.filter { home.controls[it]?.run { capabilities.canSetBrightness } == true }
    return RoomSummary(
        id = room.id,
        name = room.name,
        floor = home.levels.find { it.id == level }?.name,
        lights = lights,
        lightsOn = on.size,
        lit =
        lights
            .mapNotNull { id -> (home.states[id] as? ControlState.Light)?.takeIf { it.isOn }?.let { id to it } }
            .associate { (id, light) -> id to light.brightness?.takeIf { id in dimmable } },
        isLightPending = lights.any { it in home.pending },
        lightError = lights.firstNotNullOfOrNull { home.errors[it] },
        temperature = room.temperatureSources.firstNotNullOfOrNull { home.number(it) },
        humidity = room.humiditySources.firstNotNullOfOrNull { home.number(it) }?.toInt(),
        picture = area?.let(::pictureKey),
        ownPicture = ownPicture,
        glyph =
        if (room.name == null) {
            Glyph.Home
        } else {
            val names = listOfNotNull(room.name, room.generatedName, area?.name) + area?.aliases.orEmpty()
            roomGlyph(icon = area?.icon, names = names + room.id.value)
        },
    )
}

private fun Home.number(control: ControlId): Double? = (states[control] as? ControlState.Value)?.number
