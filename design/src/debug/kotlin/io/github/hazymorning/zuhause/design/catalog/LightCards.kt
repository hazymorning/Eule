package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.CardCondition
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.LightCard
import io.github.hazymorning.zuhause.design.component.LightCardContent
import io.github.hazymorning.zuhause.design.component.ValueDragState
import io.github.hazymorning.zuhause.design.component.rememberCardMessage

internal val lightCard =
    cardEntry(
        name = "lightCard",
        sizes = CardSize.entries,
        specimens =
        listOf(
            CardSpecimen("off") { size -> Light(size = size, isOn = false, brightness = 75) },
            CardSpecimen("on · 75%") { size -> Light(size = size, isOn = true, brightness = 75) },
            CardSpecimen("on · 1%") { size -> Light(size = size, isOn = true, brightness = 1) },
            CardSpecimen("on · not dimmable") { size ->
                Light(size = size, isOn = true, brightness = null, hasDetails = false)
            },
            CardSpecimen("pressed · off") { size ->
                Light(size = size, isOn = false, brightness = 75, interactionSource = rememberPressed())
            },
            CardSpecimen("pressed · on") { size ->
                Light(size = size, isOn = true, brightness = 75, interactionSource = rememberPressed())
            },
            CardSpecimen(
                "disabled · off",
            ) { size -> Light(size = size, isOn = false, brightness = 75, isDisabled = true) },
            CardSpecimen(
                "disabled · on",
            ) { size -> Light(size = size, isOn = true, brightness = 75, isDisabled = true) },
            CardSpecimen("disabled · tapped") { size ->
                LightState(
                    size = size,
                    isOn = true,
                    condition = CardCondition(isDisabled = true),
                    message = stringResource(R.string.card_not_connected),
                )
            },
            CardSpecimen(
                "unavailable",
            ) { size -> Light(size = size, isOn = false, brightness = null, isUnavailable = true) },
            CardSpecimen("unknown") { size -> Light(size = size, isOn = null, brightness = null) },
            CardSpecimen(
                "pending · on",
            ) { size -> Light(size = size, isOn = true, brightness = 75, isPending = true) },
            CardSpecimen(
                "pending · off",
            ) { size -> Light(size = size, isOn = false, brightness = 75, isPending = true) },
            CardSpecimen(
                "error · off",
            ) { size -> Light(size = size, isOn = false, brightness = 75, isError = true) },
            CardSpecimen("error · on") { size -> Light(size = size, isOn = true, brightness = 75, isError = true) },
            CardSpecimen("dragging40") { size -> LightState(size = size, isOn = true, dragged = 0.4f) },
            CardSpecimen("draggingFromOff") { size -> LightState(size = size, isOn = false, dragged = 0.12f) },
            CardSpecimen(
                "favourite · on",
            ) { size -> Light(size = size, isOn = true, brightness = 75, room = ROOM) },
            CardSpecimen(
                "favourite · off",
            ) { size -> Light(size = size, isOn = false, brightness = 75, room = ROOM) },
            CardSpecimen("42 characters") { size ->
                Light(size = size, isOn = true, brightness = 75, name = LONG_NAME_GERMAN, room = ROOM)
            },
            CardSpecimen("40 characters") { size ->
                Light(size = size, isOn = false, brightness = 75, name = LONG_NAME_ENGLISH)
            },
            CardSpecimen(
                "image · on",
            ) { size -> Light(size = size, isOn = true, brightness = 75, image = sampleImage()) },
            CardSpecimen("image · unavailable") { size ->
                Light(size = size, isOn = false, brightness = null, image = sampleImage(), isUnavailable = true)
            },
            CardSpecimen("edit mode") { size -> Light(size = size, isOn = true, brightness = 75, isEditing = true) },
            CardSpecimen(
                "edit · hidden",
            ) { size ->
                Light(size = size, isOn = false, brightness = 75, isEditing = true, isHidden = true)
            },
        ),
        lit =
        listOf(
            "on · 75%",
            "pressed · on",
            "disabled · on",
            "error · on",
        ),
    )

@Composable
private fun Light(
    size: CardSize,
    isOn: Boolean?,
    brightness: Int?,
    name: String = "Ceiling",
    hasDetails: Boolean = true,
    room: String? = null,
    image: ImageBitmap? = null,
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    LightCard(
        name = name,
        icon = R.drawable.icon_light_ceiling,
        size = size,
        isOn = isOn,
        brightness = brightness,
        hasDetails = hasDetails,
        onToggle = {},
        onBrightnessChange = {},
        onBrightnessChangeFinished = {},
        onOpenDetails = {},
        onOpenUnavailable = {},
        onEdit = {},
        room = room,
        image = image,
        isPending = isPending,
        isError = isError,
        isUnavailable = isUnavailable,
        isDisabled = isDisabled,
        interactionSource = interactionSource,
        isEditing = isEditing,
        isHidden = isHidden,
    )
}

// A light card in a state only a gesture reaches: during a drag, or after a tap while disabled.
@Composable
private fun LightState(
    size: CardSize,
    isOn: Boolean,
    condition: CardCondition = CardCondition(),
    dragged: Float? = null,
    message: String? = null,
) {
    val scope = rememberCoroutineScope()
    LightCardContent(
        name = "Ceiling",
        icon = R.drawable.icon_light_ceiling,
        size = size,
        isOn = isOn,
        brightness = 75,
        hasDetails = true,
        condition = condition,
        drag = remember { ValueDragState(scope = scope, initialDragged = dragged) },
        message = rememberCardMessage(initial = message),
        onToggle = {},
        onBrightnessChangeFinished = {},
        onOpenDetails = {},
        onOpenUnavailable = {},
        onEdit = {},
    )
}
