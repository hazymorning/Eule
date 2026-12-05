package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.Section

/**
 * A room in edit mode ([isEditing]): its cards move within their sections and, set down on the edit bar, leave the
 * room's page; a tap opens a card's sheet; the pencil in a section's heading opens what changes the section
 * ([onSection]), the pencil at the room's top what changes the room itself ([onRoom]), and Reset its sheet.
 */
data class RoomEdit(
    val isEditing: Boolean = false,
    val cards: GridActions<CardKey> = GridActions(),
    val onSection: (Section) -> Unit = {},
    val onRoom: () -> Unit = {},
    val onReset: () -> Unit = {},
)
