package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.CoverCard
import io.github.hazymorning.zuhause.design.component.HoldState

internal val coverCard =
    cardEntry(
        name = "coverCard",
        sizes = listOf(CardSize.Small, CardSize.Wide),
        specimens =
        listOf(
            CardSpecimen("open") { size -> Cover(size = size, position = 100) },
            CardSpecimen("60% open") { size -> Cover(size = size, position = 60) },
            CardSpecimen("closed") { size -> Cover(size = size, position = 0) },
            CardSpecimen("opening") { size -> Cover(size = size, position = 30, isOpening = true) },
            CardSpecimen("closing") { size -> Cover(size = size, position = 70, isClosing = true) },
            CardSpecimen("no position · open") { size -> Cover(size = size, position = null, isOpen = true) },
            CardSpecimen(
                "pressed · 60%",
            ) { size -> Cover(size = size, position = 60, interactionSource = rememberPressed()) },
            CardSpecimen(
                "pressed · closed",
            ) { size -> Cover(size = size, position = 0, interactionSource = rememberPressed()) },
            CardSpecimen("disabled · 60%") { size -> Cover(size = size, position = 60, isDisabled = true) },
            CardSpecimen("disabled · closed") { size -> Cover(size = size, position = 0, isDisabled = true) },
            CardSpecimen("unavailable") { size -> Cover(size = size, position = null, isUnavailable = true) },
            CardSpecimen("unknown") { size -> Cover(size = size, position = null) },
            CardSpecimen("pending · stop") { size -> Cover(size = size, position = 40, isPending = true) },
            CardSpecimen("error · 60%") { size -> Cover(size = size, position = 60, isError = true) },
            CardSpecimen("favourite") { size -> Cover(size = size, position = 60, room = ROOM) },
            CardSpecimen(
                "42 characters",
            ) { size -> Cover(size = size, position = 60, name = LONG_NAME_GERMAN, room = ROOM) },
            CardSpecimen("garage · closed") { size -> Garage(size = size, position = 0) },
            CardSpecimen("garage · open") { size -> Garage(size = size, position = 100) },
            CardSpecimen("garage · holding 50%") { size ->
                Garage(
                    size = size,
                    position = 0,
                    hold = remember { HoldState(progress = 0.5f, trackAlpha = 1f, isHolding = true) },
                )
            },
            CardSpecimen("garage · open, holding") { size ->
                Garage(
                    size = size,
                    position = 100,
                    hold = remember { HoldState(progress = 0.5f, trackAlpha = 1f, isHolding = true) },
                )
            },
            CardSpecimen("garage · opening") { size -> Garage(size = size, position = 40, isOpening = true) },
            CardSpecimen(
                "garage · unavailable",
            ) { size -> Garage(size = size, position = null, isUnavailable = true) },
            CardSpecimen("edit mode") { size -> Cover(size = size, position = 60, isEditing = true) },
            CardSpecimen(
                "edit · hidden",
            ) { size ->
                Cover(size = size, position = 0, isEditing = true, isHidden = true)
            },
        ),
        lit =
        listOf(
            "60% open",
            "pressed · 60%",
            "disabled · 60%",
            "error · 60%",
            "garage · open, holding",
        ),
    )

@Composable
private fun Cover(
    size: CardSize,
    position: Int?,
    name: String = "Blind",
    isOpen: Boolean? = null,
    isOpening: Boolean = false,
    isClosing: Boolean = false,
    room: String? = null,
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    CoverCard(
        name = name,
        icon = R.drawable.icon_blind,
        size = size,
        position = position,
        isOpen = isOpen,
        isOpening = isOpening,
        isClosing = isClosing,
        isHoldSurface = false,
        onOpen = {},
        onClose = {},
        onStop = {},
        onOpenDetails = {},
        onOpenHoldConfirm = {},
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

@Composable
private fun Garage(
    size: CardSize,
    position: Int?,
    isOpening: Boolean = false,
    isUnavailable: Boolean = false,
    hold: HoldState = remember { HoldState() },
) {
    CoverCard(
        name = "Garage Door",
        icon = R.drawable.icon_garage,
        size = size,
        position = position,
        isOpen = null,
        isOpening = isOpening,
        isClosing = false,
        isHoldSurface = true,
        onOpen = {},
        onClose = {},
        onStop = {},
        onOpenDetails = {},
        onOpenHoldConfirm = {},
        onOpenUnavailable = {},
        onEdit = {},
        isUnavailable = isUnavailable,
        holdState = hold,
    )
}
