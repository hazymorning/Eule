package io.github.hazymorning.zuhause.design.component

import androidx.compose.ui.geometry.Offset

/** The caller's rules of a move: which keys move, the slot rule, and the drop. */
internal data class MoveRules(
    val canMove: (Any) -> Boolean = { false },
    val slotAt: (Any, Offset) -> Int? = { _, _ -> null },
    val onDrop: (Any, Int) -> Unit = { _, _ -> },
)
