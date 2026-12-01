package io.github.hazymorning.zuhause.card

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.component.CameraCard
import io.github.hazymorning.zuhause.design.component.DetectorCard
import io.github.hazymorning.zuhause.design.component.DetectorKind
import io.github.hazymorning.zuhause.design.component.SensorCard
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState

@Composable
internal fun SensorCardOf(parts: CardParts) {
    val card = parts.card
    val value = card.state as? ControlState.Value
    SensorCard(
        name = card.name,
        icon = cardIcon(card),
        size = card.size,
        value = value?.number,
        text = if (value?.number == null) value?.text else null,
        unit = card.unit,
        precision = null,
        isTemperature = card.kind == ControlKind.Temperature,
        onOpenDetails = parts::openDetails,
        onOpenUnavailable = parts::openUnavailable,
        onEdit = null,
        modifier = parts.modifier,
        room = card.roomName,
        isUnavailable = parts.isUnavailable,
        isDisabled = parts.isDisabled,
    )
}

@Composable
internal fun DetectorCardOf(parts: CardParts) {
    val card = parts.card
    DetectorCard(
        name = card.name,
        size = card.size,
        kind = detectorKind(card.kind),
        isDetected = (card.state as? ControlState.Detector)?.isDetected,
        onOpenDetails = parts::openDetails,
        onOpenUnavailable = parts::openUnavailable,
        onEdit = null,
        modifier = parts.modifier,
        room = card.roomName,
        isUnavailable = parts.isUnavailable,
        isDisabled = parts.isDisabled,
    )
}

@Composable
internal fun CameraCardOf(parts: CardParts) {
    val card = parts.card
    CameraCard(
        name = card.name,
        size = card.size,
        still = null,
        stillTime = null,
        onOpenDetails = parts::openDetails,
        onOpenUnavailable = parts::openUnavailable,
        onEdit = null,
        modifier = parts.modifier,
        room = card.roomName,
        isUnavailable = parts.isUnavailable,
        isDisabled = parts.isDisabled,
    )
}

internal fun detectorKind(kind: ControlKind?): DetectorKind =
    when (kind) {
        ControlKind.Door, ControlKind.Opening -> DetectorKind.Door
        ControlKind.GarageDoor -> DetectorKind.GarageDoor
        ControlKind.Window -> DetectorKind.Window
        ControlKind.Motion, ControlKind.Occupancy, ControlKind.Presence -> DetectorKind.Motion
        ControlKind.Moisture -> DetectorKind.Moisture
        ControlKind.Smoke -> DetectorKind.Smoke
        ControlKind.Gas -> DetectorKind.Gas
        ControlKind.CarbonMonoxide -> DetectorKind.CarbonMonoxide
        ControlKind.Safety, ControlKind.Temperature, ControlKind.Humidity -> DetectorKind.Other
        ControlKind.CarbonDioxide -> DetectorKind.Other
        ControlKind.Pm25, ControlKind.Illuminance, ControlKind.Enum, ControlKind.Pressure -> DetectorKind.Other
        ControlKind.Outlet, ControlKind.Tv, ControlKind.Speaker, ControlKind.Receiver, null -> DetectorKind.Other
    }
