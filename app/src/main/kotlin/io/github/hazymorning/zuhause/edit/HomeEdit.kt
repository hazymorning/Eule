package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.GroupId
import io.github.hazymorning.zuhause.layout.Section

/**
 * Home in edit mode ([isEditing]): its sections move by their headings ([onMoveSection], before another or to Home's
 * end), and a tap on a heading opens what changes the section ([onSection]); the place of a new section opens New
 * section ([onNewSection]). The rooms move and, set down on the edit bar, leave Home; a tap on one opens the room, as
 * always. The cards of the favourites ([favourites]) and of each section of the user's own ([own]) move within it and
 * from one such section into another ([onMoveCard], before a card there or at its end), leave it set down on the edit
 * bar, and open their sheets by a tap. Reset opens its sheet.
 */
data class HomeEdit(
    val isEditing: Boolean = false,
    val favourites: GridActions<CardKey> = GridActions(),
    val rooms: GridActions<RoomId> = GridActions(),
    val own: (GroupId) -> GridActions<CardKey> = { GridActions() },
    val onMoveCard: (card: CardKey, from: Section, to: Section, before: CardKey?) -> Unit = { _, _, _, _ -> },
    val onMoveSection: (section: Section, before: Section?) -> Unit = { _, _ -> },
    val onSection: (Section) -> Unit = {},
    val onNewSection: () -> Unit = {},
    val onReset: () -> Unit = {},
)
