package io.github.hazymorning.zuhause.design.control

import android.graphics.Paint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Density
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A slider from 0 to 1 as Home Assistant's control slider draws it: a 40 dp bar whose fill is the value, with a short
 * handle line inside the fill's end; the colour-temperature track is its gradient with a light handle line. A tap sets
 * the value where it lands; a drag starts once the finger moved sideways past the touch slop, more sideways than up
 * or down, so a scroll over it scrolls. A [isProtected] slider (speaker volume) moves only after a still hold, and then
 * by as much as the finger moves; a shorter touch calls [onShortTouch] so the screen can say how. The value follows
 * the finger at once and moves to any other value, such as a change reported from elsewhere. An [isEmpty] slider
 * shows neither fill nor handle: a light that is off. [description] names it for TalkBack and [valueText] says its
 * value.
 */
@Composable
public fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    description: String,
    valueText: String,
    modifier: Modifier = Modifier,
    onValueChangeFinished: () -> Unit = {},
    track: SliderTrack = SliderTrack.Level,
    isProtected: Boolean = false,
    onShortTouch: () -> Unit = {},
    isEnabled: Boolean = true,
    isEmpty: Boolean = false,
) {
    val colours = Zuhause.colours
    var isDragging by remember { mutableStateOf(false) }
    val shown = remember { Animatable(value) }
    LaunchedEffect(value, isDragging) {
        if (isDragging) shown.snapTo(value) else shown.animateTo(value, Motion.state())
    }
    val fill by animateColorAsState(if (isEnabled) colours.accent else colours.inkMuted, Motion.state(), label = "fill")
    val presence by animateFloatAsState(if (isEmpty) 0f else 1f, Motion.state(), label = "presence")
    val drag =
        Modifier.sliderDrag(
            value = value,
            isProtected = isProtected,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            onShortTouch = onShortTouch,
            onDragging = { isDragging = it },
        )
    val adjust =
        Modifier.semantics {
            setProgress { target ->
                onValueChange(target.coerceIn(minimumValue = 0f, maximumValue = 1f))
                onValueChangeFinished()
                true
            }
        }
    val input = if (isEnabled) drag.then(adjust) else Modifier
    // TalkBack reaches the slider by itself, also on a card that opens a sheet.
    val meaning =
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = description
            stateDescription = valueText
            progressBarRangeInfo = ProgressBarRangeInfo(current = value, range = 0f..1f)
        }
    val well = colours.iconWell
    val handle = colours.onAccent
    Spacer(
        modifier =
        modifier
            .fillMaxWidth()
            .height(Sizes.slider)
            .then(input)
            .then(meaning)
            .drawBar(
                value = { if (isDragging) value else shown.value },
                track = track,
                colours = BarColours(well = well, fill = { fill }, handle = handle),
                presence = { presence },
            ),
    )
}

// What a bar is drawn in: its well, its fill, read as it is drawn, and its handle line.
private data class BarColours(val well: Color, val fill: () -> Color, val handle: Color)

// The bar with its fill up to [value] and the handle line inside the fill's end, or the colour-temperature gradient
// with a light handle line; [presence] fades the fill and the handle line in and out. Both are read as it is drawn.
private fun Modifier.drawBar(
    value: () -> Float,
    track: SliderTrack,
    colours: BarColours,
    presence: () -> Float,
): Modifier =
    drawWithCache {
        val radius = CornerRadius(Radii.segment.toPx().coerceAtMost(size.height / 2))
        val bar = Path().apply { addRoundRect(RoundRect(rect = size.toRect(), cornerRadius = radius)) }
        onDrawBehind {
            val centre = handleCentre(value = value(), width = size.width)
            when (track) {
                SliderTrack.Level -> {
                    clipPath(bar) {
                        drawRect(colours.well)
                        drawFill(
                            end = centre + handleInset(),
                            colour = colours.fill(),
                            radius = radius,
                            alpha = presence(),
                        )
                    }
                    drawHandle(centre = centre, colour = colours.handle, alpha = presence())
                }

                SliderTrack.Kelvin -> {
                    clipPath(bar) { drawRect(kelvinGradient) }
                    drawLitHandle(centre = centre)
                }
            }
        }
    }

/** How far the handle line's centre stays from the end of the fill, and so from either end of the bar. */
internal fun Density.handleInset(): Float = (Sizes.sliderHandleMargin + Sizes.sliderHandle / 2).toPx()

// Where the handle line's centre sits for [value] on a bar [width] wide.
private fun DrawScope.handleCentre(value: Float, width: Float): Float =
    handleInset() + (width - handleInset() * 2).coerceAtLeast(minimumValue = 0f) * value

private val kelvinGradient =
    Brush.horizontalGradient(
        0f to FixedColours.kelvinWarm,
        FixedColours.kelvinMiddleStop to FixedColours.kelvinMiddle,
        1f to FixedColours.kelvinDaylight,
    )

// The fill up to [end], its end rounded as the bar is; the bar's outline clips its start.
private fun DrawScope.drawFill(end: Float, colour: Color, radius: CornerRadius, alpha: Float) {
    drawRoundRect(
        color = colour,
        topLeft = Offset(x = end - size.width, y = 0f),
        size = size,
        cornerRadius = radius,
        alpha = alpha,
    )
}

private fun DrawScope.drawHandle(centre: Float, colour: Color, alpha: Float) {
    val width = Sizes.sliderHandle.toPx()
    val length = size.height * Sizes.sliderHandleLength
    drawRoundRect(
        color = colour,
        topLeft = Offset(x = centre - width / 2, y = (size.height - length) / 2),
        size = Size(width = width, height = length),
        cornerRadius = CornerRadius(width / 2),
        alpha = alpha,
    )
}

// The colour-temperature handle: a light line lifted off the light end of the track by a soft shadow.
private fun DrawScope.drawLitHandle(centre: Float) {
    val width = Sizes.sliderHandle.toPx()
    val length = size.height * Sizes.sliderHandleLength
    val top = (size.height - length) / 2
    val shadow = FixedColours.thumbShadow.toArgb()
    drawIntoCanvas { canvas ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = FixedColours.kelvinHandle.toArgb()
        paint.setShadowLayer(Sizes.sliderHandleShadow.toPx() / 2, 0f, Sizes.hairline.toPx(), shadow)
        val radius = width / 2
        canvas.nativeCanvas.drawRoundRect(centre - radius, top, centre + radius, top + length, radius, radius, paint)
    }
}
