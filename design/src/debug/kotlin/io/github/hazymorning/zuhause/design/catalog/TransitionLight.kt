package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.round
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.RoomLightBar
import io.github.hazymorning.zuhause.design.component.scaledIconSize
import androidx.compose.ui.geometry.lerp as lerpGeometry
import androidx.compose.ui.graphics.lerp as lerpColour
import androidx.compose.ui.util.lerp as lerpFloat

/**
 * The room-light disc becoming the bar (foundations 12.4.3): the bar's icon moves from the disc's
 * centre to its own, its clip runs from the disc to the bar's bounds, radius 32 to 20, its container
 * from the disc's to the bar's, and its details fade in with the content.
 */
@Composable
internal fun MorphingLight(frame: StillFrame, isOnImage: Boolean, places: StillPlaces) {
    val bar = places.bar
    if (bar == Rect.Zero) return
    val density = LocalDensity.current
    val palette = AppTheme.palette
    val progress = frame.progress
    val icon = with(density) { scaledIconSize(IconSizes.wide).toPx() }
    val morph = with(density) { morph(frame = frame, bar = bar, icon = icon) }
    val discOff = if (isOnImage) FixedColours.imageControl else palette.surface
    // Lit at both ends; off, from the disc's own container to the bar's.
    val container =
        if (oneLightOn.isOn) null else lerpColour(start = discOff, stop = palette.surface, fraction = progress)
    Box(
        Modifier
            .offset { (bar.topLeft + morph.shift).round() }
            .size(with(density) { DpSize(width = bar.width.toDp(), height = bar.height.toDp()) })
            .graphicsLayer {
                clip = true
                shape = RoundRectShape(morph.clip)
            },
    ) {
        RoomLightBar(
            light = oneLightOn,
            onToggle = {},
            onBrightnessChange = {},
            onBrightnessChangeFinished = {},
            onEdit = null,
            modifier = Modifier.fillMaxSize(),
            containerColour = container?.let { colour -> { colour } },
            detailAlpha = { Motion.roomContentFade.valueAt(progress) },
        )
    }
}

/** The morph at a frame: the bar's [shift] from its place and its [clip], in the bar's own pixels. */
private data class Morph(val shift: Offset, val clip: RoundRect)

private fun Density.morph(frame: StillFrame, bar: Rect, icon: Float): Morph {
    val size = Sizes.roomLightDisc.toPx()
    val inset = Spacing.s5.toPx()
    val discOrigin = Offset(x = frame.card.right - inset - size, y = frame.card.top + inset)
    val disc = Rect(offset = discOrigin, size = Size(width = size, height = size))
    val barIcon = Offset(x = bar.left + inset + icon / 2, y = bar.center.y)
    val shift = lerpGeometry(start = disc.center - barIcon, stop = Offset.Zero, fraction = frame.progress)
    val bounds = lerpGeometry(start = disc, stop = bar, fraction = frame.progress)
    val radius = lerpFloat(start = size / 2, stop = Radii.card.toPx(), fraction = frame.progress)
    return Morph(
        shift = shift,
        clip = RoundRect(rect = bounds.translate(-(bar.topLeft + shift)), cornerRadius = CornerRadius(radius)),
    )
}
