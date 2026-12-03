package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.edit.EditHeader
import io.github.hazymorning.zuhause.design.theme.Motion

/** A tab's head, [content], or in edit mode ([bar]) the edit head with Undo and Done, fading between. */
@Composable
fun EditableTabHeader(bar: EditBar, content: @Composable () -> Unit) {
    Crossfade(targetState = bar.isEditing, animationSpec = Motion.fade(), label = "header") { isEditing ->
        if (isEditing) TabEditHeader(bar = bar) else content()
    }
}

/** The head of a tab in edit mode: what it is now, then Undo and Done. A tab has no back. */
@Composable
fun TabEditHeader(bar: EditBar) {
    EditHeader(
        title = stringResource(R.string.edit_heading),
        canUndo = bar.canUndo,
        onUndo = bar.onUndo,
        onDone = bar.onDone,
    )
}
