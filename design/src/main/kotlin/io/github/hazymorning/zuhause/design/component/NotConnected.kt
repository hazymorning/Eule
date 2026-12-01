package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Strokes

/**
 * Set by a details sheet while the connection is not Connected (components 8.4): its controls draw
 * in the disabled roles, and a tap on one sends nothing and is refused through this message, which
 * the sheet head's sub-line shows ("Not connected") with `Haptics.notConnected`.
 */
internal val LocalNotConnected = staticCompositionLocalOf<CardMessage?> { null }

/**
 * A details sheet's [head] and [controls]: while [isDisabled] the controls are refused through a
 * message that [head] shows in place of its sub-line for `Timing.stateLineDwell`.
 */
@Composable
internal fun DetailsSheetContent(
    isDisabled: Boolean,
    head: @Composable (message: String?) -> Unit,
    controls: @Composable () -> Unit,
) {
    val message = rememberCardMessage()
    head(message.text)
    CompositionLocalProvider(LocalNotConnected provides message.takeIf { isDisabled }) { controls() }
}

/**
 * The `Strokes.hairline` inner outline in `hairline` that a lit sheet control carries (a selected
 * choice tile, a toggle row that is on, a slab), so its extent shows on `surfaceSheet` (components 8.1, 8.4).
 */
@Composable
internal fun Modifier.litHairline(isShown: Boolean, radius: Dp): Modifier {
    if (!isShown) return this
    val colour = AppTheme.palette.hairline
    return drawWithContent {
        drawContent()
        drawOutline(colour = colour, width = Strokes.hairline, radius = radius)
    }
}
