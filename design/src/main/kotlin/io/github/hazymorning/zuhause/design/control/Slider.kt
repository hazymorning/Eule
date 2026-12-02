package io.github.hazymorning.zuhause.design.control

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A slider from 0 to 1, as thin as its track; Compose widens its touch area to 48 dp. The thumb
 * travels inside the track's ends and never overhangs what is beside it. A drag starts after a
 * sideways move, so a vertical scroll over it scrolls; a tap sets the value where it lands. A
 * [isProtected] slider (speaker volume) moves only after it was held for a moment; a shorter touch
 * calls [onShortTouch] so the screen can say how. The ends tick under the finger. [description]
 * names it for TalkBack and [valueText] says its value.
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
    val fill = if (isEnabled) colours.accent else colours.inkMuted
    val drag =
        Modifier.sliderDrag(
            value = value,
            isProtected = isProtected,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            onShortTouch = onShortTouch,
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
    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(trackHeight)
            .then(input)
            .semantics {
                contentDescription = description
                stateDescription = valueText
                progressBarRangeInfo = ProgressBarRangeInfo(current = value, range = 0f..1f)
            },
    ) {
        val radius = CornerRadius(size.height / 2)
        val thumb = thumbCentre(value = value, width = size.width, inset = Sizes.thumb.toPx() / 2)
        when (track) {
            SliderTrack.Level -> {
                drawRoundRect(color = colours.iconWell, cornerRadius = radius)
                drawRoundRect(
                    color = fill,
                    size = Size(width = thumb, height = size.height),
                    cornerRadius = radius,
                )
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

/** Where the thumb's centre sits for [value] on a track [width] wide: one [inset] in from either end. */
internal fun thumbCentre(value: Float, width: Float, inset: Float): Float =
    inset + (width - inset * 2).coerceAtLeast(minimumValue = 0f) * value

/** The value under [x] on a track [width] wide whose thumb stays one [inset] in from either end. */
internal fun valueAt(x: Float, width: Float, inset: Float): Float {
    val travel = width - inset * 2
    return if (travel <= 0f) 0f else ((x - inset) / travel).coerceIn(minimumValue = 0f, maximumValue = 1f)
}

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
