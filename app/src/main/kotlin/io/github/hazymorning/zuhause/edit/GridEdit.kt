package io.github.hazymorning.zuhause.edit

/**
 * What an editable grid does: whether edit mode is open ([isEditing]), what a tap, a drop and a drop on the edit bar
 * do there from [actions]; [label] names a card for TalkBack, and [scroll] is the list that scrolls under a card being
 * moved. Its cards wear a grip in their top end corner unless it [hasGrips] not, as a source's tile does not: a touch
 * there picks a card up at once.
 */
data class GridEdit<K : Any>(
    val isEditing: Boolean,
    val actions: GridActions<K>,
    val label: (K) -> String,
    val scroll: DragScroll? = null,
    val hasGrips: Boolean = true,
)
