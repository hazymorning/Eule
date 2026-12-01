package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.ClimateActivity
import io.github.hazymorning.zuhause.design.component.ClimateCard

internal val climateCard =
    cardEntry(
        name = "climateCard",
        sizes = CardSize.entries,
        specimens =
        listOf(
            CardSpecimen("heating") { size -> Climate(size = size, activity = ClimateActivity.Heating) },
            CardSpecimen(
                "cooling",
            ) { size -> Climate(size = size, activity = ClimateActivity.Cooling, target = 24.0) },
            CardSpecimen("drying") { size -> Climate(size = size, activity = ClimateActivity.Drying) },
            CardSpecimen("fan") { size -> Climate(size = size, activity = ClimateActivity.Fan) },
            CardSpecimen("idle · set") { size -> Climate(size = size, activity = ClimateActivity.Idle) },
            CardSpecimen(
                "idle · range",
            ) { size -> Climate(size = size, activity = ClimateActivity.Idle, target = 20.0, targetHigh = 24.0) },
            CardSpecimen("off") { size -> Climate(size = size, activity = ClimateActivity.Off) },
            CardSpecimen(
                "no current",
            ) { size -> Climate(size = size, activity = ClimateActivity.Idle, current = null) },
            CardSpecimen(
                "pressed · off",
            ) { size ->
                Climate(
                    size = size,
                    activity = ClimateActivity.Off,
                    interactionSource = rememberPressed(),
                )
            },
            CardSpecimen("pressed · heating") { size ->
                Climate(
                    size = size,
                    activity = ClimateActivity.Heating,
                    interactionSource = rememberPressed(),
                )
            },
            CardSpecimen(
                "disabled · heating",
            ) { size -> Climate(size = size, activity = ClimateActivity.Heating, isDisabled = true) },
            CardSpecimen(
                "disabled · off",
            ) { size -> Climate(size = size, activity = ClimateActivity.Off, isDisabled = true) },
            CardSpecimen(
                "unavailable",
            ) { size -> Climate(size = size, activity = ClimateActivity.Off, isUnavailable = true) },
            CardSpecimen(
                "pending · 21.5°",
            ) { size -> Climate(size = size, activity = ClimateActivity.Heating, target = 21.5, isPending = true) },
            CardSpecimen("error") { size -> Climate(size = size, activity = ClimateActivity.Idle, isError = true) },
            CardSpecimen(
                "below zero",
            ) { size -> Climate(size = size, activity = ClimateActivity.Idle, current = -0.5, target = 5.0) },
            CardSpecimen(
                "favourite",
            ) { size -> Climate(size = size, activity = ClimateActivity.Heating, room = ROOM) },
            CardSpecimen(
                "40 characters",
            ) { size -> Climate(size = size, activity = ClimateActivity.Heating, name = LONG_NAME_ENGLISH) },
            CardSpecimen(
                "42 characters",
            ) { size ->
                Climate(
                    size = size,
                    activity = ClimateActivity.Idle,
                    name = LONG_NAME_GERMAN,
                    room = ROOM,
                )
            },
            CardSpecimen(
                "edit mode",
            ) { size ->
                Climate(size = size, activity = ClimateActivity.Heating, isEditing = true)
            },
            CardSpecimen(
                "edit · hidden",
            ) { size ->
                Climate(size = size, activity = ClimateActivity.Heating, isEditing = true, isHidden = true)
            },
        ),
        lit =
        listOf(
            "heating",
            "cooling",
            "pressed · heating",
            "disabled · heating",
        ),
    )

@Composable
private fun Climate(
    size: CardSize,
    activity: ClimateActivity,
    name: String = "Thermostat",
    current: Double? = 20.6,
    target: Double = 21.0,
    targetHigh: Double? = null,
    room: String? = null,
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    ClimateCard(
        name = name,
        size = size,
        activity = activity,
        current = current,
        target = target,
        targetHigh = targetHigh,
        onOpenDetails = {},
        onWarmer = {},
        onCooler = {},
        onOpenUnavailable = {},
        onEdit = {},
        room = room,
        isPending = isPending,
        isError = isError,
        isUnavailable = isUnavailable,
        isDisabled = isDisabled,
        interactionSource = interactionSource,
        isEditing = isEditing,
        isHidden = isHidden,
    )
}
