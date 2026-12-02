package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.layout.CardKey

/** A room in edit mode: its cards move within their sections, a tap on its head opens its sheet. */
data class RoomEdit(
    val bar: EditBar = EditBar(),
    val cards: GridActions<CardKey> = GridActions(),
    val onRoom: () -> Unit = {},
    val onAddCard: () -> Unit = {},
    val onReset: () -> Unit = {},
)
