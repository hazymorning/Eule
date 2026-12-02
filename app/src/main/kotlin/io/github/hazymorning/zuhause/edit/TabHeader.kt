package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.edit.EditHeader
import io.github.hazymorning.zuhause.design.theme.Motion

/** A tab's header, [content], or in edit mode ([bar]) the edit header with back, Undo and Done, fading between. */
@Composable
fun TabHeader(bar: EditBar, onBack: () -> Unit, content: @Composable () -> Unit) {
    Crossfade(targetState = bar.isEditing, animationSpec = Motion.fade(), label = "header") { isEditing ->
        if (isEditing) TabEditHeader(bar = bar, onBack = onBack) else content()
    }
}

/** The header of a tab in edit mode: back, then Undo and Done. */
@Composable
fun TabEditHeader(bar: EditBar, onBack: () -> Unit) {
    EditHeader(
        title = stringResource(R.string.edit_tab_heading),
        canUndo = bar.canUndo,
        onUndo = bar.onUndo,
        onDone = bar.onDone,
        onBack = onBack,
    )
}
