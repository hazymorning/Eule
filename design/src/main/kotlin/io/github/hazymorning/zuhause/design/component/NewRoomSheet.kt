package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing

/**
 * A new room (components 7.18): a name and Create, which waits for a name that is not blank and not
 * [isDuplicate]. When the "More" room has room-word groups, [foundInMore] offers them as one-tap
 * rooms (name and card count); a tap calls [onCreateFound] with its index.
 */
@Composable
public fun NewRoomSheet(
    nameField: TextFieldState,
    isDuplicate: Boolean,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
    foundInMore: List<Pair<String, Int>> = emptyList(),
    onCreateFound: (Int) -> Unit = {},
) {
    Column(modifier.fillMaxWidth()) {
        SheetHead(icon = R.drawable.icon_add, name = stringResource(R.string.edit_new_room), subLine = null)
        NameAndCreate(
            nameField = nameField,
            error = if (isDuplicate) stringResource(R.string.edit_room_exists) else null,
            onCreate = onCreate,
        )
        if (foundInMore.isNotEmpty()) FoundInMore(found = foundInMore, onCreate = onCreateFound)
    }
}

/** A new group in [room] (components 7.18): a name and Create. */
@Composable
public fun NewGroupSheet(nameField: TextFieldState, room: String, onCreate: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        SheetHead(icon = R.drawable.icon_add, name = stringResource(R.string.edit_new_group), subLine = room)
        NameAndCreate(nameField = nameField, error = null, onCreate = onCreate)
    }
}

@Composable
private fun NameAndCreate(nameField: TextFieldState, error: String?, onCreate: () -> Unit) {
    val canCreate = nameField.text.isNotBlank() && error == null
    Field(
        state = nameField,
        placeholder = stringResource(R.string.edit_name_placeholder),
        error = error,
        keyboardOptions =
        KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        onImeAction = { if (canCreate) onCreate() },
        isFocusedFirst = true,
    )
    MainButton(
        text = stringResource(R.string.edit_create),
        onTap = onCreate,
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.s4),
        isLarge = true,
        isEnabled = canCreate,
        haptic = Haptics.undo,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoundInMore(found: List<Pair<String, Int>>, onCreate: (Int) -> Unit) {
    SheetSection(text = stringResource(R.string.edit_new_room_from_more))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        found.forEachIndexed { index, (name, count) ->
            QuietButton(
                text = stringResource(R.string.edit_new_room_from_more_choice, name, count),
                onTap = { onCreate(index) },
                haptic = Haptics.undo,
            )
        }
    }
}
