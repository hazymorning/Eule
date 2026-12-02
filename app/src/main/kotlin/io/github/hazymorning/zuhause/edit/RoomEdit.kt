package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.layout.CardKey

/**
 * A room in edit mode: its cards move within their sections and leave the room, the removed ones come back, a tap on
 * its head opens its sheet.
 */
data class RoomEdit(
    val bar: EditBar = EditBar(),
    val cards: GridActions<CardKey> = GridActions(),
    val onRestore: (CardKey) -> Unit = {},
    val onRoom: () -> Unit = {},
    val onAddCard: () -> Unit = {},
    val onReset: () -> Unit = {},
)
