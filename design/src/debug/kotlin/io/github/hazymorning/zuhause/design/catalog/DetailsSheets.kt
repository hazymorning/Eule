package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.CameraSheet
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.ClimateActivity
import io.github.hazymorning.zuhause.design.component.ClimateMode
import io.github.hazymorning.zuhause.design.component.ClimateSheet
import io.github.hazymorning.zuhause.design.component.CoverSheet
import io.github.hazymorning.zuhause.design.component.DetectorSheet
import io.github.hazymorning.zuhause.design.component.GenericSheet
import io.github.hazymorning.zuhause.design.component.HoldCommand
import io.github.hazymorning.zuhause.design.component.HoldConfirmSheet
import io.github.hazymorning.zuhause.design.component.IncludedLight
import io.github.hazymorning.zuhause.design.component.LightCard
import io.github.hazymorning.zuhause.design.component.LightSheet
import io.github.hazymorning.zuhause.design.component.MediaSheet
import io.github.hazymorning.zuhause.design.component.Playback
import io.github.hazymorning.zuhause.design.component.SensorSheet
import io.github.hazymorning.zuhause.design.component.StatusSheet
import io.github.hazymorning.zuhause.design.component.UnavailableSheet

internal val lightSheet =
    entry(
        "lightSheet",
        "whiteAndColour" to @Composable { SheetFrame { Light(isOn = true, kelvin = 2700) } },
        "colour" to @Composable { SheetFrame { Light(isOn = true, hue = 212f, saturation = 78f) } },
        "off" to @Composable { SheetFrame { Light(isOn = false) } },
        "pending" to @Composable { SheetFrame { Light(isOn = true, kelvin = 4500, isPending = true) } },
        ERROR to @Composable { SheetFrame { Light(isOn = true, kelvin = 2700, isError = true) } },
        DISABLED to @Composable { SheetFrame { Light(isOn = true, kelvin = 2700, isDisabled = true) } },
        UNAVAILABLE to @Composable { SheetFrame { Light(isOn = null, isUnavailable = true) } },
        "group" to @Composable {
            SheetFrame {
                LightSheet(
                    name = LONG_NAME_GERMAN,
                    room = "Kinderzimmer",
                    icon = R.drawable.icon_light_ceiling,
                    isOn = true,
                    brightness = 45,
                    onBrightnessChange = {},
                    onBrightnessChangeFinished = {},
                    includedLights =
                    listOf(
                        IncludedLight(
                            name = "Spot 1",
                            icon = R.drawable.icon_light_bulb,
                            isOn = true,
                            brightness = 45,
                            isUnavailable = false,
                        ),
                        IncludedLight(
                            name = "Spot 2",
                            icon = R.drawable.icon_light_bulb,
                            isOn = false,
                            brightness = null,
                            isUnavailable = false,
                        ),
                        IncludedLight(
                            name = "Spot 3",
                            icon = R.drawable.icon_light_bulb,
                            isOn = null,
                            brightness = null,
                            isUnavailable = true,
                        ),
                    ),
                )
            }
        },
        "notDimmable" to @Composable {
            SheetFrame {
                LightSheet(
                    name = "Strip",
                    room = ROOM,
                    icon = R.drawable.icon_light_strip,
                    isOn = true,
                    brightness = null,
                    onBrightnessChange = {},
                    onBrightnessChangeFinished = {},
                    hasColour = true,
                    hue = 0f,
                    saturation = 85f,
                )
            }
        },
    )

@Composable
private fun Light(
    isOn: Boolean?,
    kelvin: Int? = null,
    hue: Float? = null,
    saturation: Float? = null,
    isPending: Boolean = false,
    isError: Boolean = false,
    isDisabled: Boolean = false,
    isUnavailable: Boolean = false,
) {
    LightSheet(
        name = FLOOR_LAMP,
        room = ROOM,
        icon = R.drawable.icon_light_floor,
        isOn = isOn,
        brightness = 60,
        onBrightnessChange = {},
        onBrightnessChangeFinished = {},
        colourTemperature = kelvin,
        colourTemperatureRange = 2200..6500,
        hasColour = true,
        hue = hue,
        saturation = saturation,
        isPending = isPending,
        isError = isError,
        isUnavailable = isUnavailable,
        isDisabled = isDisabled,
    )
}

