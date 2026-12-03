package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.edit.EditTabHeader
import io.github.hazymorning.zuhause.design.theme.Motion

/** A tab's head, [content], or in edit mode ([bar]) the edit head with Undo, Done and what to do, fading between. */
@Composable
fun EditableTabHeader(bar: EditBar, content: @Composable () -> Unit) {
    Crossfade(targetState = bar.isEditing, animationSpec = Motion.fade(), label = "header") { isEditing ->
        if (isEditing) TabEditHeader(bar = bar) else content()
    }
}

/**
 * The head of a tab in edit mode, as Home's: what it is now, Undo and Done, and under them what to do there, [hint],
 * by default how to change and move things. A tab has no back.
 */
@Composable
fun TabEditHeader(bar: EditBar, hint: String = stringResource(R.string.edit_hint)) {
    EditTabHeader(
        title = stringResource(R.string.edit_heading),
        hint = hint,
        canUndo = bar.canUndo,
        onUndo = bar.onUndo,
        onDone = bar.onDone,
    )
}
