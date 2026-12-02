package io.github.hazymorning.zuhause.edit

/**
 * What an editable grid does: edit mode from [bar], what a tap and a drop do there from [actions]; [label] names a card
 * for TalkBack, and [scroll] is the list that scrolls under a card being moved.
 */
data class GridEdit<K : Any>(
    val bar: EditBar,
    val actions: GridActions<K>,
    val label: (K) -> String,
    val scroll: DragScroll? = null,
) {
    val isEditing: Boolean get() = bar.isEditing
}
