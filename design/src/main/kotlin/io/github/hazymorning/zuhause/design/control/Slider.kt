package io.github.hazymorning.zuhause.design.control

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Palette
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.TEXT_CONTRAST
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.contrast
import io.github.hazymorning.zuhause.design.theme.distance
import io.github.hazymorning.zuhause.design.theme.endOfControl
import io.github.hazymorning.zuhause.design.theme.roundOf
import io.github.hazymorning.zuhause.design.theme.rowStep
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * A slider from 0 to 1 in [resolution] equal steps, whole percents unless given: a bar as tall as every control
 * ([Sizes.control]), taller only where its words need more room, as tall as a row of two lines ([Sizes.detailRow])
 * where what it sets breaks onto a second line beside its value, on a control's face with a control's corners
 * ([Radii.control]). An amount ([SliderTrack.Level]) fills it from its start to its value in a quiet tone of the accent
 * ([sliderFill]), ending straight across where the value stands, so that its edge is the thumb: at 0 the bar is empty,
 * at 100 % full. A place that is no amount ([SliderTrack.Position]), such as a colour temperature, has no fill but a
 * mark where it stands, shown only at the bar's top and its foot, so that it never crosses the words. As a row of a
 * group on a sheet, which lies on a control's face already, such as a speaker's own volume, its bar lies in the sheet's
 * own tone ([controlGround]), so that it keeps its shape.
 *
 * As every bar, it says what it sets at its start ([description]), quietly, in the second ink, and its value at its
 * end ([valueText]), a step heavier in the first ink ([Zuhause.type]'s value), each always in the same place, on the
 * sheet's content line in a sheet ([Zuhause.inset]); the fill leaves both their contrast for text. The value is hidden
 * while there is none to tell ([isValueShown]), such as a lamp's brightness while it is off, and a mark with it; what
 * it sets stays.
 *
 * Compose widens its touch area to 48 dp. A tap sets the value where it lands, a tap on the fill's end leaves it; a
 * drag starts once the finger moved sideways past the touch slop, more sideways than up or down, so a scroll over it
 * scrolls. A drag that takes the fill's end moves it by as much as the finger moves, without a jump, and a slow finger
 * moves it by a quarter of that, step by step, each step a light tick (sliderDrag). A [isProtected] slider (speaker
 * volume) moves only after it was held for a moment, and then by as much as the finger moves, so a hold far from its
 * end does not jump it; after a shorter touch it says "Hold briefly" in its value's place for a moment. The fill
 * follows the finger at once and moves to any other value, such as one reported from elsewhere. The ends tick under the
 * finger. Its touches are its own ([HeldTouches]), so a long hold on it never picks up what it lies on. [description]
 * names it for TalkBack too and [valueText] says its value. While what it sets is off (not [isActive]), such as a lamp
 * that is off, all of it recedes alike ([Alphas.off]) and still takes a touch, which switches what it sets on; while it
 * does nothing (not [isEnabled]) it recedes further ([Alphas.disabled]). A shade's track ([SliderTrack.Shade]), which
 * picks a colour, shows its colours over all its length instead of a fill, and a white thumb on them, lifted off them
 * by a soft shadow. Its foot marks where a control ends ([ControlEnd]), so that a block that ends on the words beside
 * it keeps it whole ([endingOnWords]).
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
    val face = controlGround
    val fill = remember(colours, face) { sliderFill(colours = colours, face = face) }
    val presence = rememberPresence(isEnabled = isEnabled, isActive = isActive)
    var isDragging by remember { mutableStateOf(false) }
    var isHintShown by rememberHint()
    val shown = remember { Animatable(value) }
    LaunchedEffect(value, isDragging) {
        if (isDragging) shown.snapTo(value) else shown.animateTo(value, Motion.state())
    }
    // A level runs from end to end, so that its fill's end stands under the finger; a mark or a thumb keeps an inset
    // from either end, so that it never stands on the rounded ends.
    val inset = if (track == SliderTrack.Level) Dp.Hairline else Sizes.sliderEnd
    val drag =
        Modifier.sliderDrag(
            value = value,
            inset = inset,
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
    val hint = stringResource(R.string.control_hold)
    val words =
        Words(
            name = description,
            value = if (isHintShown) hint else valueText,
            steady = widest(valueText),
            nameStyle = Zuhause.type.body,
            valueStyle = Zuhause.type.value,
            measurer = rememberTextMeasurer(),
        )
    val valueShown by animateFloatAsState(
        targetValue = if (isValueShown || isHintShown) 1f else 0f,
        animationSpec = Motion.fade(),
        label = "value",
    )
    val radius = Radii.control
    val wordsInset = Zuhause.inset
    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                // The bar holds its words with a row's room over and under them, whatever the font's size, as every
                // control does; where what it sets takes two lines, it is as tall as a row of two lines.
                val name =
                    words.measureName(
                        room = constraints.maxWidth - wordsInset.roundToPx() * 2,
                        gap = Spacing.item.roundToPx(),
                    )
                val height =
                    if (name.lineCount > 1) {
                        rowStep(words = name.size.height + Spacing.related.roundToPx() * 2, hasDetail = true)
                    } else {
                        maxOf(Sizes.control.roundToPx(), words.lineHeight() + Spacing.row.roundToPx() * 2)
                    }
                val bar = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                layout(bar.width, bar.height) { bar.place(x = 0, y = 0) }
            }.endOfControl()
            .graphicsLayer { alpha = presence.value }
            .then(input)
            .then(meaning),
    ) {
        val corner = CornerRadius(roundOf(radius.toPx(), size.minDimension))
        val at = if (isDragging) value else shown.value
        val bar = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, corner)) }
        val start = wordsInset.toPx()
        when (track) {
            SliderTrack.Level -> {
                drawRoundRect(face, size = size, cornerRadius = corner)
                clipPath(bar) { drawRect(fill, size = Size(width = size.width * at, height = size.height)) }
                drawWords(words, inset = start, valueShown = valueShown, nameInk = { colours.textSecondary }) {
                    colours.textPrimary
                }
            }

            SliderTrack.Position -> {
                drawRoundRect(face, size = size, cornerRadius = corner)
                if (valueShown > 0f) {
                    clipPath(bar) {
                        drawMark(
                            centre = centreAt(at, end = inset.toPx()),
                            colour = colours.textPrimary,
                            alpha = valueShown,
                        )
                    }
                }
                drawWords(words, inset = start, valueShown = valueShown, nameInk = { colours.textSecondary }) {
                    colours.textPrimary
                }
            }

            is SliderTrack.Shade -> {
                val shades = Brush.horizontalGradient(listOf(Color.Black, track.full))
                drawRoundRect(shades, size = size, cornerRadius = corner)
                val inkAt = { x: Float -> inkOn(lerp(Color.Black, track.full, x)) }
                drawWords(words, inset = start, valueShown = valueShown, nameInk = inkAt, valueInk = inkAt)
                drawBar(
                    centre = centreAt(at, end = inset.toPx()),
                    colour = FixedColours.onPhoto,
                    shadow = FixedColours.thumbShadow,
                )
            }
        }
    }
}

