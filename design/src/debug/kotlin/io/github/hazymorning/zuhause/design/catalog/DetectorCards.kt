package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.DetectorCard
import io.github.hazymorning.zuhause.design.component.DetectorKind

internal val detectorCard =
    cardEntry(
        name = "detectorCard",
        sizes = listOf(CardSize.Small, CardSize.Wide),
        specimens =
        listOf(
            CardSpecimen(
                "door · closed",
            ) { size -> Detector(size = size, kind = DetectorKind.Door, isDetected = false) },
            CardSpecimen(
                "door · open",
            ) { size -> Detector(size = size, kind = DetectorKind.Door, isDetected = true) },
            CardSpecimen(
                "window · open",
            ) { size -> Detector(size = size, kind = DetectorKind.Window, isDetected = true, name = "Window") },
            CardSpecimen(
                "motion · clear",
            ) { size -> Detector(size = size, kind = DetectorKind.Motion, isDetected = false, name = "Hallway") },
            CardSpecimen(
                "motion · detected",
            ) { size -> Detector(size = size, kind = DetectorKind.Motion, isDetected = true, name = "Hallway") },
            CardSpecimen(
                "leak · dry",
            ) { size ->
                Detector(
                    size = size,
                    kind = DetectorKind.Moisture,
                    isDetected = false,
                    name = "Under sink",
                )
            },
            CardSpecimen(
                "leak · water",
            ) { size ->
                Detector(
                    size = size,
                    kind = DetectorKind.Moisture,
                    isDetected = true,
                    name = "Under sink",
                )
            },
            CardSpecimen(
                "smoke · detected",
            ) { size -> Detector(size = size, kind = DetectorKind.Smoke, isDetected = true, name = "Kitchen") },
            CardSpecimen("carbon monoxide") { size ->
                Detector(
                    size = size,
                    kind = DetectorKind.CarbonMonoxide,
                    isDetected = true,
                    name = "Boiler room",
                )
            },
            CardSpecimen(
                "other · on",
            ) { size -> Detector(size = size, kind = DetectorKind.Other, isDetected = true, name = "Doorbell") },
            CardSpecimen("pressed · open") { size ->
                Detector(
                    size = size,
                    kind = DetectorKind.Door,
                    isDetected = true,
                    interactionSource = rememberPressed(),
                )
            },
            CardSpecimen("pressed · water") { size ->
                Detector(
                    size = size,
                    kind = DetectorKind.Moisture,
                    isDetected = true,
                    interactionSource = rememberPressed(),
                )
            },
            CardSpecimen(
                "disabled · open",
            ) { size -> Detector(size = size, kind = DetectorKind.Door, isDetected = true, isDisabled = true) },
            CardSpecimen(
                "disabled · closed",
            ) { size -> Detector(size = size, kind = DetectorKind.Door, isDetected = false, isDisabled = true) },
            CardSpecimen(
                "disabled · water",
            ) { size ->
                Detector(
                    size = size,
                    kind = DetectorKind.Moisture,
                    isDetected = true,
                    name = "Washing Machine Leak",
                    isDisabled = true,
                )
            },
            CardSpecimen(
                "unavailable",
            ) { size -> Detector(size = size, kind = DetectorKind.Door, isDetected = null, isUnavailable = true) },
            CardSpecimen("unknown") { size -> Detector(size = size, kind = DetectorKind.Door, isDetected = null) },
            CardSpecimen(
                "favourite",
            ) { size -> Detector(size = size, kind = DetectorKind.Door, isDetected = true, room = ROOM) },
            CardSpecimen("42 characters") { size ->
                Detector(
                    size = size,
                    kind = DetectorKind.Window,
                    isDetected = false,
                    name = LONG_NAME_GERMAN,
                    room = ROOM,
                )
            },
            CardSpecimen(
                "edit mode",
            ) { size ->
                Detector(size = size, kind = DetectorKind.Door, isDetected = true, isEditing = true)
            },
            CardSpecimen(
                "edit · hidden",
            ) { size ->
                Detector(size = size, kind = DetectorKind.Door, isDetected = false, isEditing = true, isHidden = true)
            },
            CardSpecimen("edit · hidden · open") { size ->
                Detector(size = size, kind = DetectorKind.Door, isDetected = true, isEditing = true, isHidden = true)
            },
            CardSpecimen("edit · hidden · water") { size ->
                Detector(
                    size = size,
                    kind = DetectorKind.Moisture,
                    isDetected = true,
                    isEditing = true,
                    isHidden = true,
                )
            },
        ),
        lit =
        listOf(
            "door · open",
            "pressed · open",
            "disabled · open",
        ),
    )

@Composable
private fun Detector(
    size: CardSize,
    kind: DetectorKind,
    isDetected: Boolean?,
    name: String = "Patio Door",
    room: String? = null,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    DetectorCard(
        name = name,
        size = size,
        kind = kind,
        isDetected = isDetected,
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
