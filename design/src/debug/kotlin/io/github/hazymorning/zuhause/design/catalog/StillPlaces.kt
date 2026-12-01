package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.text.TextLayoutResult

/** Where the parts of one room transition still are, in the frame's pixels, as layout finds them. */
@Stable
internal class StillPlaces {
    var frame: LayoutCoordinates? = null
    var textTop by mutableFloatStateOf(0f)
    var headerName by mutableStateOf(Rect.Zero)
    var headerLines by mutableStateOf<TextLayoutResult?>(null)
    var bar by mutableStateOf(Rect.Zero)

    /** [coordinates]' bounds in the frame less the content's [rise]: the place at rest. */
    fun atRest(coordinates: LayoutCoordinates, rise: Float): Rect {
        val frame = frame?.takeIf { it.isAttached } ?: return Rect.Zero
        return frame.localBoundingBoxOf(coordinates, clipBounds = false).translate(Offset(x = 0f, y = -rise))
    }
}