// What a slider says: what it sets ([name]) in [nameStyle] and what its value's place shows ([value]: the value, or the
// hint to hold it) in [valueStyle], on one line; [steady], the value as wide as it gets as the bar moves.
private class Words(
    val name: String,
    val value: String,
    val steady: String,
    val nameStyle: TextStyle,
    val valueStyle: TextStyle,
    val measurer: TextMeasurer,
) {
    // What it sets, in the [room] between the bar's insets less the steady value and the [gap] before it: on two lines
    // where one does not hold it, so that it breaks rather than ends in an ellipsis, and on the same lines whatever the
    // value says, as the bar moves, fades its value or shows the hint, so that the bar never changes its height;
    // between whole words, unless one word is wider than its room, then hyphenated, as a cut at any letter reads worse
    // than a hyphen. Where the hint is wider than the steady value, the name gives way to it on its lines for that
    // moment.
    fun measureName(room: Int, gap: Int): TextLayoutResult {
        val steadyWidth = widthOf(steady, valueStyle)
        val width = room - steadyWidth - gap
        val word = name.split(' ').maxOfOrNull { widthOf(it, nameStyle) } ?: 0
        val style = if (word <= width) nameStyle else nameStyle.copy(hyphens = Hyphens.Auto)
        val lines = measure(name, style, width, lines = NAME_LINES)
        val shown = widthOf(value, valueStyle)
        return if (shown <= steadyWidth) lines else measure(name, style, room - shown - gap, lines = lines.lineCount)
    }

    fun measureValue(maxWidth: Int = Constraints.Infinity): TextLayoutResult =
        measure(value, valueStyle, maxWidth, lines = 1)

    fun lineHeight(): Int =
        maxOf(measure(name, nameStyle, Constraints.Infinity, lines = 1).size.height, measureValue().size.height)

    private fun widthOf(text: String, style: TextStyle): Int =
        measure(text, style, Constraints.Infinity, lines = 1).size.width

    private fun measure(text: String, style: TextStyle, maxWidth: Int, lines: Int): TextLayoutResult =
        measurer.measure(
            text = text,
            style = style,
            overflow = TextOverflow.Ellipsis,
            maxLines = lines,
            constraints = Constraints(maxWidth = maxWidth.coerceAtLeast(minimumValue = 0)),
        )
}

