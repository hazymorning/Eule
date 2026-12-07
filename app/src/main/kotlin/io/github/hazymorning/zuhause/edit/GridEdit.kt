package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.design.edit.DragScroll

/**
 * What an editable grid does: whether edit mode is open ([isEditing]), what a tap, a drop and a drop on the edit bar
 * do there from [actions]; [label] names a card for TalkBack, and [scroll] is the list that scrolls under a card being
 * moved. Its cards wear a grip in their top end corner unless it [hasGrips] not, as a source's tile does not: a touch
 * there picks a card up at once. A grid that is a section of its page ([zone], by the section's key) takes cards
 * carried over from the page's other sections and lets its own be carried to them ([CardTransfer]).
 */
data class GridEdit<K : Any>(
    val isEditing: Boolean,
    val actions: GridActions<K>,
    val label: (K) -> String,
    val scroll: DragScroll? = null,
    val hasGrips: Boolean = true,
    val zone: Any? = null,
)
