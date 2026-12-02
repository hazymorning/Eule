package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey

/**
 * Home in edit mode: the favourites and the rooms move and leave Home, the removed ones come back, and Add card, New
 * room and Reset open their sheets.
 */
data class HomeEdit(
    val bar: EditBar = EditBar(),
    val favourites: GridActions<CardKey> = GridActions(),
    val rooms: GridActions<RoomId> = GridActions(),
    val onRestoreFavourite: (CardKey) -> Unit = {},
    val onRestoreRoom: (RoomId) -> Unit = {},
    val onAddCard: () -> Unit = {},
    val onNewRoom: () -> Unit = {},
    val onReset: () -> Unit = {},
)
