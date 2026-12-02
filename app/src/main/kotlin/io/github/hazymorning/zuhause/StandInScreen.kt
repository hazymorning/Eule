package io.github.hazymorning.zuhause

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.state.MessageState

/** The place of a tab whose screen is not in this build yet. */
@Composable
fun StandInScreen(title: String, glyph: Glyph, onBack: () -> Unit, contentPadding: PaddingValues) {
    HeaderList(header = { ScreenHeader(title = title, onBack = onBack) }, contentPadding = contentPadding) {
        item {
            MessageState(
                glyph = glyph,
                title = title,
                message = stringResource(R.string.stand_in_message),
            )
        }
    }
}