// What the bar sets at its start and its value at its end, [inset] in from either end and an item's gap apart at the
// least, each in its ink where it lies ([nameInk], [valueInk], given a share of the bar's length); what it sets takes
// a second line where both do not fit on one, and the value fades with [valueShown].
private fun DrawScope.drawWords(
    words: Words,
    inset: Float,
    valueShown: Float,
    nameInk: (Float) -> Color,
    valueInk: (Float) -> Color,
) {
    // As the bar measured it, so that the name keeps the lines the bar's height was made for.
    val room = size.width.roundToInt() - inset.roundToInt() * 2
    val value = words.measureValue(maxWidth = room)
    val name = words.measureName(room = room, gap = Spacing.item.roundToPx())
    val centre = size.height / 2
    if (name.size.width > 0) {
        drawText(
            textLayoutResult = name,
            color = nameInk((inset + name.size.width / 2f) / size.width),
            topLeft = Offset(x = inset, y = centre - name.size.height / 2f),
        )
    }
    if (valueShown > 0f) {
        val start = size.width - inset - value.size.width
        drawText(
            textLayoutResult = value,
            color = valueInk((start + value.size.width / 2f) / size.width),
            topLeft = Offset(x = start, y = centre - value.size.height / 2f),
            alpha = valueShown,
        )
    }
}

// Where a mark or a thumb stands for the value [at]: as far along the bar as the value, [end] in from either end.
private fun DrawScope.centreAt(at: Float, end: Float): Float =
    end + (size.width - end * 2).coerceAtLeast(minimumValue = 0f) * at

// The mark where a place stands ([SliderTrack.Position]): an upright bar of [colour] around [centre], only at the
// bar's top and its foot ([Sizes.sliderMarkReach]), so that the words between stay clear of it.
private fun DrawScope.drawMark(centre: Float, colour: Color, alpha: Float) {
    val width = Sizes.sliderMark.toPx()
    val reach = Sizes.sliderMarkReach.toPx()
    val left = centre - width / 2
    drawRect(colour, topLeft = Offset(left, 0f), size = Size(width, reach), alpha = alpha)
    drawRect(colour, topLeft = Offset(left, size.height - reach), size = Size(width, reach), alpha = alpha)
}

// The ink that reads best on a colour of a track: white on a dark one, the light theme's ink on a light one.
private fun inkOn(colour: Color): Color {
    val light = FixedColours.onPhoto
    val dark = Palette.textPrimaryLight
    return if (contrast(colour, light) >= contrast(colour, dark)) light else dark
}

// The thumb on a track of colours: an upright bar at [centre], part of the track's height, its corners a quarter of
// its width round, in [colour], over a soft [shadow] that lifts it off the colours.
private fun DrawScope.drawBar(centre: Float, colour: Color, shadow: Color) {
    val width = Sizes.sliderThumb.toPx()
    val height = size.height * Sizes.SLIDER_THUMB_SHARE
    val top = (size.height - height) / 2
    val corner = width / 4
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
 * The fill of a slider on [face] in [colours]: one step off the face towards the accent, the same step whatever the
 * accent, so that a dark one, as the primary ink is, fills no darker than a colourful one, far enough off the face to
 * tell the fill from it at a glance; but never so far that the second ink, which names what the slider sets, keeps
 * less than text's contrast on it ([TEXT_CONTRAST]), which shortens the step on a face darker than a sheet's. A slider
 * alone wears this tone, as its words stand on it; whatever else is on or chosen wears the accent itself.
 */
internal fun sliderFill(colours: Colours, face: Color): Color {
    val step = if (colours.isDark) FILL_STEP_DARK else FILL_STEP_LIGHT
    val apart = distance(face, colours.accent)
    val most = if (apart <= step) 1f else (step / apart).toFloat()
    val at = { share: Float -> lerp(face, colours.accent, share) }
    val isReadable = { share: Float -> contrast(colours.textSecondary, at(share)) >= TEXT_CONTRAST }
    if (isReadable(most)) return at(most)
    var low = 0f
    var high = most
    repeat(FILL_SEARCH_STEPS) {
        val middle = (low + high) / 2
        if (isReadable(middle)) low = middle else high = middle
    }
    return at(low)
}

// How far a slider's fill stands off its face in OKLab at the most, in the light and in the dark theme: on a sheet's
// control face some 1.45 : 1 off it in the light theme and 1.3 : 1 in the dark one, as far as the second ink keeps
// text's contrast on it there; and how finely a shorter step is sought on a darker face.
// The most lines what a slider sets takes, where one does not hold it beside its value.
private const val NAME_LINES = 2

// The fewest digits a number of a slider's value is given room for, as a percent has up to 100.
private const val STEADY_DIGITS = 3

// [value] as wide as it gets as the bar moves: each number in it as many zeros as it has digits, three at the least,
// the value's figures all as wide as each other.
private fun widest(value: String): String =
    value.replace(Regex("[0-9]+")) { "0".repeat(maxOf(it.value.length, STEADY_DIGITS)) }

private const val FILL_STEP_LIGHT = 0.12
private const val FILL_STEP_DARK = 0.065
private const val FILL_SEARCH_STEPS = 16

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
