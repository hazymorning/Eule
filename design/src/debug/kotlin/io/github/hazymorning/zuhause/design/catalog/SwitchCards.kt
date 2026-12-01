package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.SwitchCard

internal val switchCard =
    cardEntry(
        name = "switchCard",
        sizes = listOf(CardSize.Small, CardSize.Wide),
        specimens =
        listOf(
            CardSpecimen("off") { size -> Switch(size = size, isOn = false) },
            CardSpecimen("on") { size -> Switch(size = size, isOn = true) },
            CardSpecimen("on · power") { size -> Switch(size = size, isOn = true, watts = 62.5) },
            CardSpecimen("on · 12.5 kW") { size -> Switch(size = size, isOn = true, watts = 12_480.0) },
            CardSpecimen(
                "pressed · off",
            ) { size -> Switch(size = size, isOn = false, interactionSource = rememberPressed()) },
            CardSpecimen(
                "pressed · on",
            ) { size -> Switch(size = size, isOn = true, interactionSource = rememberPressed()) },
            CardSpecimen("disabled · off") { size -> Switch(size = size, isOn = false, isDisabled = true) },
            CardSpecimen("disabled · on") { size -> Switch(size = size, isOn = true, isDisabled = true) },
            CardSpecimen("unavailable") { size -> Switch(size = size, isOn = null, isUnavailable = true) },
            CardSpecimen("unknown") { size -> Switch(size = size, isOn = null) },
            CardSpecimen("pending · on") { size -> Switch(size = size, isOn = true, isPending = true) },
            CardSpecimen("pending · off") { size -> Switch(size = size, isOn = false, isPending = true) },
            CardSpecimen("error · off") { size -> Switch(size = size, isOn = false, isError = true) },
            CardSpecimen("error · on") { size -> Switch(size = size, isOn = true, isError = true) },
            CardSpecimen("favourite") { size -> Switch(size = size, isOn = true, watts = 62.5, room = ROOM) },
            CardSpecimen("40 characters") { size -> Switch(size = size, isOn = false, name = LONG_NAME_ENGLISH) },
            CardSpecimen(
                "42 characters",
            ) { size -> Switch(size = size, isOn = true, name = LONG_NAME_GERMAN, room = ROOM) },
            CardSpecimen("edit mode") { size -> Switch(size = size, isOn = true, isEditing = true) },
            CardSpecimen(
                "edit · hidden",
            ) { size ->
                Switch(size = size, isOn = false, isEditing = true, isHidden = true)
            },
        ),
        lit =
        listOf(
            "on",
            "pressed · on",
            "disabled · on",
            "pending · on",
            "error · on",
        ),
    )

@Composable
private fun Switch(
    size: CardSize,
    isOn: Boolean?,
    name: String = "Coffee Machine",
    watts: Double? = null,
    room: String? = null,
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    SwitchCard(
        name = name,
        icon = R.drawable.icon_outlet,
        size = size,
        isOn = isOn,
        watts = watts,
        onToggle = {},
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
