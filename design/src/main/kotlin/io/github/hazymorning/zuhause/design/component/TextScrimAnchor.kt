package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced

/**
 * Where a `TextScrim` is anchored: the top of the text block it protects, in px of the image it lies
 * over, measured at each layout. Until the text block is placed it is 0, so the whole image is at the
 * scrim's flat alpha.
 */
@Stable
internal class TextScrimAnchor {
    internal var image: LayoutCoordinates? = null

    var textTop: Float by mutableFloatStateOf(0f)
        internal set
}

/** On the layout the scrim of [anchor] is drawn in. */
internal fun Modifier.scrimImage(anchor: TextScrimAnchor): Modifier = onPlaced { anchor.image = it }

/** On the text block (name and state or meta line) the scrim of [anchor] protects. */
internal fun Modifier.scrimText(anchor: TextScrimAnchor): Modifier =
    onGloballyPositioned { text ->
        val image = anchor.image
        if (image != null && image.isAttached) anchor.textTop = image.localPositionOf(text, Offset.Zero).y
    }
