package io.github.hazymorning.zuhause.room

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.room.RoomLight

@Composable
fun roomName(room: RoomSummary): String = room.name ?: stringResource(R.string.room_more_name)

/** "21,2° · 48 % · 2 lights on": what is known of the room, [withHumidity] in its hero. */
@Composable
fun roomLine(room: RoomSummary, withHumidity: Boolean): String {
    val locale = LocalConfiguration.current.locales[0]
    return listOfNotNull(
        room.temperature?.let { Formats.measuredTemperature(it, locale) },
        room.humidity?.takeIf { withHumidity }?.let { Formats.percentage(it, locale) },
        if (room.hasLights) lightsLine(room) else null,
    ).joinToString(Formats.SEPARATOR)
}

@Composable
fun lightsLine(room: RoomSummary): String =
    if (room.isLightOn) {
        pluralStringResource(id = R.plurals.room_lights_on, count = room.lightsOn, room.lightsOn)
    } else {
        stringResource(R.string.room_lights_off)
    }

/** The switch of all the room's lights at once; null in a room without lights. */
@Composable
fun roomLight(room: RoomSummary, onSend: SendCommand): RoomLight? {
    if (!room.hasLights) return null
    val name = roomName(room)
    val haptics = rememberHaptics()
    return RoomLight(
        isOn = room.isLightOn,
        description = stringResource(R.string.room_light_switch, name),
        onToggle = {
            haptics.toggle(!room.isLightOn)
            onSend(room.toggleLight, room.subjects, true)
        },
        isPending = room.isLightPending,
    )
}

/** "3 of 3 on · 70 %" while a light is on, at the room's brightness; "All lights off" when none is. */
@Composable
fun lightCount(room: RoomSummary, percent: Int): String {
    if (!room.isLightOn) return stringResource(R.string.room_lights_all_off)
    val locale = LocalConfiguration.current.locales[0]
    val count = stringResource(R.string.room_light_count, room.lightsOn, room.lights.size)
    return if (room.dimmableLights.isEmpty()) count else count + Formats.SEPARATOR + Formats.percentage(percent, locale)
}
