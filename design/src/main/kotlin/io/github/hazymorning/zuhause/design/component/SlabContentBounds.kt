package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates

/**
 * Where the slab's icon, name and value (with its pending ring) lie in the slab, so the knob is not
 * drawn within `Spacing.s1` of them (components 8.1). Read in the draw phase only.
 */
@Stable
internal class SlabContentBounds {
    var slab: LayoutCoordinates? = null
    var icon: LayoutCoordinates? = null
    var name: LayoutCoordinates? = null
    var value: LayoutCoordinates? = null

    /** The bounds of what is placed, in the slab's own coordinates. */
    fun all(): List<Rect> {
        val slab = slab?.takeIf { it.isAttached } ?: return emptyList()
        return listOfNotNull(icon, name, value)
            .filter { it.isAttached && it.size.width > 0 }
            .map { slab.localBoundingBoxOf(it, clipBounds = false) }
    }
}
