package io.github.hazymorning.zuhause.design.control

import android.graphics.Paint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A slider from 0 to 1, as thin as its track; Compose widens its touch area to 48 dp. The thumb travels inside the
 * track's ends and never overhangs what is beside it. A tap sets the value where it lands; a drag starts once the
 * finger moved sideways past the touch slop, more sideways than up or down, so a scroll over it scrolls. A
 * [isProtected] slider (speaker volume) moves only after it was held for a moment, and then by as much as the finger
 * moves, so a hold far from the thumb does not jump it; a shorter touch calls [onShortTouch] so the screen can say
 * how. The thumb follows the finger at once and moves to any other value, such as one reported from elsewhere. The
 * ends tick under the finger. [description] names it for TalkBack and [valueText] says its value.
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
    trackHeight: Dp = Sizes.track,
    isProtected: Boolean = false,
    onShortTouch: () -> Unit = {},
    isEnabled: Boolean = true,
) {
    val colours = Zuhause.colours
    val fill by animateColorAsState(if (isEnabled) colours.accent else colours.inkMuted, Motion.state(), label = "fill")
    var isDragging by remember { mutableStateOf(false) }
    val shown = remember { Animatable(value) }
    LaunchedEffect(value, isDragging) {
        if (isDragging) shown.snapTo(value) else shown.animateTo(value, Motion.state())
    }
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
    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(trackHeight)
            .then(input)
            .then(meaning),
    ) {
        val radius = CornerRadius(size.height / 2)
        val thumb = thumbCentre(value = if (isDragging) value else shown.value, width = size.width)
        when (track) {
            SliderTrack.Level -> {
                drawRoundRect(color = colours.iconWell, cornerRadius = radius)
                drawRoundRect(color = fill, size = Size(width = thumb, height = size.height), cornerRadius = radius)
            }

            SliderTrack.Kelvin -> {
                drawRoundRect(brush = kelvinGradient, cornerRadius = radius)
            }
        }
        drawThumb(
            centre = Offset(x = thumb, y = size.height / 2),
            fill = colours.surface,
            border = if (track == SliderTrack.Kelvin) FixedColours.kelvinThumb else fill,
        )
    }
}

/** How far the thumb's centre stays from either end of the track; the value under a finger counts from there. */
internal fun Density.handleInset(): Float = Sizes.thumb.toPx() / 2

// Where the thumb's centre sits for [value] on a track [width] wide.
private fun DrawScope.thumbCentre(value: Float, width: Float): Float =
    handleInset() + (width - handleInset() * 2).coerceAtLeast(minimumValue = 0f) * value

private val kelvinGradient =
    Brush.horizontalGradient(
        0f to FixedColours.kelvinWarm,
        FixedColours.kelvinMiddleStop to FixedColours.kelvinMiddle,
        1f to FixedColours.kelvinDaylight,
    )

private fun DrawScope.drawThumb(centre: Offset, fill: Color, border: Color) {
    val radius = Sizes.thumb.toPx() / 2
    drawIntoCanvas { canvas ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = fill.toArgb()
        paint.setShadowLayer(Sizes.thumbShadow.toPx() / 2, 0f, Sizes.hairline.toPx(), FixedColours.thumbShadow.toArgb())
        canvas.nativeCanvas.drawCircle(centre.x, centre.y, radius, paint)
    }
    val stroke = Sizes.thumbBorder.toPx()
    drawCircle(color = border, radius = radius - stroke / 2, center = centre, style = Stroke(width = stroke))
}
