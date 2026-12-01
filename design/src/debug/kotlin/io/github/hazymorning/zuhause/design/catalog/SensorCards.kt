package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.SensorCard

internal val sensorCard =
    cardEntry(
        name = "sensorCard",
        sizes = listOf(CardSize.Small, CardSize.Wide),
        specimens =
        listOf(
            CardSpecimen("ppm") { size -> Sensor(size = size, value = 640.0, unit = "ppm") },
            CardSpecimen(
                "temperature",
            ) { size -> Sensor(size = size, value = 21.34, isTemperature = true, name = "Temperature") },
            CardSpecimen(
                "below zero",
            ) { size -> Sensor(size = size, value = -0.46, isTemperature = true, name = "Outside") },
            CardSpecimen("humidity") { size -> Sensor(size = size, value = 46.4, unit = "%", name = "Humidity") },
            CardSpecimen(
                "power · kW",
            ) { size -> Sensor(size = size, value = 12_480.0, unit = "W", name = "Heat pump") },
            CardSpecimen(
                "energy · 0.42",
            ) { size -> Sensor(size = size, value = 0.4237, unit = "kWh", name = "Energy today") },
            CardSpecimen(
                "text value",
            ) { size -> Sensor(size = size, value = null, text = "Washing · Rinse", name = "Washer") },
            CardSpecimen(
                "pressed",
            ) { size -> Sensor(size = size, value = 640.0, unit = "ppm", interactionSource = rememberPressed()) },
            CardSpecimen(
                "disabled",
            ) { size -> Sensor(size = size, value = 640.0, unit = "ppm", isDisabled = true) },
            CardSpecimen("unavailable") { size -> Sensor(size = size, value = null, isUnavailable = true) },
            CardSpecimen("unknown") { size -> Sensor(size = size, value = null) },
            CardSpecimen("favourite") { size -> Sensor(size = size, value = 640.0, unit = "ppm", room = ROOM) },
            CardSpecimen(
                "40 characters",
            ) { size -> Sensor(size = size, value = 1_250.0, unit = "W", name = LONG_NAME_ENGLISH) },
            CardSpecimen(
                "42 characters",
            ) { size -> Sensor(size = size, value = 640.0, unit = "ppm", name = LONG_NAME_GERMAN, room = ROOM) },
            CardSpecimen("edit mode") { size -> Sensor(size = size, value = 640.0, unit = "ppm", isEditing = true) },
            CardSpecimen(
                "edit · hidden",
            ) { size ->
                Sensor(size = size, value = 640.0, unit = "ppm", isEditing = true, isHidden = true)
            },
        ),
    )

@Composable
private fun Sensor(
    size: CardSize,
    value: Double?,
    name: String = "Carbon dioxide",
    unit: String? = null,
    text: String? = null,
    isTemperature: Boolean = false,
    room: String? = null,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    SensorCard(
        name = name,
        icon = sensorIcon(unit = unit, text = text, isTemperature = isTemperature),
        size = size,
        value = value,
        text = text,
        unit = unit,
        precision = null,
        isTemperature = isTemperature,
        onOpenDetails = {},
        onOpenUnavailable = {},
        onEdit = {},
        room = room,
        isUnavailable = isUnavailable,
        isDisabled = isDisabled,
        interactionSource = interactionSource,
        isEditing = isEditing,
        isHidden = isHidden,
    )
}

// The icon by the sensor's kind (foundations 6.4); the sensors without a unit here measure carbon dioxide.
private fun sensorIcon(unit: String?, text: String?, isTemperature: Boolean): Int =
    when {
        isTemperature -> R.drawable.icon_thermostat
        text != null -> R.drawable.icon_sensor
        unit == "%" -> R.drawable.icon_humidity
        unit == "W" || unit == "kWh" -> R.drawable.icon_power
        else -> R.drawable.icon_air
    }
