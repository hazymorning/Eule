package io.github.hazymorning.zuhause.design.control

import android.graphics.BlurMaskFilter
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
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.endOfControl
import kotlin.math.roundToInt

/**
 * A slider from 0 to 1 in [resolution] equal steps, whole percents unless given: a tall track, set into the face it
 * lies on by a soft shade along its upper inside edge, filled in the accent from its start to the value, and in the
 * fill near its end the thumb, an upright bar half the track's height, which never stands past the track. The thumb's
 * centre keeps half the track's height from either end, so that at 0 the fill is a round end of its own around it, and
 * at 100 % it fills the track. Compose widens its touch area to 48 dp. A tap sets the value where it lands, a tap on
 * the thumb leaves it; a drag starts once the finger moved sideways past the touch slop, more sideways than up or down,
 * so a scroll over it scrolls. A drag that takes the thumb moves it by as much as the finger moves, without a jump, and
 * a slow finger moves it by a quarter of that, step by step, each step a light tick (sliderDrag). A [isProtected]
 * slider (speaker volume) moves only after it was held for a moment, and then by as much as the finger moves, so a hold
 * far from the thumb does not jump it; a shorter touch calls [onShortTouch] so the screen can say how. The thumb
 * follows the finger at once and moves to any other value, such as one reported from elsewhere. The ends tick under the
 * finger. Its touches are its own ([HeldTouches]), so a long hold on it never picks its card up. [proportions] are a
 * card's or a sheet's. [description] names it for TalkBack and [valueText] says its value. While what it sets is off or
 * idle (not [isActive]), such as a speaker that is idle, the fill is quiet, in the third ink, as a disabled slider's,
 * and it still takes a touch. A colour-temperature or shade track shows its colours over all its length, without a
 * fill, and a white thumb on them. Its foot marks where a control ends ([ControlEnd]), so that a block that ends on the
 * words beside it keeps it whole ([endingOnWords]).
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
    isProtected: Boolean = false,
    onShortTouch: () -> Unit = {},
    isEnabled: Boolean = true,
    isActive: Boolean = true,
    resolution: Int = PERCENTS,
) {
    val colours = Zuhause.colours
    val isOn = isEnabled && isActive
    val quiet = colours.textTertiary.copy(alpha = Alphas.idleFill)
    val fill by animateColorAsState(if (isOn) colours.accent else quiet, Motion.state(), label = "fill")
    val knob by animateColorAsState(if (isOn) colours.onAccent else colours.track, Motion.state(), label = "knob")
    var isDragging by remember { mutableStateOf(false) }
    val shown = remember { Animatable(value) }
    LaunchedEffect(value, isDragging) {
        if (isDragging) shown.snapTo(value) else shown.animateTo(value, Motion.state())
    }
    val height = proportions.track
    // How far the thumb's centre stays from either end: half the track's height, the middle of its round end.
    val inset = height / 2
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
    // TalkBack reaches the slider by itself, also on a card that turns.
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
            .height(height)
            .endOfControl()
            .then(input)
            .then(meaning),
    ) {
        val round = CornerRadius(size.height / 2)
        val end = size.height / 2
        val at = if (isDragging) value else shown.value
        val centre = end + (size.width - end * 2).coerceAtLeast(minimumValue = 0f) * at
        when (track) {
            SliderTrack.Level -> drawRoundRect(colours.track, size = size, cornerRadius = round)
            SliderTrack.Kelvin -> drawRoundRect(kelvinGradient, size = size, cornerRadius = round)
            is SliderTrack.Shade -> {
                val shades = Brush.horizontalGradient(listOf(Color.Black, track.full))
                drawRoundRect(shades, size = size, cornerRadius = round)
            }
        }
        drawSetIn(shade = colours.trackShade, gleam = colours.trackGleam)
        if (track == SliderTrack.Level) {
            drawRoundRect(fill, size = Size(width = centre + end, height = size.height), cornerRadius = round)
            drawBar(centre = centre, colour = knob, shadow = null)
        } else {
            drawBar(centre = centre, colour = FixedColours.onPhoto, shadow = FixedColours.thumbShadow)
        }
    }
}

// The thumb: an upright bar at [centre], half the track's height, in [colour], over a soft [shadow] where it stands on
// colours of its own rather than on the fill.
private fun DrawScope.drawBar(centre: Float, colour: Color, shadow: Color?) {
    val width = Sizes.sliderThumb.toPx()
    val height = size.height * Sizes.SLIDER_THUMB_SHARE
    val top = (size.height - height) / 2
    if (shadow != null) {
        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.color = colour.toArgb()
            paint.setShadowLayer(Sizes.sliderShade.toPx(), 0f, Sizes.hairline.toPx(), shadow.toArgb())
            canvas.nativeCanvas.drawRoundRect(
                centre - width / 2,
                top,
                centre + width / 2,
                top + height,
                width / 2,
                width / 2,
                paint,
            )
        }
    }
    drawRoundRect(
        color = colour,
        topLeft = Offset(centre - width / 2, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(width / 2),
    )
}

// Sets the track into its face: a soft [shade] falls in from its upper edge, and a faint [gleam] lies along its lower
// one, as on a groove lit from above. Each is the face around the track, moved a little and softened, seen through the
// track's own outline, so that it follows the round ends too.
private fun DrawScope.drawSetIn(shade: Color, gleam: Color) {
    val round = size.height / 2
    val outline = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(round))) }
    val soft = Sizes.sliderShade.toPx()
    val fall = Sizes.sliderShadeFall.toPx()
    clipPath(outline) {
        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.maskFilter = BlurMaskFilter(soft, BlurMaskFilter.Blur.NORMAL)
            paint.color = shade.toArgb()
            canvas.nativeCanvas.drawPath(around(size, round, fall = fall, reach = soft * 2), paint)
            paint.color = gleam.toArgb()
            canvas.nativeCanvas.drawPath(around(size, round, fall = -fall, reach = soft * 2), paint)
        }
    }
}

// The face around a track of [size] with round ends of [round], reaching [reach] beyond it, with the track's outline
// moved [fall] down (up where it is less than none) left open.
private fun around(size: Size, round: Float, fall: Float, reach: Float): android.graphics.Path =
    android.graphics.Path().apply {
        fillType = android.graphics.Path.FillType.EVEN_ODD
        addRect(-reach, -reach, size.width + reach, size.height + reach, android.graphics.Path.Direction.CW)
        addRoundRect(0f, fall, size.width, size.height + fall, round, round, android.graphics.Path.Direction.CW)
    }

/** A slider's steps unless it is given others: whole percents. */
public const val PERCENTS: Int = 100

// [value] on the nearest of [resolution] equal steps from 0 to 1.
private fun stepped(value: Float, resolution: Int): Float =
    (value.coerceIn(minimumValue = 0f, maximumValue = 1f) * resolution).roundToInt().toFloat() / resolution

/** A slider's proportions: on a card, or in a sheet. */
public enum class SliderSize(internal val track: Dp) {
    Tile(track = Sizes.slider),
    Sheet(track = Sizes.sliderSheet),
}

private val kelvinGradient =
    Brush.horizontalGradient(
        0f to FixedColours.kelvinWarm,
        FixedColours.kelvinMiddleStop to FixedColours.kelvinMiddle,
        1f to FixedColours.kelvinDaylight,
    )

// A round thumb, as the colour wheel has it: a soft [shadow], in the light theme only, as every shadow, a collar of the
// face's colour that sets it off what it lies on, the disc and, where given, a ring of ink around it.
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
