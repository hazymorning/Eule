package io.github.hazymorning.zuhause.design.control

import android.graphics.Paint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.max
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Palette
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.contrast
import io.github.hazymorning.zuhause.design.theme.endOfControl
import io.github.hazymorning.zuhause.design.theme.roundOf
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * A slider from 0 to 1 in [resolution] equal steps, whole percents unless given: a flat track as tall as play
 * ([Sizes.slider]), taller where the font is larger, with a control's corners ([Radii.control]), filled from its start
 * to the value in a quiet tone of the accent, the track's own tone moved part of the way towards it
 * ([Alphas.sliderFillLight], [Alphas.sliderFillDark]), and in the fill near its end the thumb, an upright bar in the
 * accent itself, half the track's height, which never stands past the track. The thumb's centre keeps
 * [Sizes.sliderEnd] from either end, so that at 0 the fill is a short bar of its own around it, with the same corners,
 * and at 100 % it fills the track.
 *
 * It shows the value it sets itself ([valueText]), in the words of a row, as no name or line around it does: in the
 * fill at its start while the fill holds them, and on the track past the thumb while the fill is too short, in the
 * first ink on both, which the quiet fill leaves readable. Hidden while there is no value to tell ([isValueShown]), such as a lamp's brightness while it is
 * off. Nothing stands beside it, so that it takes the whole width.
 *
 * Compose widens its touch area to 48 dp. A tap sets the value where it lands, a tap on the thumb leaves it; a drag
 * starts once the finger moved sideways past the touch slop, more sideways than up or down, so a scroll over it
 * scrolls. A drag that takes the thumb moves it by as much as the finger moves, without a jump, and a slow finger moves
 * it by a quarter of that, step by step, each step a light tick (sliderDrag). A [isProtected] slider (speaker volume)
 * moves only after it was held for a moment, and then by as much as the finger moves, so a hold far from the thumb does
 * not jump it; after a shorter touch it says "Hold briefly" in its value's place for a moment. The thumb follows the
 * finger at once and moves to any other value, such as one reported from elsewhere. The ends tick under the finger.
 * Its touches are its own ([HeldTouches]), so a long hold on it never picks up what it lies on. [description] names it
 * for TalkBack and [valueText] says its value. While what it sets is off or idle (not [isActive]), such as a speaker
 * that is idle, the fill and the thumb are quiet, in the third ink, and it still takes a touch. A
 * colour-temperature or shade track shows its colours over all its length, without a fill, and a white thumb on them,
 * lifted off them by a soft shadow. Its foot marks where a control ends ([ControlEnd]), so that a block that ends on
 * the words beside it keeps it whole ([endingOnWords]).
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
    isEnabled: Boolean = true,
    isActive: Boolean = true,
    isValueShown: Boolean = true,
    resolution: Int = PERCENTS,
) {
    val colours = Zuhause.colours
    val isOn = isEnabled && isActive
    val fill by animateColorAsState(
        sliderFill(if (isOn) colours.accent else colours.textTertiary),
        Motion.state(),
        label = "fill",
    )
    val knob by animateColorAsState(if (isOn) colours.accent else colours.textTertiary, Motion.state(), label = "knob")
    var isDragging by remember { mutableStateOf(false) }
    var isHintShown by rememberHint()
    val shown = remember { Animatable(value) }
    LaunchedEffect(value, isDragging) {
        if (isDragging) shown.snapTo(value) else shown.animateTo(value, Motion.state())
    }
    val drag =
        Modifier.sliderDrag(
            value = value,
            inset = Sizes.sliderEnd,
            reach = Sizes.thumbReach,
            resolution = resolution,
            isProtected = isProtected,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            onShortTouch = { isHintShown = true },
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
    val meaning =
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = description
            stateDescription = valueText
            progressBarRangeInfo = ProgressBarRangeInfo(current = value, range = 0f..1f)
        }
    val words = Words(
        text = if (isHintShown) stringResource(R.string.control_hold) else valueText,
        style = Zuhause.type.body,
        measurer = rememberTextMeasurer(),
        onFill = if (isOn) colours.textPrimary else colours.textSecondary,
        onTrack = if (isOn) colours.textPrimary else colours.textSecondary,
    )
    val wordsShown by animateFloatAsState(
        targetValue = if (isValueShown || isHintShown) 1f else 0f,
        animationSpec = Motion.fade(),
        label = "words",
    )
    // The track holds its words with room above and below them, whatever the font's size.
    val lineHeight = with(LocalDensity.current) { words.measure().size.height.toDp() }
    val radius = Radii.control
    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(max(Sizes.slider, lineHeight + Spacing.item))
            .endOfControl()
            .then(input)
            .then(meaning),
    ) {
        val corner = CornerRadius(roundOf(radius.toPx(), size.minDimension))
        val end = Sizes.sliderEnd.toPx()
        val at = if (isDragging) value else shown.value
        val centre = end + (size.width - end * 2).coerceAtLeast(minimumValue = 0f) * at
        when (track) {
            SliderTrack.Level -> drawRoundRect(colours.track, size = size, cornerRadius = corner)
            SliderTrack.Kelvin -> drawRoundRect(kelvinGradient, size = size, cornerRadius = corner)
            is SliderTrack.Shade -> {
                val shades = Brush.horizontalGradient(listOf(Color.Black, track.full))
                drawRoundRect(shades, size = size, cornerRadius = corner)
            }
        }
        if (track == SliderTrack.Level) {
            drawRoundRect(fill, size = Size(width = centre + end, height = size.height), cornerRadius = corner)
        }
        if (wordsShown > 0f) drawWords(words = words, track = track, centre = centre, alpha = wordsShown)
        if (track == SliderTrack.Level) {
            drawBar(centre = centre, colour = knob, shadow = null)
        } else {
            drawBar(centre = centre, colour = FixedColours.onPhoto, shadow = FixedColours.thumbShadow)
        }
    }
}

