package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.control.TextField
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.sheet.AddPlace
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/**
 * A room of the user's own, from the list behind Add on Home: a name no other room has, then Create, which adds it
 * after the rooms and turns the page to the list of what the new room's page can hold, so that it fills at once.
 */
@Composable
internal fun newRoomPage(app: App, sheets: Sheets): EditPage {
    val names by app.state.collectUiState(::roomNames)
    val field = rememberTextFieldState()
    val name = field.text.toString().trim()
    val isTaken = names.any { it.equals(name, ignoreCase = true) }
    val create = {
        if (name.isNotEmpty() && !isTaken) sheets.open(SheetKey.Add(AddPlace.Room(app.createRoom(name))))
    }
    return EditPage(title = stringResource(R.string.edit_new_room), subtitle = null) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
            TextField(
                state = field,
                placeholder = stringResource(R.string.edit_name),
                error = stringResource(R.string.edit_room_exists).takeIf { isTaken },
                keyboardOptions =
                KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                onImeAction = { create() },
                isFocusedFirst = true,
            )
            WideButton(text = stringResource(R.string.edit_create), onTap = create)
        }
    }
}
