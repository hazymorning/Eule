package io.github.hazymorning.zuhause.lights

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.edit.rememberLightsEdit
import io.github.hazymorning.zuhause.sheet.LocalSheets

/** Lights on the app, live, with its edit mode. */
@Composable
fun LightsEntry(app: App, onBack: () -> Unit, contentPadding: PaddingValues) {
    val state by app.state.collectUiState(::lightsUiState)
    LightsScreen(
        state = state,
        onBack = onBack,
        onSend = app::send,
        contentPadding = contentPadding,
        edit = rememberLightsEdit(app, LocalSheets.current),
    )
}
