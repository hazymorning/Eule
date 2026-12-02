package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.control.TextField
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId

/**
 * Add card: every control of the home, searched by its name and its room, added with a tap to [room], or to the
 * favourites when it is null. A control that is there already says so; one that had no card gets one of its own.
 */
@Composable
internal fun addCardPage(app: App, room: RoomId?): EditPage {
    val state by app.state.collectUiState { addCardUiState(it, room) }
    val query = rememberTextFieldState()
    val more = stringResource(R.string.room_more_name)
    val target =
        if (room == null) {
            stringResource(R.string.edit_add_card_to_favourites)
        } else {
            stringResource(R.string.edit_add_card_to, state.target ?: more)
        }
    return EditPage(title = stringResource(R.string.edit_add_card), subtitle = target) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.controlGroup)) {
            TextField(
                state = query,
                placeholder = stringResource(R.string.edit_search),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
            Matches(
                entries = state.entries,
                query = query.text.toString().trim(),
                more = more,
                onAdd = { app.addCard(it, room) },
            )
        }
    }
}

// The entries whose name and room hold every word of [query], up to the most a sheet lists, then how many more.
@Composable
private fun Matches(entries: List<AddCardUiState.Entry>, query: String, more: String, onAdd: (ControlId) -> Unit) {
    val words = query.lowercase().split(' ').filter { it.isNotBlank() }
    val matches = entries.filter { entry -> words.all { it in "${entry.name} ${entry.room ?: more}".lowercase() } }
    val shown = matches.take(Counts.searchResults)
    val added = stringResource(R.string.edit_added)
    if (shown.isEmpty() && words.isNotEmpty()) Hint(stringResource(R.string.edit_no_match, query))
    if (shown.isNotEmpty()) {
        SettingsGroup(
            rows =
            shown.map { entry ->
                @Composable {
                    ListRow(
                        title = entry.name,
                        detail = if (entry.isHere) added else entry.room ?: more,
                        mark = if (entry.isHere) RowMark.Done else RowMark.None,
                        onTap = { onAdd(entry.control) }.takeIf { !entry.isHere },
                    )
                }
            },
        )
    }
    val rest = matches.size - shown.size
    if (rest > 0) Hint(pluralStringResource(id = R.plurals.edit_more_matches, count = rest, rest))
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = Zuhause.type.label, colour = Zuhause.colours.inkMuted)
}
