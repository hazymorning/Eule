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
import io.github.hazymorning.zuhause.design.theme.endOfControl
import kotlin.math.roundToInt

/**
 * A slider from 0 to 1 in [resolution] equal steps, whole percents unless given: a fine rail with a solid thumb, its
 * centre kept half a thumb and its collar inside either end, so that the thumb, collar and all, sits flush with the
 * rail's ends at 0 and 100 % and never reaches past them into the margin. Compose widens its touch area to 48 dp.
 * A tap sets the value where it lands, a tap on the thumb leaves it; a drag starts once the finger moved sideways past
 * the touch slop, more sideways than up or down, so a scroll over it scrolls. A drag that takes the thumb moves it by
 * as much as the finger moves, without a jump, and a slow finger moves it by a quarter of that, step by step, each step
 * a light tick (sliderDrag). A [isProtected] slider (speaker volume) moves only after it was held for a moment, and
 * then by as much as the finger moves, so a hold far from the thumb does not jump it; a shorter touch calls
 * [onShortTouch] so the screen can say how. The thumb follows the finger at once and moves to any other value, such as
 * one reported from elsewhere. The ends tick under the finger. Its touches are its own ([HeldTouches]), so a long hold
 * on it never picks its card up. [proportions] are a tile's or a sheet's; [face] is the surface it lies on, whose
 * colour rings the thumb. [description] names it for TalkBack and [valueText] says its value. Its fill and thumb are
 * in the accent; while what it sets is off or idle (not [isActive]), such as a speaker that is idle, the rail shows no
 * fill and the thumb is in the third ink, as a disabled slider's, and it still takes a touch. Its foot marks where a
 * control ends ([ControlEnd]), so that a block that ends on the words beside it keeps it whole ([endingOnWords]).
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
    proportions: SliderSize = SliderSize.Tile,
    face: Color = Zuhause.colours.surfaceOn,
    isProtected: Boolean = false,
    onShortTouch: () -> Unit = {},
    isEnabled: Boolean = true,
    isActive: Boolean = true,
    resolution: Int = PERCENTS,
) {
    val colours = Zuhause.colours
    val isOn = isEnabled && isActive
    val fill by animateColorAsState(if (isOn) colours.accent else colours.track, Motion.state(), label = "fill")
    val knob by animateColorAsState(if (isOn) colours.accent else colours.textTertiary, Motion.state(), label = "knob")
    var isDragging by remember { mutableStateOf(false) }
    val shown = remember { Animatable(value) }
    LaunchedEffect(value, isDragging) {
        if (isDragging) shown.snapTo(value) else shown.animateTo(value, Motion.state())
    }
    val thumb = proportions.thumb
    // How far the thumb's centre stays from either end: half the thumb and its collar.
    val inset = thumb / 2 + Sizes.thumbCollar
    val drag =
        Modifier.sliderDrag(
            value = value,
            inset = inset,
            reach = Sizes.thumbReach,
            resolution = resolution,
            isProtected = isProtected,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            onShortTouch = onShortTouch,
            onDragging = { isDragging = it },
        )
    val adjust =
        Modifier.semantics {
            setProgress { target ->
                onValueChange(stepped(target, resolution))
                onValueChangeFinished()
                true
            }
        }
    val input = if (isEnabled) Modifier.heldTouch().then(drag).then(adjust) else Modifier
    // TalkBack reaches the slider by itself, also on a tile that opens a sheet.
    val meaning =
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = description
            stateDescription = valueText
            progressBarRangeInfo = ProgressBarRangeInfo(current = value, range = 0f..1f)
        }
    val rail = if (track == SliderTrack.Level) proportions.track else Sizes.trackKelvin
    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(thumb)
            .endOfControl()
            .then(input)
            .then(meaning),
    ) {
        val railHeight = rail.toPx()
        val top = (size.height - railHeight) / 2
        val radius = CornerRadius(railHeight / 2)
        val end = inset.toPx()
        val centre = end + (size.width - end * 2).coerceAtLeast(minimumValue = 0f) * (if (isDragging) value else shown.value)
        when (track) {
            SliderTrack.Level -> {
                drawRoundRect(colours.track, Offset(0f, top), Size(size.width, railHeight), radius)
                drawRoundRect(fill, Offset(0f, top), Size(centre, railHeight), radius)
            }

            SliderTrack.Kelvin -> {
                drawRoundRect(kelvinGradient, Offset(0f, top), Size(size.width, railHeight), radius)
            }

            is SliderTrack.Shade -> {
                val shades = Brush.horizontalGradient(listOf(Color.Black, track.full))
                drawRoundRect(shades, Offset(0f, top), Size(size.width, railHeight), radius)
            }
        }
        val isKelvin = track == SliderTrack.Kelvin
        drawThumb(
            centre = Offset(x = centre, y = size.height / 2),
            radius = thumb.toPx() / 2,
            fill =
            when (track) {
                SliderTrack.Level -> knob
                SliderTrack.Kelvin -> Color.White
                is SliderTrack.Shade -> track.full.shaded(if (isDragging) value else shown.value)
            },
            border = if (isKelvin) colours.textPrimary else null,
            collar = face,
            shadow = if (colours.isDark) null else FixedColours.thumbShadow,
        )
    }
}

// [this] as light as [value] says, from black at 0 to itself at 1, as a shade's track shows it.
private fun Color.shaded(value: Float): Color =
    Color(red = red * value, green = green * value, blue = blue * value, alpha = alpha)

/** A slider's steps unless it is given others: whole percents. */
public const val PERCENTS: Int = 100

// [value] on the nearest of [resolution] equal steps from 0 to 1.
private fun stepped(value: Float, resolution: Int): Float =
    (value.coerceIn(minimumValue = 0f, maximumValue = 1f) * resolution).roundToInt().toFloat() / resolution

/** A slider's proportions: on a tile, or in a sheet. */
public enum class SliderSize(internal val track: Dp, internal val thumb: Dp) {
    Tile(track = Sizes.track, thumb = Sizes.thumb),
    Sheet(track = Sizes.trackSheet, thumb = Sizes.thumbSheet),
}

private val kelvinGradient =
    Brush.horizontalGradient(
        0f to FixedColours.kelvinWarm,
        FixedColours.kelvinMiddleStop to FixedColours.kelvinMiddle,
        1f to FixedColours.kelvinDaylight,
    )

// The thumb: a soft [shadow], in the light theme only, as every shadow, a collar of the face's colour that sets it
// off the rail, the disc and, on the colour temperature, a ring of ink around a white disc.
@Suppress("LongParameterList")
internal fun DrawScope.drawThumb(centre: Offset, radius: Float, fill: Color, border: Color?, collar: Color, shadow: Color?) {
    val ring = Sizes.thumbCollar.toPx()
    drawIntoCanvas { canvas ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = collar.toArgb()
        if (shadow != null) {
            paint.setShadowLayer(Sizes.thumbCollar.toPx() * 1.5f, 0f, Sizes.hairline.toPx(), shadow.toArgb())
        }
        canvas.nativeCanvas.drawCircle(centre.x, centre.y, radius + ring, paint)
    }
    drawCircle(color = fill, radius = radius, center = centre)
    if (border != null) {
        val stroke = Sizes.thumbCollar.toPx()
        drawCircle(color = border, radius = radius - stroke / 2, center = centre, style = Stroke(width = stroke))
    }
}
