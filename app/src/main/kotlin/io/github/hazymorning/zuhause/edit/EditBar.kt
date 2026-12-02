package io.github.hazymorning.zuhause.edit

/** Edit mode as a screen shows it: whether it is on, whether Undo has a step to take back, and the ways in and out. */
data class EditBar(
    val isEditing: Boolean = false,
    val canUndo: Boolean = false,
    val onEdit: () -> Unit = {},
    val onDone: () -> Unit = {},
    val onUndo: () -> Unit = {},
)
