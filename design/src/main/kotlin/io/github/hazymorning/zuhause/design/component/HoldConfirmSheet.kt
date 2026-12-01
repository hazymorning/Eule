package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The way to a lock, garage door or gate without the hold (components 7.13): it asks "Unlock Front
 * Door Lock?" and [command] is the main button. When the lock needs a code, [code] holds it (a
 * hidden number field, focused first) and the button waits until it is not empty.
 */
@Composable
public fun HoldConfirmSheet(
    name: String,
    room: String?,
    @DrawableRes icon: Int,
    command: HoldCommand,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    code: TextFieldState? = null,
) {
    val (question, button) =
        when (command) {
            HoldCommand.Unlock -> R.string.sheet_confirm_unlock to R.string.sheet_unlock
            HoldCommand.Lock -> R.string.sheet_confirm_lock to R.string.sheet_lock
            HoldCommand.Open -> R.string.sheet_confirm_open to R.string.sheet_open
            HoldCommand.Close -> R.string.sheet_confirm_close to R.string.sheet_close
        }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        SheetHead(icon = icon, name = name, subLine = room)
        AppText(
            text = stringResource(question, name),
            style = TextStyles.body,
            colour = AppTheme.palette.onSurface,
            modifier = Modifier.fillMaxWidth(),
        )
        if (code != null) {
            Field(
                state = code,
                placeholder = stringResource(R.string.sheet_code_placeholder),
                modifier = Modifier.padding(top = Spacing.s4),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                isFocusedFirst = true,
                isSecret = true,
            )
        }
        MainButton(
            text = stringResource(button),
            onTap = onConfirm,
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.s6),
            isEnabled = code == null || code.text.isNotEmpty(),
        )
        QuietButton(text = stringResource(R.string.app_cancel), onTap = onCancel, fill = false)
    }
}
