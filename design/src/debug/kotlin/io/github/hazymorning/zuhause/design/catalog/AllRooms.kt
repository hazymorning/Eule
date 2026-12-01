package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.component.AllRoomsGrid
import io.github.hazymorning.zuhause.design.component.RoomTile
import io.github.hazymorning.zuhause.design.component.roomTileHeight
import io.github.hazymorning.zuhause.design.palette.Backdrop

internal val allRoomsGrid =
    pagedEntry(
        name = "allRoomsGrid",
        states =
        listOf(
            LabelledState("by level") { Grid(levels = true) },
            LabelledState("no levels") { Grid(levels = false) },
        ),
        perPage = 1,
    )

@Composable
private fun Grid(levels: Boolean) {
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
        AllRoomsGrid(heading = "All rooms", levels = grouped, key = { it }) { index -> GridTile(index, first) }
    }
}

// Room 7 is More: no temperature, no lights.
@Composable
private fun GridTile(index: Int, first: Backdrop) {
    val isMore = index == MORE
    RoomTile(
        name = if (isMore) "More" else sampleRooms[index % sampleRooms.size],
        backdrop = if (index == 0) first else generatedRoom(index),
        temperature = if (isMore) null else ROOM_TEMPERATURE - index,
        light = if (isMore) null else listOf(oneLightOn, lightsOff, lightsOff)[index % 3],
        onOpen = {},
        onToggleLight = {},
        onEdit = {},
    )
}

// Tall enough for eight tiles and three headings in one column.
private const val GRID_HEIGHT_IN_TILES = 10

private const val MORE = 7
