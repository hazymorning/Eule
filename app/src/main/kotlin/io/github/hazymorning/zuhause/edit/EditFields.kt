package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import io.github.hazymorning.zuhause.design.control.TextField

/**
 * The name of a card or room to change: it is renamed once the keyboard's Done is pressed or the sheet closes, if it
 * changed. Emptied, it shows [automatic], which the subject then takes again. With a [label], it is a row of a group,
 * the label at its start and the name typed at its end.
 */
@Composable
internal fun NameField(name: String, automatic: String, label: String? = null, onRename: (String) -> Unit) {
    val field = rememberTextFieldState(name)
    val rename by rememberUpdatedState(onRename)
    val focus = LocalFocusManager.current
    val apply = {
        val typed = field.text.toString().trim()
        if (typed != name) rename(typed)
    }
    val latest by rememberUpdatedState(apply)
    DisposableEffect(Unit) { onDispose { latest() } }
    TextField(
        state = field,
        placeholder = automatic,
        keyboardOptions =
        KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        onImeAction = {
            apply()
            focus.clearFocus()
        },
        label = label,
    )
}
