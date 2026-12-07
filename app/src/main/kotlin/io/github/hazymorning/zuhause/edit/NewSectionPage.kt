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
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.sheet.AddPlace
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/**
 * A section of the user's own, from the list behind Add or its place on the page: a name, then Create, which adds it
 * to the page [key] names, at a room's end or on Home before its weather, and turns the sheet to the list of what the
 * new section can hold, so that it fills at once.
 */
@Composable
internal fun newSectionPage(app: App, sheets: Sheets, key: SheetKey.NewSection): EditPage {
    val room = key.room
    val more = stringResource(R.string.room_more_name)
    val roomName by app.state.collectUiState { state -> room?.let { state.nameOf(it) ?: more } }
    val field = rememberTextFieldState()
    val name = field.text.toString().trim()
    val create = {
        if (name.isNotEmpty()) {
            val section =
                if (room == null) {
                    Section.Own(app.createHomeSection(name))
                } else {
                    Section.Group(app.createSection(room, name))
                }
            sheets.open(SheetKey.Add(AddPlace.Of(section)))
        }
    }
    return EditPage(title = stringResource(R.string.edit_new_section), subtitle = roomName ?: tabName(Tab.Home)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
            TextField(
                state = field,
                placeholder = stringResource(R.string.edit_name),
                keyboardOptions =
                KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                onImeAction = { create() },
                isFocusedFirst = true,
            )
            WideButton(text = stringResource(R.string.edit_create), onTap = create)
        }
    }
}
