package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey

/**
 * Home in edit mode: the favourites, the rooms and the bottom bar's [tabs] move, a tap opens the sheet of any of them,
 * the hidden ones too, and Add card, New room and Reset open their sheets.
 */
data class HomeEdit(
    val bar: EditBar = EditBar(),
    val favourites: GridActions<CardKey> = GridActions(),
    val rooms: GridActions<RoomId> = GridActions(),
    val tabs: List<ShownTab> = emptyList(),
    val tabActions: GridActions<Tab> = GridActions(),
    val onAddCard: () -> Unit = {},
    val onNewRoom: () -> Unit = {},
    val onReset: () -> Unit = {},
)
