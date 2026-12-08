package io.github.hazymorning.zuhause.design.now

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.Constraints
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Lift
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Urgency
import io.github.hazymorning.zuhause.design.theme.WeatherTone
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.isMotionReduced
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.tappable
import io.github.hazymorning.zuhause.design.weather.WeatherIcon
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/**
 * One thing going on now, in the list of all of them: its [glyph] on an icon of its colour, as round as a card's icon
 * box and as Home's head shows it ([NowChip]), the weather's ([tone]) or orange or red where it asks for a look
 * ([urgency]); beside the icon its [title] over what it says ([text]), the title on one line and the text on two, with
 * when it happened ([time]) at the end of the title's line, or ahead of the text where a large font leaves the title
 * too little room beside it; and under the words its [action], such as installing an update, while which ([isPending])
 * a short arc turns around the icon, as around a card's icon that waits. A tap on a row whose words are cut shows them
 * whole, and another cuts them again; on any other row it opens what the row tells of ([onOpen]), as a tap on the icon
 * always does. Swiped aside, the row goes the way it was swiped and is dismissed ([onDismiss]), which a screen reader
 * offers as an action of its own.
 */
@Composable
public fun NowRow(
    title: String,
    text: String?,
    glyph: Glyph,
    modifier: Modifier = Modifier,
    time: String? = null,
    tone: WeatherTone = WeatherTone.Plain,
    urgency: Urgency? = null,
    isPending: Boolean = false,
    onOpen: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val measurer = rememberTextMeasurer()
    var isWhole by rememberSaveable { mutableStateOf(false) }
    val details = stringResource(R.string.control_details)
    val more = stringResource(R.string.now_more)
    val less = stringResource(R.string.now_less)
    val dismiss = stringResource(R.string.now_dismiss)
    BoxWithConstraints(modifier.fillMaxWidth().swipeAway(onDismiss)) {
        val gap = with(LocalDensity.current) { Spacing.item.roundToPx() }
        val disc = with(LocalDensity.current) { Sizes.nowDisc.roundToPx() }
        // The words' width beside the icon. The time stands beside the title, which gives way to it, while the words
        // are at least [TIME_ROOM] times as wide as the text's type is large; with a font so large that they are not,
        // it leads the text, so that the title keeps its room. The room alone decides, so that the rows stand alike.
        val room = constraints.maxWidth - disc - gap
        val letter = with(LocalDensity.current) { type.label.fontSize.toPx() }
        val isBeside = time != null && room >= letter * TIME_ROOM
        val aside = remember(time, type) { time?.let { measurer.width(it, type.label) + gap } ?: 0 }
        // Ahead of the text, the dot after the time stays with it, so that no line starts with the dot.
        val said = if (isBeside || time == null) text else text?.let { time + AFTER_TIME + it } ?: time
        val isCut =
            remember(title, said, isBeside, aside, room, type) {
                measurer.isCut(title, type.heading, TITLE_LINES, room - if (isBeside) aside else 0) ||
                    (said != null && measurer.isCut(said, type.label, TEXT_LINES, room))
            }
        val canFold = isWhole || isCut
        val onTap = if (canFold) ({ isWhole = !isWhole }) else onOpen
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .then(
                    if (onTap != null) {
                        Modifier.tappable(onTap = onTap, label = if (!canFold) details else if (isWhole) less else more)
                    } else {
                        Modifier.semantics(mergeDescendants = true) {}
                    },
                )
                .semantics {
                    customActions =
                        listOfNotNull(
                            onDismiss?.let { gone ->
                                CustomAccessibilityAction(dismiss) {
                                    gone()
                                    true
                                }
                            },
                            onOpen?.takeIf { canFold }?.let { open ->
                                CustomAccessibilityAction(details) {
                                    open()
                                    true
                                }
                            },
                        )
                }
                .padding(vertical = Spacing.row),
            horizontalArrangement = Arrangement.spacedBy(Spacing.item),
        ) {
            val ink = colours.nowInk(urgency)
            Box(
                modifier =
                Modifier
                    .size(Sizes.nowDisc)
                    .pendingRing(isPending = isPending, colour = ink, corner = Radii.control)
                    .raisedBy(
                        raise = 1f,
                        face = colours.nowFace(tone, urgency),
                        shape = RoundedCornerShape(Radii.control),
                        lift = Lift.Control,
                    )
                    .then(onOpen?.let { Modifier.tappable(onTap = it, label = details) } ?: Modifier),
                contentAlignment = Alignment.Center,
            ) {
                WeatherIcon(glyph = glyph, tint = ink, size = Sizes.nowGlyph)
            }
            // The words stand in the middle of the icon while they are no taller, and from its top once they are.
            Column(
                modifier = Modifier.weight(1f).heightIn(min = Sizes.nowDisc).animateContentSize(Motion.fold),
                verticalArrangement = Arrangement.spacedBy(Spacing.item, Alignment.CenterVertically),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.item)) {
                        Text(
                            text = title,
                            style = type.heading,
                            colour = colours.textPrimary,
                            maxLines = if (isWhole) Int.MAX_VALUE else TITLE_LINES,
                            modifier = Modifier.weight(1f).alignByBaseline(),
                        )
                        if (isBeside && time != null) {
                            Text(
                                text = time,
                                style = type.label,
                                colour = colours.textSecondary,
                                maxLines = 1,
                                modifier = Modifier.alignByBaseline(),
                            )
                        }
                    }
                    if (said != null) {
                        Text(
                            text = said,
                            style = type.label,
                            colour = colours.textSecondary,
                            maxLines = if (isWhole) Int.MAX_VALUE else TEXT_LINES,
                        )
                    }
                }
                action?.invoke()
            }
        }
    }
}

