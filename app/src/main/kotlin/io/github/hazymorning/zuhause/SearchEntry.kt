package io.github.hazymorning.zuhause

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.search.SearchScreen
import io.github.hazymorning.zuhause.search.searchUiState

/**
 * Search on its key: what is typed stays while a room it found is open, and its results follow the home's state, so
 * a card found switches in place. A room found opens over it, and Back returns to the results.
 */
@Composable
fun SearchEntry(app: App, backStack: NavBackStack<NavKey>) {
    val query = rememberTextFieldState()
    val more = stringResource(R.string.room_more_name)
    val appState by app.state.collectAsStateWithLifecycle()
    val typed = query.text.toString()
    val state =
        remember(key1 = appState, key2 = typed, key3 = more) {
            searchUiState(state = appState, query = typed, moreName = more)
        }
    val add = rememberAdd(backStack)
    val keyboard = LocalSoftwareKeyboardController.current
    SearchScreen(
        query = query,
        state = state,
        onBack = { backStack.remove(SearchKey) },
        onOpenRoom = { room ->
            keyboard?.hide()
            add(RoomKey(room))
            app.countUse(room)
        },
        onSend = app::send,
    )
}
