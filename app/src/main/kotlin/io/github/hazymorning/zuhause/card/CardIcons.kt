package io.github.hazymorning.zuhause.card

import androidx.annotation.DrawableRes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlKind

/** The automatic icon of a card, by its type and kind (foundations 6.4). */
@DrawableRes
fun cardIcon(card: CardUiState): Int =
    when (card.type) {
        CardType.Light -> R.drawable.icon_light_bulb
        CardType.Switch -> R.drawable.icon_outlet
        CardType.Cover -> if (card.kind == ControlKind.GarageDoor) R.drawable.icon_garage else R.drawable.icon_blind
        CardType.Media -> R.drawable.icon_speaker
        CardType.Scene -> R.drawable.icon_scene
        CardType.Sensor -> sensorIcon(card.kind)
        CardType.Climate -> R.drawable.icon_thermostat
        CardType.Detector -> R.drawable.icon_detector
        CardType.Lock -> R.drawable.icon_lock_closed
        CardType.Camera -> R.drawable.icon_camera
        CardType.Generic -> R.drawable.icon_generic
    }

@DrawableRes
private fun sensorIcon(kind: ControlKind?): Int =
    when (kind) {
        ControlKind.Temperature -> R.drawable.icon_thermostat
        ControlKind.Humidity -> R.drawable.icon_humidity
        ControlKind.CarbonDioxide, ControlKind.Pm25 -> R.drawable.icon_air
        ControlKind.Illuminance -> R.drawable.icon_illuminance
        ControlKind.Door, ControlKind.Window, ControlKind.GarageDoor, ControlKind.Opening -> R.drawable.icon_sensor
        ControlKind.Motion, ControlKind.Occupancy, ControlKind.Presence, ControlKind.Moisture -> R.drawable.icon_sensor
        ControlKind.Smoke, ControlKind.Gas, ControlKind.CarbonMonoxide, ControlKind.Safety -> R.drawable.icon_sensor
        ControlKind.Enum, ControlKind.Pressure, ControlKind.Outlet, null -> R.drawable.icon_sensor
        ControlKind.Tv, ControlKind.Speaker, ControlKind.Receiver -> R.drawable.icon_sensor
    }
