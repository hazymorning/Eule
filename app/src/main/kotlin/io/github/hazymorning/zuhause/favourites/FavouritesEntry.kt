package io.github.hazymorning.zuhause.favourites

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.edit.rememberFavouritesEdit
import io.github.hazymorning.zuhause.sheet.LocalSheets

/** Favourites on the app, live, with its edit mode. */
@Composable
fun FavouritesEntry(app: App, onBack: () -> Unit, contentPadding: PaddingValues) {
    val state by app.state.collectUiState(::favouritesUiState)
    FavouritesScreen(
        state = state,
        onBack = onBack,
        onSend = app::send,
        contentPadding = contentPadding,
        edit = rememberFavouritesEdit(app, LocalSheets.current),
    )
}
