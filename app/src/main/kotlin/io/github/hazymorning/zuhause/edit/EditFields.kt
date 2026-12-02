package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.ChipTone
import io.github.hazymorning.zuhause.design.control.TextField
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.RoomId

/** A part of an edit sheet under its [label]. */
@Composable
internal fun Field(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.label)) {
        SectionHeader(title = label)
        content()
    }
}

/**
 * The name of a card or room to change: it is renamed once the keyboard's Done is pressed or the sheet closes, if it
 * changed. Emptied, it shows [automatic], which the subject then takes again.
 */
@Composable
internal fun NameField(name: String, automatic: String, onRename: (String) -> Unit) {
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
    )
}

/** The rooms a card can move to as chips, the one it is in filled; [more] names More. */
@Composable
internal fun RoomChoices(
    rooms: List<CardEditUiState.Room>,
    selected: RoomId?,
    more: String,
    onSelect: (RoomId) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.buttons),
        verticalArrangement = Arrangement.spacedBy(Spacing.buttons),
    ) {
        rooms.forEach { room ->
            Chip(
                text = room.name ?: more,
                onTap = { if (room.id != selected) onSelect(room.id) },
                tone = if (room.id == selected) ChipTone.Solid else ChipTone.Quiet,
            )
        }
    }
}