internal val climateSheet =
    entry(
        "climateSheet",
        "heating" to @Composable {
            SheetFrame {
                Climate(
                    activity = ClimateActivity.Heating,
                    mode = ClimateMode.Heat,
                )
            }
        },
        "range" to @Composable {
            SheetFrame {
                Climate(
                    activity = ClimateActivity.Idle,
                    mode = ClimateMode.Auto,
                    targetHigh = 24.0,
                )
            }
        },
        "atLimit" to @Composable {
            SheetFrame {
                Climate(
                    activity = ClimateActivity.Heating,
                    mode = ClimateMode.Heat,
                    target = 30.0,
                    warmer = null,
                )
            }
        },
        "pending" to @Composable {
            SheetFrame {
                Climate(
                    activity = ClimateActivity.Heating,
                    mode = ClimateMode.Heat,
                    target = 21.5,
                    isPending = true,
                )
            }
        },
        ERROR to @Composable {
            SheetFrame {
                Climate(
                    activity = ClimateActivity.Idle,
                    mode = ClimateMode.Heat,
                    isError = true,
                )
            }
        },
        DISABLED to @Composable {
            SheetFrame {
                Climate(
                    activity = ClimateActivity.Heating,
                    mode = ClimateMode.Heat,
                    isDisabled = true,
                )
            }
        },
        "off" to @Composable {
            SheetFrame {
                Climate(
                    activity = ClimateActivity.Off,
                    mode = ClimateMode.Off,
                    current = null,
                )
            }
        },
        UNAVAILABLE to @Composable {
            SheetFrame {
                Climate(
                    activity = ClimateActivity.Off,
                    mode = null,
                    isUnavailable = true,
                )
            }
        },
    )

@Composable
private fun Climate(
    activity: ClimateActivity,
    mode: ClimateMode?,
    target: Double = 21.0,
    targetHigh: Double? = null,
    current: Double? = NOW,
    warmer: Double? = target + STEP,
    isPending: Boolean = false,
    isError: Boolean = false,
    isDisabled: Boolean = false,
    isUnavailable: Boolean = false,
) {
    ClimateSheet(
        name = "Thermostat",
        room = ROOM,
        icon = R.drawable.icon_thermostat,
        target = target,
        current = current,
        activity = activity,
        modes = ClimateMode.entries,
        mode = mode,
        warmerTarget = warmer,
        coolerTarget = target - STEP,
        onWarmer = {},
        onCooler = {},
        onModeChange = {},
        targetHigh = targetHigh,
        isPending = isPending,
        isError = isError,
        isUnavailable = isUnavailable,
        isDisabled = isDisabled,
    )
}

internal val coverSheet =
    entry(
        "coverSheet",
        "partlyOpen" to @Composable { SheetFrame { Cover(position = 60) } },
        "closed" to @Composable { SheetFrame { Cover(position = 0) } },
        ERROR to @Composable { SheetFrame { Cover(position = 60, isError = true) } },
        DISABLED to @Composable { SheetFrame { Cover(position = 60, isDisabled = true) } },
        UNAVAILABLE to @Composable { SheetFrame { Cover(position = 0, isUnavailable = true) } },
    )

@Composable
private fun Cover(
    position: Int,
    isError: Boolean = false,
    isDisabled: Boolean = false,
    isUnavailable: Boolean = false,
) {
    CoverSheet(
        name = "Blind",
        room = ROOM,
        icon = R.drawable.icon_blind,
        position = position,
        onPositionChange = {},
        onOpen = {},
        onStop = {},
        onClose = {},
        isError = isError,
        isUnavailable = isUnavailable,
        isDisabled = isDisabled,
    )
}

