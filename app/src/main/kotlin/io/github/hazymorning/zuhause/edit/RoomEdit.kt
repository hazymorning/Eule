package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.GroupId
import io.github.hazymorning.zuhause.layout.Section

/**
 * A room in edit mode ([isEditing]): its cards move within their sections, into another section ([onMoveCard], before
 * a card there or at its end) and, set down on the edit bar, leave the room's page; a tap opens a card's sheet. Its
 * sections move by their headings ([onMoveSection], before another section or to the page's end), and a tap on a
 * heading opens what changes the section ([onSection]); the place of a new section at the page's end opens New section
 * ([onNewSection]), the pencil at the room's top what changes the room itself ([onRoom]), and Reset its sheet.
 */
data class RoomEdit(
    val isEditing: Boolean = false,
    val cards: GridActions<CardKey> = GridActions(),
    val onMoveCard: (card: CardKey, section: GroupId, before: CardKey?) -> Unit = { _, _, _ -> },
    val onMoveSection: (section: GroupId, before: GroupId?) -> Unit = { _, _ -> },
    val onSection: (Section) -> Unit = {},
    val onNewSection: () -> Unit = {},
    val onRoom: () -> Unit = {},
    val onReset: () -> Unit = {},
)
