package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * Whether to keep what changed in edit mode, asked as it ends any other way than by Done ([SheetKey.LeaveEdit]): Keep
 * ends it as Done does, Discard brings back all as it was when it began, and either goes on to the tab chosen, if any,
 * and ends with [onDone]. Closing the sheet instead keeps edit mode on, and all that changed in it.
 */
@Composable
internal fun leaveEditPage(app: App, key: SheetKey.LeaveEdit, onDone: () -> Unit): EditPage {
    val editMode = app.editMode
    val leave = { isKept: Boolean ->
        if (isKept) app.keepEdits(editMode) else app.discardEdits(editMode)
        editMode.next = key.tab
        onDone()
    }
    return EditPage(title = stringResource(R.string.edit_leave_heading), subtitle = null) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
            Text(
                text = stringResource(R.string.edit_leave_body),
                style = Zuhause.type.body,
                colour = Zuhause.colours.textPrimary,
            )
            WideButton(text = stringResource(R.string.edit_leave_keep), onTap = { leave(true) })
            WideButton(text = stringResource(R.string.edit_leave_discard), onTap = { leave(false) }, isQuiet = true)
        }
    }
}
