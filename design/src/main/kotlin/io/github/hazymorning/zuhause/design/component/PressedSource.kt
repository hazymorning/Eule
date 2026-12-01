package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset

/** True only in the catalog, which holds the components under it pressed to show their pressed state. */
internal val LocalShowsPressed = staticCompositionLocalOf { false }

/** A component's own interaction source, held pressed where the catalog asks for it. */
@Composable
internal fun rememberInteractionSource(): MutableInteractionSource {
    val source = remember { MutableInteractionSource() }
    if (LocalShowsPressed.current) {
        LaunchedEffect(source) {
            // After a frame, once everything that draws the press is listening.
            withFrameNanos {}
            source.emit(PressInteraction.Press(Offset.Zero))
        }
    }
    return source
}
