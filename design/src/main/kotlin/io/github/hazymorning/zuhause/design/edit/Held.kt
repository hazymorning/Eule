package io.github.hazymorning.zuhause.design.edit

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

/**
 * What a finger holds in edit mode, kept apart from its page to be drawn over everything on the screen: a card picked
 * up draws into it in place of where it lies ([heldApart]), and [HeldOverlay], which lies over the dock, draws it
 * where the card is. So a card leaves its grid whole on its way to the edit bar, over the page's other parts and over
 * the dock. What the card draws is kept by reference, not copied, so it shows as the card changes.
 */
@Stable
public class Held internal constructor(internal val layer: GraphicsLayer) {
    // Whose card the layer holds, none while nothing is held, and where that card lies in the root.
    internal var holder: Any? by mutableStateOf(null)
    internal var at: Offset by mutableStateOf(Offset.Zero)
}

/** A [Held] for what edit mode picks up, kept while the composition lasts. */
@Composable
public fun rememberHeld(): Held {
    val layer = rememberGraphicsLayer()
    return remember(layer) { Held(layer) }
}

/** Where what a finger holds is kept to be drawn over the screen; null where nothing draws it there. */
public val LocalHeld: ProvidableCompositionLocal<Held?> = staticCompositionLocalOf { null }

/**
 * A card that a finger can pick up: while it [isHeld], it is drawn over the screen ([LocalHeld]) in place of where it
 * lies, and follows its place there. Where nothing is kept to be drawn so, it is drawn where it lies as ever.
 */
@Composable
public fun Modifier.heldApart(isHeld: Boolean): Modifier {
    val held = LocalHeld.current ?: return this
    val card = remember { HeldCard() }
    DisposableEffect(held, isHeld) {
        if (isHeld) {
            card.placed?.takeIf { it.isAttached }?.let { held.at = it.positionInRoot() }
            held.holder = card
        }
        onDispose { if (held.holder === card) held.holder = null }
    }
    return onGloballyPositioned { coordinates ->
        card.placed = coordinates
        if (held.holder === card) held.at = coordinates.positionInRoot()
    }
        .drawWithContent {
            if (held.holder === card) held.layer.record { this@drawWithContent.drawContent() } else drawContent()
        }
}

// A card that can be held, and where it was last placed.
private class HeldCard {
    var placed: LayoutCoordinates? = null
}

/**
 * Draws what a finger holds ([held]) over all that lies under this, which fills its place and takes no touch: the
 * screens and the dock.
 */
@Composable
public fun HeldOverlay(held: Held, modifier: Modifier = Modifier) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    Spacer(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
            .drawBehind {
                if (held.holder != null) {
                    val at = held.at - origin
                    translate(left = at.x, top = at.y) { drawLayer(held.layer) }
                }
            },
    )
}
