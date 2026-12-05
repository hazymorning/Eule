package io.github.hazymorning.zuhause.edit

/**
 * What a tap, a drop and a drop on the edit bar do in edit mode to the cards or rooms of one grid; a drop names the
 * two it now lies between. Without [onMove] the grid's order stays as it is, and without [onRemove] nothing of it is
 * taken off its page by setting it down on the bar.
 */
data class GridActions<K : Any>(
    val onTap: (K) -> Unit = {},
    val onMove: ((item: K, before: K?, after: K?) -> Unit)? = null,
    val onRemove: ((K) -> Unit)? = null,
)
