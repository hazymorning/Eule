package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.GroupGripActions
import io.github.hazymorning.zuhause.design.component.GroupHeadingContent
import io.github.hazymorning.zuhause.design.component.RoomCard
import io.github.hazymorning.zuhause.design.component.RoomLight
import io.github.hazymorning.zuhause.design.component.RoomLightBarContent
import io.github.hazymorning.zuhause.design.component.RoomRow
import io.github.hazymorning.zuhause.design.component.ValueDragState
import io.github.hazymorning.zuhause.design.component.rememberCardMessage
import io.github.hazymorning.zuhause.design.component.rememberMoveState
import io.github.hazymorning.zuhause.design.component.roomLightCondition

internal val roomLightBar =
    pagedEntry(
        name = "roomLightBar",
        states =
        listOf(
            LabelledState("off") { Bar(lightsOff) },
            LabelledState("on · 1 of 3 · 75%") { Bar(oneLightOn) },
            LabelledState("on · 3 of 3 · 100%") { Bar(allLightsOn) },
            LabelledState("on · 1%") { Bar(RoomLight(on = 2, count = 3, brightness = 1)) },
            LabelledState("on · cannot set brightness") { Bar(RoomLight(on = 1, count = 2)) },
            LabelledState("one light · off") { Bar(singleLightOff) },
            LabelledState("pressed · off") { Bar(lightsOff, isPressed = true) },
            LabelledState("pressed · on") { Bar(oneLightOn, isPressed = true) },
            LabelledState("pending · on") { Bar(oneLightOn, isPending = true) },
            LabelledState("pending · off") { Bar(lightsOff, isPending = true) },
            LabelledState("error · off") { Bar(lightsOff, isError = true) },
            LabelledState("error · on") { Bar(oneLightOn, isError = true) },
            LabelledState("unavailable") { Bar(lightsUnavailable) },
            LabelledState("disabled · off") { Bar(lightsOff, isDisabled = true) },
            LabelledState("disabled · on") { Bar(oneLightOn, isDisabled = true) },
            LabelledState("disabled · tapped") { Bar(oneLightOn, isDisabled = true, isTapped = true) },
            LabelledState("dragging40") { Bar(oneLightOn, dragged = 0.4f) },
            LabelledState("draggingFromOff") { Bar(lightsOff, dragged = 0.12f) },
            LabelledState("edit mode") { Bar(oneLightOn, isEditing = true) },
        ),
        perPage = 10,
    )

@Suppress("LongParameterList") // One flag per state of components 4.6.
@Composable
private fun Bar(
    light: RoomLight,
    isPressed: Boolean = false,
    isPending: Boolean = false,
    isError: Boolean = false,
    isDisabled: Boolean = false,
    isTapped: Boolean = false,
    isEditing: Boolean = false,
    dragged: Float? = null,
) {
    val scope = rememberCoroutineScope()
    val condition = roomLightCondition(light = light, isPending = isPending, isError = isError, isDisabled = isDisabled)
    RoomLightBarContent(
        light = light,
        condition = condition,
        drag = remember { ValueDragState(scope = scope, initialDragged = dragged) },
        message = rememberCardMessage(initial = if (isTapped) stringResource(R.string.card_not_connected) else null),
        onToggle = {},
        onBrightnessChangeFinished = {},
        onEdit = {},
        isEditing = isEditing,
        interactionSource = if (isPressed) rememberPressed() else remember { MutableInteractionSource() },
    )
}

internal val roomRow =
    pagedEntry(
        name = "roomRow",
        states =
        listOf(
            LabelledState("one room") { Row(count = 1) },
            LabelledState("three rooms: the next card shows 80 dp") { Row(count = 3) },
            LabelledState("thirty rooms, at the start") { Row(count = 30) },
            LabelledState("edit mode · Living Room picked up, its slot after Kitchen") {
                Row(count = 3, isMoving = true)
            },
        ),
        perPage = 3,
    )

// A row of rooms in distinct generated hues; the first room takes the page's backdrop.
@Composable
private fun Row(count: Int, isMoving: Boolean = false) {
    val first = rememberRoomBackdrop()
    val rooms = List(count) { it }
    val list = rememberLazyListState()
    val move = rememberMoveState(list = list, canMove = { true }, slotAt = { _, _ -> null }, onDrop = { _, _ -> })
    if (isMoving) MoveStill(move = move, key = 0, slot = 1, by = DpOffset(x = MOVE_STILL_X, y = MOVE_STILL_Y))
    RoomRow(
        rooms = rooms,
        key = { it },
        modifier = Modifier.fullBleed(),
        state = list,
        move = move,
        isEditing = isMoving,
    ) { index ->
        RoomCard(
            name = sampleRooms[index % sampleRooms.size],
            backdrop = if (index == 0) first else generatedRoom(index),
            temperature = ROOM_TEMPERATURE - index,
            light = if (index % 2 == 0) oneLightOn else lightsOff,
            onOpen = {},
            onToggleLight = {},
            onEdit = {},
            isEditing = isMoving,
        )
    }
}

internal val groupHeading =
    pagedEntry(
        name = "groupHeading",
        states =
        listOf(
            LabelledState("rest") { Heading(name = "Lights") },
            LabelledState("two lines") { Heading(name = LONG_NAME_GERMAN + " und Flur") },
            LabelledState("edit mode") { Heading(name = "Music and TV", isEditing = true) },
            LabelledState("edit mode · two lines") { Heading(name = LONG_NAME_ENGLISH, isEditing = true) },
            LabelledState("renaming") { Heading(name = "Music and TV", isEditing = true, isRenaming = true) },
        ),
        perPage = 5,
    )

internal val sampleRooms =
    listOf("Living Room", "Kitchen", "Dining Room", "Bathroom", "Bedroom", "Office", "Kids Room", "Hallway")

/** A group heading with nothing behind its actions; [isRenaming] shows its field open. */
@Composable
internal fun Heading(name: String, isEditing: Boolean = false, isRenaming: Boolean = false) {
    GroupHeadingContent(
        name = name,
        isEditing = isEditing,
        onRename = {},
        grip = GroupGripActions(onPickUp = {}, onMove = {}, onDrop = {}),
        onMoveUp = {},
        onMoveDown = {},
        isRenamingFirst = isRenaming,
    )
}
