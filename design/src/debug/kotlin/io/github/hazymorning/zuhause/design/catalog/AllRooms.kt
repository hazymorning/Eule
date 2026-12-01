package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import io.github.hazymorning.zuhause.design.component.AllRoomsGrid
import io.github.hazymorning.zuhause.design.component.RoomTile
import io.github.hazymorning.zuhause.design.component.rememberMoveState
import io.github.hazymorning.zuhause.design.component.roomTileHeight
import io.github.hazymorning.zuhause.design.palette.Backdrop

internal val allRoomsGrid =
    pagedEntry(
        name = "allRoomsGrid",
        states =
        listOf(
            LabelledState("by level") { Grid(levels = true) },
            LabelledState("no levels") { Grid(levels = false) },
            LabelledState("edit mode · Kitchen picked up, its slot after Bathroom") {
                Grid(levels = true, isMoving = true)
            },
        ),
        perPage = 1,
    )

@Composable
private fun Grid(levels: Boolean, isMoving: Boolean = false) {
    val first = rememberRoomBackdrop()
    val ground = listOf(0, 1, 2, 3)
    val upstairs = listOf(4, 5, 6)
    val grouped =
        if (levels) {
            listOf("Ground floor" to ground, "First floor" to upstairs, "Other rooms" to listOf(MORE))
        } else {
            listOf(null to ground + upstairs + MORE)
        }
    Box(Modifier.fullBleed().height(roomTileHeight() * GRID_HEIGHT_IN_TILES)) {
        val grid = rememberLazyGridState()
        val move = rememberMoveState(list = grid, canMove = { true }, slotAt = { _, _ -> null }, onDrop = { _, _ -> })
        if (isMoving) MoveStill(move = move, key = 1, slot = 3, by = DpOffset(x = MOVE_STILL_X, y = MOVE_STILL_Y))
        AllRoomsGrid(
            heading = "All rooms",
            levels = grouped,
            key = { it },
            state = grid,
            move = move,
            isEditing = isMoving,
        ) { index -> GridTile(index, first, isEditing = isMoving) }
    }
}

// Room 7 is More: no temperature, no lights.
@Composable
private fun GridTile(index: Int, first: Backdrop, isEditing: Boolean) {
    val isMore = index == MORE
    RoomTile(
        name = if (isMore) "More" else sampleRooms[index % sampleRooms.size],
        backdrop = if (index == 0) first else generatedRoom(index),
        temperature = if (isMore) null else ROOM_TEMPERATURE - index,
        light = if (isMore) null else listOf(oneLightOn, lightsOff, lightsOff)[index % 3],
        onOpen = {},
        onToggleLight = {},
        onEdit = {},
        isEditing = isEditing,
    )
}

// Tall enough for eight tiles and three headings in one column.
private const val GRID_HEIGHT_IN_TILES = 10

private const val MORE = 7
