package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.GenericCard

// The specification has no section for the generic card: its name says so until it does.
internal val genericCard =
    cardEntry(
        name = "genericCardUnresolved",
        sizes = listOf(CardSize.Small, CardSize.Wide),
        specimens =
        listOf(
            CardSpecimen("off · can toggle") { size -> Generic(size = size, isOn = false, name = "Fan") },
            CardSpecimen("on · can toggle") { size -> Generic(size = size, isOn = true, name = "Fan") },
            CardSpecimen("state · cannot toggle") { size -> Generic(size = size, isOn = null, state = "Docked") },
            CardSpecimen(
                "pressed · on",
            ) { size -> Generic(size = size, isOn = true, name = "Fan", interactionSource = rememberPressed()) },
            CardSpecimen(
                "pressed · state",
            ) { size ->
                Generic(
                    size = size,
                    isOn = null,
                    state = "Docked",
                    interactionSource = rememberPressed(),
                )
            },
            CardSpecimen(
                "disabled · on",
            ) { size -> Generic(size = size, isOn = true, name = "Fan", isDisabled = true) },
            CardSpecimen(
                "disabled · state",
            ) { size -> Generic(size = size, isOn = null, state = "Cleaning", isDisabled = true) },
            CardSpecimen("unavailable") { size -> Generic(size = size, isOn = null, isUnavailable = true) },
            CardSpecimen("unknown") { size -> Generic(size = size, isOn = null) },
            CardSpecimen(
                "pending · on",
            ) { size -> Generic(size = size, isOn = true, name = "Fan", isPending = true) },
            CardSpecimen("error") { size -> Generic(size = size, isOn = false, name = "Fan", isError = true) },
            CardSpecimen(
                "favourite",
            ) { size -> Generic(size = size, isOn = null, state = "Returning", room = ROOM) },
            CardSpecimen(
                "42 characters",
            ) { size -> Generic(size = size, isOn = false, name = LONG_NAME_GERMAN, room = ROOM) },
        ),
    )

@Composable
private fun Generic(
    size: CardSize,
    isOn: Boolean?,
    name: String = "Vacuum",
    state: String? = null,
    room: String? = null,
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    GenericCard(
        name = name,
        icon = if (isOn == null) R.drawable.icon_generic else R.drawable.icon_fan,
        size = size,
        isOn = isOn,
        state = state,
        onToggle = {},
        onOpenDetails = {},
        onOpenUnavailable = {},
        onEdit = {},
        room = room,
        isPending = isPending,
        isError = isError,
        isUnavailable = isUnavailable,
        isDisabled = isDisabled,
        interactionSource = interactionSource,
    )
}
