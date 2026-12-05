package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.SectionForm

/**
 * A room in edit mode: its cards move within their sections, a tap opens a card's sheet, the hidden ones' too, each
 * section takes the form chosen in its heading ([onForm]), and Change name and picture ([onRoom]), Add card and Reset
 * open theirs.
 */
data class RoomEdit(
    val bar: EditBar = EditBar(),
    val cards: GridActions<CardKey> = GridActions(),
    val onForm: (Section, SectionForm) -> Unit = { _, _ -> },
    val onRoom: () -> Unit = {},
    val onAddCard: () -> Unit = {},
    val onReset: () -> Unit = {},
)