internal val mediaSheet =
    entry(
        "mediaSheet",
        "playing" to @Composable { SheetFrame { Media(playback = Playback.Playing, hasArt = true) } },
        "pausedNoArt" to @Composable { SheetFrame { Media(playback = Playback.Paused, hasArt = false) } },
        "playOnly" to @Composable {
            SheetFrame {
                Media(
                    playback = Playback.Idle,
                    hasArt = false,
                    hasSkip = false,
                    title = null,
                )
            }
        },
        ERROR to @Composable { SheetFrame { Media(playback = Playback.Playing, hasArt = true, isError = true) } },
        "volume error · volume 0" to @Composable {
            SheetFrame { Media(playback = Playback.Playing, hasArt = true, volume = 0, isVolumeError = true) }
        },
        DISABLED to @Composable {
            SheetFrame {
                Media(
                    playback = Playback.Playing,
                    hasArt = true,
                    isDisabled = true,
                )
            }
        },
        UNAVAILABLE to @Composable {
            SheetFrame {
                Media(
                    playback = Playback.Off,
                    hasArt = false,
                    isUnavailable = true,
                )
            }
        },
    )

@Composable
private fun Media(
    playback: Playback,
    hasArt: Boolean,
    hasSkip: Boolean = true,
    title: String? = "Shine On You Crazy Diamond (Parts I–V)",
    volume: Int = 25,
    isError: Boolean = false,
    isVolumeError: Boolean = false,
    isDisabled: Boolean = false,
    isUnavailable: Boolean = false,
) {
    val skip = {}
    MediaSheet(
        name = "Speaker",
        room = ROOM,
        icon = R.drawable.icon_speaker,
        playback = playback,
        title = title,
        artist = title?.let { "Pink Floyd" },
        onPlay = {},
        onPause = {},
        art = if (hasArt) sampleArt() else null,
        onPrevious = skip.takeIf { hasSkip },
        onNext = skip.takeIf { hasSkip },
        volume = volume,
        onTurnOff = {},
        isError = isError,
        isVolumeError = isVolumeError,
        isUnavailable = isUnavailable,
        isDisabled = isDisabled,
    )
}

internal val cameraSheet =
    entry(
        "cameraSheet",
        "still" to @Composable {
            SheetFrame {
                CameraSheet(
                    name = FRONT_DOOR,
                    room = HALL,
                    still = sampleStill(),
                    stillTime = STILL_TIME,
                )
            }
        },
        "loading" to @Composable {
            SheetFrame {
                CameraSheet(
                    name = FRONT_DOOR,
                    room = HALL,
                    still = null,
                    stillTime = null,
                )
            }
        },
        "refreshing" to @Composable {
            SheetFrame {
                CameraSheet(
                    name = FRONT_DOOR,
                    room = HALL,
                    still = sampleStill(),
                    stillTime = STILL_TIME,
                    isRefreshing = true,
                )
            }
        },
        ERROR to @Composable {
            SheetFrame {
                CameraSheet(
                    name = FRONT_DOOR,
                    room = HALL,
                    still = sampleStill(),
                    stillTime = STILL_TIME,
                    isError = true,
                )
            }
        },
        "error without still" to @Composable {
            SheetFrame {
                CameraSheet(name = FRONT_DOOR, room = HALL, still = null, stillTime = null, isError = true)
            }
        },
        UNAVAILABLE to @Composable {
            SheetFrame {
                CameraSheet(
                    name = FRONT_DOOR,
                    room = HALL,
                    still = null,
                    stillTime = null,
                    isUnavailable = true,
                )
            }
        },
    )

