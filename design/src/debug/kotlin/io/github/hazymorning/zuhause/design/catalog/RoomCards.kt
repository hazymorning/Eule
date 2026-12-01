package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.component.CardCondition
import io.github.hazymorning.zuhause.design.component.RoomCardContent
import io.github.hazymorning.zuhause.design.component.RoomLight
import io.github.hazymorning.zuhause.design.component.RoomTileContent
import io.github.hazymorning.zuhause.design.component.rememberCardMessage
import io.github.hazymorning.zuhause.design.component.roomCardWidth
import io.github.hazymorning.zuhause.design.component.roomLightCondition

// The states of a room card or tile, each drawn by room with its arguments.
private fun roomStates(room: @Composable (RoomArguments) -> Unit): List<LabelledState> =
    listOf(
        LabelledState("rest · lights off") { room(RoomArguments(light = lightsOff)) },
        LabelledState("on · 1 of 3") { room(RoomArguments(light = oneLightOn)) },
        LabelledState("on · 3 of 3") { room(RoomArguments(light = allLightsOn)) },
        LabelledState("one light · off") { room(RoomArguments(light = singleLightOff)) },
        LabelledState("no lights") { room(RoomArguments(light = null)) },
        LabelledState("no temperature") { room(RoomArguments(light = oneLightOn, temperature = null)) },
        LabelledState("neither: More") { room(RoomArguments(name = "More", light = null, temperature = null)) },
        LabelledState("pressed") { room(RoomArguments(light = oneLightOn, isPressed = true)) },
        LabelledState("light pressed · off") { room(RoomArguments(light = lightsOff, isLightPressed = true)) },
        LabelledState("light pressed · on") { room(RoomArguments(light = oneLightOn, isLightPressed = true)) },
        LabelledState("light pending · on") { room(RoomArguments(light = oneLightOn, isPending = true)) },
        LabelledState("light pending · off") { room(RoomArguments(light = lightsOff, isPending = true)) },
        LabelledState("light error") { room(RoomArguments(light = lightsOff, isError = true)) },
        LabelledState("lights unavailable") { room(RoomArguments(light = lightsUnavailable)) },
        LabelledState("disabled · off") { room(RoomArguments(light = lightsOff, isDisabled = true)) },
        LabelledState("disabled · on") { room(RoomArguments(light = oneLightOn, isDisabled = true)) },
        LabelledState(
            "disabled · tapped",
        ) { room(RoomArguments(light = oneLightOn, isDisabled = true, isTapped = true)) },
        LabelledState("edit mode") { room(RoomArguments(light = oneLightOn, isEditing = true)) },
        LabelledState(
            "edit mode · hidden",
        ) { room(RoomArguments(light = lightsOff, isEditing = true, isHidden = true)) },
        LabelledState("42 characters") { room(RoomArguments(name = LONG_NAME_GERMAN, light = oneLightOn)) },
        LabelledState("40 characters") { room(RoomArguments(name = LONG_NAME_ENGLISH, light = lightsOff)) },
        LabelledState("one word") { room(RoomArguments(name = ONE_WORD_ROOM, light = allLightsOn)) },
    )

/** What one room card or tile specimen shows. */
private data class RoomArguments(
    val light: RoomLight?,
    val name: String = ROOM,
    val temperature: Double? = ROOM_TEMPERATURE,
    val isPressed: Boolean = false,
    val isLightPressed: Boolean = false,
    val isPending: Boolean = false,
    val isError: Boolean = false,
    val isDisabled: Boolean = false,
    val isTapped: Boolean = false,
    val isEditing: Boolean = false,
    val isHidden: Boolean = false,
)

internal val roomCardUnresolved =
    pagedEntry(
        name = "roomCardUnresolved",
        states = roomStates { CatalogRoomCard(it) },
        perPage = 8,
    )

internal val roomTileUnresolved =
    pagedEntry(
        name = "roomTileUnresolved",
        states = roomStates { CatalogRoomTile(it) },
        perPage = 8,
    )

@Composable
private fun CatalogRoomCard(arguments: RoomArguments) {
    val backdrop = rememberRoomBackdrop()
    AppTheme(backdrop = backdrop) {
        RoomCardContent(
            name = arguments.name,
            backdrop = backdrop,
            temperature = arguments.temperature,
            light = arguments.light,
            condition = arguments.condition(),
            message = rememberCardMessage(initial = arguments.message()),
            onOpen = {},
            onToggleLight = {},
            onEdit = {},
            modifier = Modifier.width(roomCardWidth(windowWidth())),
            isEditing = arguments.isEditing,
            isHidden = arguments.isHidden,
            interactionSource = arguments.pressedIf(arguments.isPressed),
            discInteractionSource = arguments.pressedIf(arguments.isLightPressed),
        )
    }
}

@Composable
private fun CatalogRoomTile(arguments: RoomArguments) {
    val backdrop = rememberRoomBackdrop()
    AppTheme(backdrop = backdrop) {
        RoomTileContent(
            name = arguments.name,
            backdrop = backdrop,
            temperature = arguments.temperature,
            light = arguments.light,
            condition = arguments.condition(),
            message = rememberCardMessage(initial = arguments.message()),
            onOpen = {},
            onToggleLight = {},
            onEdit = {},
            modifier = Modifier.width(tileWidth()),
            isEditing = arguments.isEditing,
            isHidden = arguments.isHidden,
            interactionSource = arguments.pressedIf(arguments.isPressed),
            discInteractionSource = arguments.pressedIf(arguments.isLightPressed),
        )
    }
}

// Half the grid, as in All rooms; the whole width from the font scale with one column.
@Composable
private fun tileWidth(): Dp {
    val inner = windowWidth() - Spacing.screenMargin * 2
    return if (TextStyles.fontScale >= TextStyles.scaleOneColumn) inner else (inner - Spacing.cardGap) / 2
}

private fun RoomArguments.condition(): CardCondition =
    roomLightCondition(light = light, isPending = isPending, isError = isError, isDisabled = isDisabled)

@Composable
private fun RoomArguments.message(): String? = if (isTapped) stringResource(R.string.card_not_connected) else null

@Composable
private fun RoomArguments.pressedIf(pressed: Boolean): MutableInteractionSource =
    if (pressed) rememberPressed() else remember { MutableInteractionSource() }