// What a slider says of itself, in [style], and the inks for where they lie: [onFill] in the fill of a level, [onTrack]
// on its track past the thumb.
private class Words(
    val text: String,
    val style: TextStyle,
    val measurer: TextMeasurer,
    val onFill: Color,
    val onTrack: Color,
) {
    fun measure(maxWidth: Int = Constraints.Infinity) =
        measurer.measure(
            text = text,
            style = style,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            constraints = Constraints(maxWidth = maxWidth.coerceAtLeast(minimumValue = 0)),
        )
}

// The words at the start of the track, a key's inset in, while they end a related gap before the thumb that stands at
// [centre]; past the thumb otherwise, as long as the track has room for them, in the ink of what they lie on.
private fun DrawScope.drawWords(words: Words, track: SliderTrack, centre: Float, alpha: Float) {
    val inset = Spacing.item.toPx()
    val gap = Spacing.related.toPx()
    val thumb = Sizes.sliderThumb.toPx() / 2
    val whole = words.measure()
    val isBefore = inset + whole.size.width + gap <= centre - thumb
    val start = if (isBefore) inset else centre + thumb + gap
    val layout = if (isBefore) whole else words.measure(maxWidth = (size.width - inset - start).toInt())
    if (layout.size.width <= 0) return
    val ink =
        when (track) {
            SliderTrack.Level -> if (isBefore) words.onFill else words.onTrack
            else -> inkOn(colourOf(track, (start + layout.size.width / 2f) / size.width))
        }
    drawText(
        textLayoutResult = layout,
        color = ink,
        topLeft = Offset(x = start, y = (size.height - layout.size.height) / 2),
        alpha = alpha,
    )
}

// The colour of a track of colours [at] a share of its length.
private fun colourOf(track: SliderTrack, at: Float): Color {
    val share = at.coerceIn(minimumValue = 0f, maximumValue = 1f)
    return when (track) {
        is SliderTrack.Shade -> lerp(Color.Black, track.full, share)
        else -> {
            val middle = FixedColours.kelvinMiddleStop
            if (share <= middle) {
                lerp(FixedColours.kelvinWarm, FixedColours.kelvinMiddle, share / middle)
            } else {
                lerp(FixedColours.kelvinMiddle, FixedColours.kelvinDaylight, (share - middle) / (1 - middle))
            }
        }
    }
}

// The ink that reads best on a colour of a track: white on a dark one, the light theme's ink on a light one.
private fun inkOn(colour: Color): Color {
    val light = FixedColours.onPhoto
    val dark = Palette.textPrimaryLight
    return if (contrast(colour, light) >= contrast(colour, dark)) light else dark
}

// The thumb: an upright bar at [centre], half the track's height, its corners a quarter of its width round, in
// [colour], over a soft [shadow] where it stands on colours of its own rather than on the fill.
private fun DrawScope.drawBar(centre: Float, colour: Color, shadow: Color?) {
    val width = Sizes.sliderThumb.toPx()
    val height = size.height * Sizes.SLIDER_THUMB_SHARE
    val top = (size.height - height) / 2
    val corner = width / 4
    if (shadow != null) {
        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.color = colour.toArgb()
            paint.setShadowLayer(Sizes.thumbShadow.toPx(), 0f, Sizes.hairline.toPx(), shadow.toArgb())
            canvas.nativeCanvas.drawRoundRect(
                centre - width / 2,
                top,
                centre + width / 2,
                top + height,
                corner,
                corner,
                paint,
            )
        }
    }
    drawRoundRect(
        color = colour,
        topLeft = Offset(centre - width / 2, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(corner),
    )
}

/** A [level], such as a speaker's volume, as a slider named [description] that shows its value. */
@Composable
public fun Slider(level: SliderLevel, description: String, modifier: Modifier = Modifier, isActive: Boolean = true) {
    Slider(
        value = level.value,
        onValueChange = level.onChange,
        description = description,
        valueText = level.valueText,
        modifier = modifier,
        onValueChangeFinished = level.onChangeFinished,
        isProtected = level.isProtected,
        isActive = isActive,
    )
}

/** A slider's steps unless it is given others: whole percents. */
public const val PERCENTS: Int = 100

/**
 * The fill of a slider, and of whatever shows a level as a slider does, in the tone of [colour]: the track's own tone
 * moved part of the way towards it, so that the first ink reads on it as on the track.
 */
@Composable
@ReadOnlyComposable
public fun sliderFill(colour: Color): Color {
    val colours = Zuhause.colours
    return lerp(colours.track, colour, if (colours.isDark) Alphas.sliderFillDark else Alphas.sliderFillLight)
}

// [value] on the nearest of [resolution] equal steps from 0 to 1.
private fun stepped(value: Float, resolution: Int): Float =
    (value.coerceIn(minimumValue = 0f, maximumValue = 1f) * resolution).roundToInt().toFloat() / resolution

// Whether a protected slider says "Hold briefly" in its value's place; it goes by itself after a moment.
@Composable
private fun rememberHint(): MutableState<Boolean> {
    val shown = remember { mutableStateOf(false) }
    LaunchedEffect(shown.value) {
        if (shown.value) {
            delay(Motion.hintDuration)
            shown.value = false
        }
    }
    return shown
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