internal val readingsSheet =
    entry(
        "sensorSheet",
        "sensor" to @Composable {
            SheetFrame {
                SensorSheet(
                    name = "Climate Sensor",
                    room = ROOM,
                    icon = R.drawable.icon_thermostat,
                    readings = listOf("Temperature" to "21.3°", "Humidity" to "48%", "Battery" to "87%"),
                    lastChanged = "18:32",
                )
            }
        },
        "detector" to @Composable {
            SheetFrame {
                DetectorSheet(
                    name = "Patio Door",
                    room = "Dining Room",
                    icon = R.drawable.icon_door_open,
                    readings = listOf("Door" to "Open", "Battery" to "12%", "Signal strength" to "−71 dBm"),
                    lastChanged = "18:32",
                )
            }
        },
        "generic" to @Composable {
            SheetFrame {
                GenericSheet(
                    name = "Robot Vacuum",
                    room = HALL,
                    icon = R.drawable.icon_generic,
                    state = "Docked",
                    lastChanged = "09:14",
                )
            }
        },
        "longNames" to @Composable {
            SheetFrame {
                SensorSheet(
                    name = LONG_NAME_GERMAN,
                    room = "Kinderzimmer",
                    icon = R.drawable.icon_sensor,
                    readings = listOf(LONG_NAME_ENGLISH to "1,234.5 kWh", "Batterie" to "87 %"),
                    lastChanged = null,
                )
            }
        },
    )

internal val statusSheet =
    entry(
        "statusSheet",
        "lightsOn" to @Composable {
            SheetFrame {
                StatusSheet(
                    name = "4 lights on",
                    rooms =
                    listOf(
                        ROOM to
                            listOf(
                                statusLight(FLOOR_LAMP, 60),
                                statusLight("Ceiling", 100),
                                statusLight(LONG_NAME_ENGLISH, 20),
                            ),
                        KITCHEN to listOf(statusLight("Counter", 80)),
                    ),
                )
            }
        },
    )

private fun statusLight(name: String, brightness: Int): @Composable (CardSize) -> Unit =
    { size ->
        LightCard(
            name = name,
            icon = R.drawable.icon_light_floor,
            size = size,
            isOn = true,
            brightness = brightness,
            hasDetails = true,
            onToggle = {},
            onBrightnessChange = {},
            onBrightnessChangeFinished = {},
            onOpenDetails = {},
            onOpenUnavailable = {},
            onEdit = null,
        )
    }

internal val unavailableSheet =
    entry(
        "unavailableSheet",
        "power" to @Composable {
            SheetFrame {
                UnavailableSheet(
                    name = FLOOR_LAMP,
                    hasBattery = false,
                    onClose = {},
                )
            }
        },
        "battery" to @Composable {
            SheetFrame {
                UnavailableSheet(
                    name = LONG_NAME_GERMAN,
                    hasBattery = true,
                    onClose = {},
                )
            }
        },
    )

internal val holdConfirmSheet =
    entry(
        "holdConfirmSheet",
        "unlock" to @Composable {
            SheetFrame {
                HoldConfirmSheet(
                    name = DOOR_LOCK,
                    room = HALL,
                    icon = R.drawable.icon_lock_closed,
                    command = HoldCommand.Unlock,
                    onConfirm = {},
                    onCancel = {},
                )
            }
        },
        "code" to @Composable {
            SheetFrame {
                HoldConfirmSheet(
                    name = DOOR_LOCK,
                    room = HALL,
                    icon = R.drawable.icon_lock_closed,
                    command = HoldCommand.Unlock,
                    onConfirm = {},
                    onCancel = {},
                    code = rememberTextFieldState(),
                )
            }
        },
        "codeEntered" to @Composable {
            SheetFrame {
                HoldConfirmSheet(
                    name = DOOR_LOCK,
                    room = HALL,
                    icon = R.drawable.icon_lock_closed,
                    command = HoldCommand.Lock,
                    onConfirm = {},
                    onCancel = {},
                    code = rememberTextFieldState("1234"),
                )
            }
        },
        "gate" to @Composable {
            SheetFrame {
                HoldConfirmSheet(
                    name = LONG_NAME_GERMAN,
                    room = "Einfahrt",
                    icon = R.drawable.icon_gate,
                    command = HoldCommand.Open,
                    onConfirm = {},
                    onCancel = {},
                )
            }
        },
    )

// The room's temperature the thermostat pages show.
private const val NOW = 20.6

// Home Assistant's default target step.
private const val STEP = 0.5

// The room of the camera and the lock pages.
private const val HALL = "Hall"

// When the camera pages' still was taken.
private const val STILL_TIME = "18:38"
