package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.GenericCard

// Both variants of components 3.16: a fan that toggles, and a vacuum or siren that opens its sheet.
internal val genericCard =
    cardEntry(
        name = "genericCard",
        sizes = listOf(CardSize.Small, CardSize.Wide),
        specimens =
        listOf(
            CardSpecimen("toggles · off") { size -> Generic(size = size, isOn = false, name = FAN) },
            CardSpecimen("toggles · on") { size -> Generic(size = size, isOn = true, name = FAN) },
            CardSpecimen(
                "toggles · pressed",
            ) { size -> Generic(size = size, isOn = true, name = FAN, interactionSource = rememberPressed()) },
            CardSpecimen(
                "toggles · pending · on",
            ) { size -> Generic(size = size, isOn = true, name = FAN, isPending = true) },
            CardSpecimen(
                "toggles · pending · off",
            ) { size -> Generic(size = size, isOn = false, name = FAN, isPending = true) },
            CardSpecimen(
                "toggles · error · off",
            ) { size -> Generic(size = size, isOn = false, name = FAN, isError = true) },
            CardSpecimen(
                "toggles · error · on",
            ) { size -> Generic(size = size, isOn = true, name = FAN, isError = true) },
            CardSpecimen(
                "toggles · disabled",
            ) { size -> Generic(size = size, isOn = true, name = FAN, isDisabled = true) },
            CardSpecimen(
                "toggles · favourite",
            ) { size -> Generic(size = size, isOn = true, name = FAN, room = ROOM) },
            CardSpecimen("opens · docked") { size -> Generic(size = size, isOn = null, state = DOCKED) },
            CardSpecimen("opens · on") { size -> Generic(size = size, isOn = null, name = "Siren", state = "on") },
            CardSpecimen(
                "opens · mowing",
            ) { size -> Generic(size = size, isOn = null, name = "Lawn Mower", state = "mowing") },
            CardSpecimen(
                "opens · armed away",
            ) { size -> Generic(size = size, isOn = null, name = "Alarm", state = "armed_away") },
            CardSpecimen(
                "opens · as sent",
            ) { size -> Generic(size = size, isOn = null, name = "Lawn Mower", state = "edgecut") },
            CardSpecimen(
                "opens · user data",
            ) { size ->
                Generic(size = size, isOn = null, name = "Washer programme", state = "eco", isUserData = true)
            },
            CardSpecimen("opens · button") { size ->
                Generic(size = size, isOn = null, name = "Doorbell", state = "")
            },
            CardSpecimen(
                "opens · pressed",
            ) { size ->
                Generic(
                    size = size,
                    isOn = null,
                    state = DOCKED,
                    interactionSource = rememberPressed(),
                )
            },
            CardSpecimen(
                "opens · disabled",
            ) { size -> Generic(size = size, isOn = null, state = "cleaning", isDisabled = true) },
            CardSpecimen("opens · unavailable") { size -> Generic(size = size, isOn = null, isUnavailable = true) },
            CardSpecimen("opens · unknown") { size -> Generic(size = size, isOn = null) },
            CardSpecimen(
                "opens · favourite",
            ) { size -> Generic(size = size, isOn = null, state = "returning", room = ROOM) },
            CardSpecimen(
                "42 characters",
            ) { size -> Generic(size = size, isOn = false, name = LONG_NAME_GERMAN, room = ROOM) },
            CardSpecimen("edit mode") { size -> Generic(size = size, isOn = true, name = FAN, isEditing = true) },
            CardSpecimen(
                "edit · hidden",
            ) { size ->
                Generic(size = size, isOn = null, state = DOCKED, isEditing = true, isHidden = true)
            },
        ),
        lit =
        listOf(
            "toggles · on",
            "toggles · pressed",
            "toggles · disabled",
            "toggles · pending · on",
            "toggles · error · on",
            "opens · on",
        ),
    )

@Composable
private fun Generic(
    size: CardSize,
    isOn: Boolean?,
    name: String = "Vacuum",
    state: String? = null,
    room: String? = null,
    isUserData: Boolean = false,
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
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
        isUserData = isUserData,
        isPending = isPending,
        isError = isError,
        isUnavailable = isUnavailable,
        isDisabled = isDisabled,
        interactionSource = interactionSource,
        isEditing = isEditing,
        isHidden = isHidden,
    )
}

private const val FAN = "Fan"
private const val DOCKED = "docked"
