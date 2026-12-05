package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.SectionForm

/**
 * Home in edit mode: the favourites and the rooms move, a tap opens the sheet of any of them, the hidden ones too, each
 * of the two sections takes the form chosen in its heading ([onForm]), and Add card, New room and Reset open their
 * sheets.
 */
data class HomeEdit(
    val bar: EditBar = EditBar(),
    val favourites: GridActions<CardKey> = GridActions(),
    val rooms: GridActions<RoomId> = GridActions(),
    val onForm: (Section, SectionForm) -> Unit = { _, _ -> },
    val onAddCard: () -> Unit = {},
    val onNewRoom: () -> Unit = {},
    val onReset: () -> Unit = {},
)
