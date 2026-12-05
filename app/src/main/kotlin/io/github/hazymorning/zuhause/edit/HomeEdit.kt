package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.Section

/**
 * Home in edit mode ([isEditing]): the favourites and the rooms move and, set down on the edit bar, leave Home; a tap
 * on a favourite opens its sheet, a tap on a room the room, as always; the pencil in a section's heading opens what
 * changes the section ([onSection]), and Reset its sheet.
 */
data class HomeEdit(
    val isEditing: Boolean = false,
    val favourites: GridActions<CardKey> = GridActions(),
    val rooms: GridActions<RoomId> = GridActions(),
    val onSection: (Section) -> Unit = {},
    val onReset: () -> Unit = {},
)
