package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Immutable

/**
 * A room's lights as the room light shows them (glossary: Room light): [on] of [count] lights are on,
 * at the mean [brightness] (whole percent) of those that are on and can set it, null when none can.
 * [canSetBrightness] when any light can set its brightness, so a drag from off can turn them on.
 * [isUnavailable] when every light is unavailable. While a command is pending, [on] and [brightness]
 * are its expectation.
 */
@Immutable
public data class RoomLight(
    val on: Int,
    val count: Int,
    val brightness: Int? = null,
    val canSetBrightness: Boolean = brightness != null,
    val isUnavailable: Boolean = false,
) {
    val isOn: Boolean get() = on > 0
}
