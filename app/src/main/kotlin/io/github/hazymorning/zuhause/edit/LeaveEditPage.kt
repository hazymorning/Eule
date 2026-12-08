package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.sheet.SheetAction
import io.github.hazymorning.zuhause.design.sheet.SheetMessage
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * Whether to keep what changed in edit mode, asked as it ends any other way than by Done ([SheetKey.LeaveEdit]): Keep
 * ends it as Done does, Discard brings back all as it was when it began, and either goes on to the tab chosen, if any,
 * and ends with [onDone]. A pull down, a tap beside the sheet or the back gesture cancels instead: edit mode stays on,
 * and all that changed in it.
 */
@Composable
internal fun leaveEditPage(app: App, key: SheetKey.LeaveEdit, onDone: () -> Unit): EditPage {
    val editMode = app.editMode
    val leave = { isKept: Boolean ->
        if (isKept) app.keepEdits(editMode) else app.discardEdits(editMode)
        editMode.next = key.tab
        onDone()
    }
    return EditPage(
        title = stringResource(R.string.edit_leave_heading),
        subtitle = null,
        answers =
        listOf(
            SheetAction(text = stringResource(R.string.edit_leave_discard), onTap = { leave(false) }),
            SheetAction(text = stringResource(R.string.edit_leave_keep), onTap = { leave(true) }),
        ),
    ) {
        SheetMessage(stringResource(R.string.edit_leave_body))
    }
}
