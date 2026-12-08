package io.github.hazymorning.zuhause.search

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.card.pageColumns
import io.github.hazymorning.zuhause.design.control.TextField
import io.github.hazymorning.zuhause.design.edit.rememberDragScroll
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.rememberSectionDrag
import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.coroutines.flow.filter

/**
 * Search, a tab of the bottom navigation where the user puts it there: under the tab's title its field, which takes
 * the focus as the tab opens, and under the head what the home holds of what is typed in [query], as it is typed
 * ([results]): rooms, which open ([onOpenRoom]), and the live cards of devices and scenes, which switch in place
 * ([onSend]). What is typed stays while a room it found is open and while another tab shows. Scrolling the results
 * puts the keyboard away.
 */
@Composable
fun SearchScreen(
    query: TextFieldState,
    results: SearchUiState,
    onOpenRoom: (RoomId) -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberDragScroll(rememberLazyListState())
    val list = scroll.list
    val drag = rememberSectionDrag<String>(scroll)
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(list) { snapshotFlow { list.isScrollInProgress }.filter { it }.collect { keyboard?.hide() } }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val parts = SearchParts(columns = pageColumns(maxWidth), drag = drag, onOpenRoom = onOpenRoom, onSend = onSend)
        val typed = query.text.toString()
        TitledList(
            title = stringResource(R.string.search_title),
            // Once the field has gone up with the title, the bar keeps what was typed in sight.
            line = typed.takeIf { it.isNotBlank() },
            contentPadding = contentPadding,
            scroll = scroll,
            // The field under the title as what it heads; the gap under the field is the list's, as under any head.
            below = {
                TextField(
                    state = query,
                    placeholder = stringResource(R.string.search_placeholder),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    isFocusedFirst = true,
                    modifier = Modifier.padding(horizontal = Spacing.page),
                )
            },
        ) {
            searchResults(typed = typed, state = results, parts = parts)
        }
    }
}
