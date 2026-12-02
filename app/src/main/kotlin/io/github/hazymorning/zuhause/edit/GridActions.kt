package io.github.hazymorning.zuhause.edit

/**
 * What a tap, a drop and the remove badge do in edit mode to the cards or rooms of one grid; a drop names the two it
 * now lies between. Without [onMove] the grid's order stays as it is, without [onRemove] its cards wear no badge.
 */
data class GridActions<K : Any>(
    val onTap: (K) -> Unit = {},
    val onMove: ((item: K, before: K?, after: K?) -> Unit)? = null,
    val onRemove: ((K) -> Unit)? = null,
)