// A row swiped aside: it follows the finger, fading as it goes, and let go past [Sizes.nowDismiss] or flung away
// faster than [Sizes.nowSwipeFling], it leaves the way it went and is dismissed ([onDismiss]); else it goes back.
// Where the phone removes animations, it leaves at once.
@Composable
private fun Modifier.swipeAway(onDismiss: (() -> Unit)?): Modifier {
    if (onDismiss == null) return this
    val dismiss by rememberUpdatedState(onDismiss)
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val far = with(density) { Sizes.nowDismiss.toPx() }
    val fling = with(density) { Sizes.nowSwipeFling.toPx() }
    val fade = with(density) { Sizes.nowSwipeFade.toPx() }
    val isStill = remember { isMotionReduced() }
    var width by remember { mutableIntStateOf(0) }
    val drag = rememberDraggableState { delta -> scope.launch { offset.snapTo(offset.value + delta) } }
    return onSizeChanged { width = it.width }
        .graphicsLayer {
            translationX = offset.value
            alpha = (1f - abs(offset.value) / fade).coerceIn(0f, 1f)
        }
        .draggable(
            state = drag,
            orientation = Orientation.Horizontal,
            onDragStopped = { velocity ->
                val moved = offset.value
                val isFlung = abs(velocity) > fling && (moved == 0f || sign(velocity) == sign(moved))
                if (abs(moved) > far || isFlung) {
                    val away = sign(if (moved != 0f) moved else velocity) * width
                    if (isStill) offset.snapTo(away) else offset.animateTo(away, Motion.leave())
                    dismiss()
                } else {
                    offset.animateTo(0f, Motion.turnBack())
                }
            },
        )
}

// Whether [words] in [style] take more than [lines] lines of [width] pixels.
private fun TextMeasurer.isCut(words: String, style: TextStyle, lines: Int, width: Int): Boolean =
    measure(words, style, maxLines = lines, constraints = Constraints(maxWidth = width.coerceAtLeast(0)))
        .hasVisualOverflow

private fun TextMeasurer.width(words: String, style: TextStyle): Int = measure(words, style, maxLines = 1).size.width

// The lines a row's title and its text take until the row shows them whole.
private const val TITLE_LINES = 1
private const val TEXT_LINES = 2

// Between the time and the text it leads: the line's separator, held to the time.
private val AFTER_TIME = Formats.SEPARATOR.replaceFirst(' ', '\u00A0')

// How many times as wide as the text's type is large the words are at the least while the time stands beside the
// title: room for the time and a title of a few words.
private const val TIME_ROOM = 14
