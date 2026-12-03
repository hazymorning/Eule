package io.github.hazymorning.zuhause.edit

/**
 * What a tap and a drop do in edit mode to the cards or rooms of one grid; a drop names the two it now lies between.
 * Without [onMove] the grid's order stays as it is.
 */
data class GridActions<K : Any>(
    val onTap: (K) -> Unit = {},
    val onMove: ((item: K, before: K?, after: K?) -> Unit)? = null,
)
