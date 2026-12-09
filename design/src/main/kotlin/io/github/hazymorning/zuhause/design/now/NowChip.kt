package io.github.hazymorning.zuhause.design.now

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.util.lerp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.state.CountBadge
import io.github.hazymorning.zuhause.design.state.Placeholder
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.Lift
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Urgency
import io.github.hazymorning.zuhause.design.theme.WeatherTone
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.block
import io.github.hazymorning.zuhause.design.theme.blockFace
import io.github.hazymorning.zuhause.design.theme.isMotionReduced
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.setWords
import io.github.hazymorning.zuhause.design.theme.tappable
import io.github.hazymorning.zuhause.design.weather.WeatherIcon
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * One of what Home's head tells ([NowChip]): a [title] over a [text], such as "Draußen" over "−1° · Bewölkt" or a
 * window left open over its room, beside a [glyph] on an icon of the weather's [tone], or of its [urgency] where it
 * asks for a look. A screen reader reads it as [description] says. Its [key] tells it from the others as they change.
 */
@Immutable
public data class NowSlide(
    public val key: String,
    public val title: String,
    public val text: String?,
    public val glyph: Glyph,
    public val description: String,
    public val tone: WeatherTone = WeatherTone.Plain,
    public val urgency: Urgency? = null,
)

/**
 * How Home's head turns to another of what it tells ([NowChip]): on its own as the time of one ends ([Itself]), by a
 * swipe across it ([Swipe]), or by a step that a key or a screen reader asks for ([Step]).
 */
public enum class NowTurn { Itself, Swipe, Step }

/**
 * What is going on now, at the end of Home's head: a card set into the page as a block is ([block]), as wide as the
 * widest of its [slides] where the head has the room, or as its place is given, asking no more than the width of its
 * place ([NowChipPlaceholder]), so that the words beside it never wrap anew for what it tells: the [slide] it tells,
 * its glyph on an icon of the slide's colour, as round as a card's icon box ([Radii.control]), raised off the block as
 * a control is ([Lift.Control]), and beside it, a little further than a card's words
 * ([Spacing.nowWords]), the slide's title over its text. Where more than one slide turns, a ring runs around the icon
 * for the time of each ([Timing.nowTurn]), and at its end the head turns to the next ([onTurn]): the words rise away as
 * the next rise in from below, and the glyph shrinks away as the next grows in. A swipe across the head turns it to
 * either side by hand, and a key or a screen reader's action turns it a step up or down. Words too long for their line
 * rest, run along it to their end and rest again ([Timing.runningHold], [Sizes.runningSpeed]), and run back when the
 * same slide begins its time anew, which takes longer for them, up to [Timing.nowTurnLongest]; where the phone removes
 * animations, they end with an ellipsis instead. The icon is the weather's ([NowSlide.tone]) or, where the slide asks
 * for a look, orange or red ([Urgency]), and red breathes over the whole head while a critical slide shows. The [count]
 * of what asks for a look marks the icon from two, "9+" past nine. A tap opens what the head tells ([onTap]); while
 * that is open ([isPaused]), the head turns no further and a slide that comes takes the place of the last at once.
 * [step] and [isSideways] tell how [slide] came: a step onward (1) or back (−1), after a swipe or not. The first time
 * Home shows it ([isIntroduced]), the first slide comes in as if turned to ([onIntroduced]), where more than one will
 * turn. [news] is read out as it comes.
 */
@Composable
public fun NowChip(
    slide: NowSlide,
    slides: List<NowSlide>,
    count: Int,
    onTurn: (step: Int, turn: NowTurn) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    step: Int = 1,
    isSideways: Boolean = false,
    isPaused: Boolean = false,
    isIntroduced: Boolean = true,
    onIntroduced: () -> Unit = {},
    news: String? = null,
) {
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val lengths = remember(density) { Lengths(density) }
    val isStill = remember { isMotionReduced() }
    val canTurn = slides.size > 1
    val latest = rememberUpdatedState(Latest(canTurn = canTurn && !isPaused, onTurn = onTurn))
    val held = remember { Held() }
    var drag by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()

    // The turn that brought [slide], from the slide shown before it, which leaves from where it stood.
    val before = remember { Before() }
    val turn =
        remember(slide.key) {
            val from = before.slide?.takeUnless { isPaused }
            val isIntro = before.slide == null && canTurn && !isIntroduced
            Turn(
                from = from,
                fromCycle = before.cycle,
                start = Snapshot.withoutReadObservation { before.turn?.shownPose(drag, lengths) } ?: Pose(),
                sign = step * if (isSideways && isRtl) -1 else 1,
                isSideways = isSideways,
                isComing = isIntro || from != null,
                isIntro = isIntro,
            )
        }
    // The time of what shows, begun anew with each slide, at the end of each time, and as the head opens or closes.
    var restarts by remember { mutableIntStateOf(0) }
    val cycles = remember { Cycles() }
    val cycle = remember(slide.key, restarts, isPaused) { cycles.next(slide.key, lengths) }
    SideEffect {
        before.slide = slide
        before.turn = turn
        before.cycle = cycle
    }
    LaunchedEffect(turn) {
        held.settling?.cancel()
        drag = 0f
        if (turn.isIntro) onIntroduced()
        turn.play()
    }
    LaunchedEffect(cycle) {
        if (cycle.ran(lengths)) {
            val now = latest.value
            if (now.canTurn && !held.isPressed) now.onTurn(1, NowTurn.Itself)
        }
        restarts++
    }

    val measurer = rememberTextMeasurer()
    val title = Zuhause.type.heading
    val label = Zuhause.type.label
    val all = if (slides.any { it.key == slide.key }) slides else slides + slide
    val line = with(LocalDensity.current) { Spacing.line.roundToPx() }
    val room = remember(all, measurer, title, label, line) { wordsRoom(all, measurer, title, label, line) }
    val next = stringResource(R.string.now_next)
    val previous = stringResource(R.string.now_previous)
    // The width its place gives it reaches the chip itself, which keeps what its words do not take after them.
    Box(modifier, propagateMinConstraints = true) {
        // What comes is read out on its own, politely, whatever the head shows meanwhile.
        Box(
            Modifier.matchParentSize().semantics {
                liveRegion = LiveRegionMode.Polite
                if (news != null) contentDescription = news
            },
        )
        Layout(
            content = {
                Disc(slide = slide, turn = turn, cycle = cycle, isRingShown = canTurn, count = count, lengths = lengths)
                Words(
                    slide = slide,
                    turn = turn,
                    cycle = cycle,
                    drag = { drag },
                    lengths = lengths,
                    isStill = isStill,
                )
            },
            modifier =
            Modifier
                .onKeyEvent { event ->
                    val keyStep = event.key.step(isRtl)
                    val now = latest.value
                    if (event.type != KeyEventType.KeyDown || keyStep == 0 || !now.canTurn) return@onKeyEvent false
                    now.onTurn(keyStep, NowTurn.Step)
                    true
                }
                .tappable(onTap = onTap, label = stringResource(R.string.control_details))
                .clearAndSetSemantics {
                    contentDescription = slide.description
                    if (canTurn && !isPaused) {
                        customActions =
                            listOf(
                                CustomAccessibilityAction(next) {
                                    latest.value.onTurn(1, NowTurn.Step)
                                    true
                                },
                                CustomAccessibilityAction(previous) {
                                    latest.value.onTurn(-1, NowTurn.Step)
                                    true
                                },
                            )
                    }
                }
                .swipes(
                    held = held,
                    canSwipe = { latest.value.canTurn },
                    isRtl = isRtl,
                    lengths = lengths,
                    onDrag = { dx ->
                        held.settling?.cancel()
                        drag = dx
                    },
                    onEnd = { swipe ->
                        val now = latest.value
                        if (swipe != 0 && now.canTurn) {
                            now.onTurn(swipe, NowTurn.Swipe)
                        } else {
                            held.settling =
                                scope.launch {
                                    animate(drag, 0f, animationSpec = Motion.turnBack()) { value, _ -> drag = value }
                                }
                        }
                    },
                )
                .block(HeadShape)
                .pulse(isOn = slide.urgency == Urgency.Critical && !isPaused, isStill = isStill)
                .animateContentSize(Motion.turnIn()),
            measurePolicy = remember(room) { HeadPolicy(room) },
        )
    }
}

/**
 * The place of what is going on now while the home loads: a card as tall as [NowChip] is, by its icon or by its two
 * lines at the phone's font size, and as wide as the least the chip asks, about its width with the weather now alone,
 * or as its place is given, breathing as every placeholder does, so that the head keeps its height and its words as
 * the home comes.
 */
@Composable
public fun NowChipPlaceholder(modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val title = Zuhause.type.heading
    val label = Zuhause.type.label
    val density = LocalDensity.current
    val height =
        remember(measurer, title, label, density) {
            val lines = measurer.lineHeight(title) + measurer.lineHeight(label)
            with(density) { Spacing.inset * 2 + maxOf(Sizes.nowDisc, lines.toDp() + Spacing.line) }
        }
    Placeholder(modifier = modifier.size(width = height * PLACE_WIDTH, height = height))
}

// The icon of the slide that shows, a box as round as a card's icon box ([Radii.control]), its glyph turning with the
// slide, the ring of the time that runs around it while more than one slide turns, and the count of what asks for a
// look on its top end corner.
@Composable
private fun Disc(slide: NowSlide, turn: Turn, cycle: Cycle, isRingShown: Boolean, count: Int, lengths: Lengths) {
    val colours = Zuhause.colours
    val face by animateColorAsState(colours.nowFace(slide.tone, slide.urgency), Motion.weather(), label = "disc")
    val ink = colours.nowInk(slide.urgency)
    val from = turn.from?.takeIf { turn.isLeaving }
    // The last count stays while it fades out, once all but one has gone.
    val last = remember { arrayOfNulls<String>(1) }
    if (count > 1) last[0] = if (count > MOST_COUNT) MANY else count.toString()
    Layout(
        content = {
            Box(
                modifier =
                Modifier
                    .size(Sizes.nowDisc)
                    .cycleRing(
                        cycle = cycle,
                        isShown = isRingShown,
                        ink = ink,
                        lengths = lengths,
                        corner = Radii.control,
                    )
                    .raisedBy(raise = 1f, face = face, shape = IconShape, lift = Lift.Control),
                contentAlignment = Alignment.Center,
            ) {
                key(slide.key) {
                    WeatherIcon(
                        glyph = slide.glyph,
                        tint = ink,
                        modifier = Modifier.graphicsLayer { glyph(turn.shownGlyph(lengths)) },
                        size = Sizes.nowGlyph,
                    )
                }
                if (from != null) {
                    key(from.key) {
                        WeatherIcon(
                            glyph = from.glyph,
                            tint = colours.nowInk(from.urgency),
                            modifier = Modifier.graphicsLayer { glyph(turn.leavingGlyph(lengths)) },
                            size = Sizes.nowGlyph,
                        )
                    }
                }
            }
            AnimatedVisibility(visible = count > 1, enter = fadeIn(Motion.fade()), exit = fadeOut(Motion.fade())) {
                last[0]?.let { CountBadge(count = it, ground = blockFace()) }
            }
        },
    ) { measurables, constraints ->
        val disc = measurables.first().measure(constraints)
        val badge = measurables.getOrNull(1)?.measure(Constraints())
        layout(disc.width, disc.height) {
            disc.placeRelative(x = 0, y = 0)
            // The badge's own face a little above the icon and past its end; it is measured with its gap around it.
            badge?.placeRelative(
                x = disc.width + (Sizes.nowBadgeOut + Sizes.badgeGap).roundToPx() - badge.width,
                y = -(Sizes.nowBadgeRise + Sizes.badgeGap).roundToPx(),
            )
        }
    }
}

// The words of the slide that shows, and of the one that leaves while it does, in a box as tall as the head and wider
// than the words' line by the gap at either side, so that what turns fades at the head's edges rather than being cut.
@Composable
private fun Words(slide: NowSlide, turn: Turn, cycle: Cycle, drag: () -> Float, lengths: Lengths, isStill: Boolean) {
    val from = turn.from?.takeIf { turn.isLeaving }
    Layout(
        content = {
            key(slide.key) { Lines(slide = slide, cycle = cycle, isShown = true, isStill = isStill, lengths = lengths) }
            if (from != null) {
                key(from.key) {
                    Lines(slide = from, cycle = turn.fromCycle, isShown = false, isStill = isStill, lengths = lengths)
                }
            }
        },
        modifier = Modifier.turnFade(turn, lengths),
    ) { measurables, constraints ->
        val gap = Spacing.nowWords.roundToPx()
        val line = Constraints(maxWidth = (constraints.maxWidth - gap * 2).coerceAtLeast(0))
        val slides = measurables.map { it.measure(line) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            slides.forEachIndexed { index, words ->
                val y = (constraints.maxHeight - words.height) / 2
                if (index == 0) {
                    words.placeRelativeWithLayer(x = gap, y = y) { pose(turn.shownPose(drag(), lengths)) }
                } else {
                    words.placeRelativeWithLayer(x = gap, y = y) { pose(turn.leavingPose(lengths)) }
                }
            }
        }
    }
}

// A slide's title over its text, each on one line, a line's gap apart as a card's name and state are.
@Composable
private fun Lines(slide: NowSlide, cycle: Cycle?, isShown: Boolean, isStill: Boolean, lengths: Lengths) {
    val colours = Zuhause.colours
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
        RunningLine(slide.title, Zuhause.type.heading, colours.textPrimary, cycle, TITLE, isShown, isStill, lengths)
        slide.text?.let { text ->
            RunningLine(text, Zuhause.type.label, colours.textSecondary, cycle, TEXT, isShown, isStill, lengths)
        }
    }
}

// Words on one line. Longer than it, they run along it as far as the time of the slide has come ([cycle]), fading at
// the edge they pass; a slide that leaves keeps them where they stood. Where the phone removes animations, they end
// with an ellipsis instead. The slide that shows tells its time how far its lines run over ([Cycle.measured]).
@Composable
private fun RunningLine(
    words: String,
    style: TextStyle,
    colour: Color,
    cycle: Cycle?,
    line: Int,
    isShown: Boolean,
    isStill: Boolean,
    lengths: Lengths,
) {
    val run = remember { LineRun() }
    Text(
        text = words,
        style = style,
        colour = colour,
        maxLines = 1,
        modifier =
        Modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                if (run.over > 0) {
                    val shift = cycle?.shift(run.over, lengths) ?: 0f
                    drawRect(brush = runFade(shift, run.over, lengths.runningFade), blendMode = BlendMode.DstIn)
                }
            }
            .clipToBounds()
            .layout { measurable, constraints ->
                val width = constraints.maxWidth
                val words =
                    if (isStill) {
                        measurable.measure(constraints)
                    } else {
                        measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
                    }
                val over = words.width - width
                run.over = if (over > OVER_LEAST) over else 0
                if (isShown) cycle?.measured(line = line, over = run.over, width = width)
                layout(min(words.width, width), words.height) {
                    words.placeRelativeWithLayer(x = 0, y = 0) {
                        val shift = cycle?.shift(run.over, lengths) ?: 0f
                        translationX = if (layoutDirection == LayoutDirection.Rtl) -shift else shift
                    }
                }
            },
    )
}

// Black where the words show whole, fading to nothing over [fade] at an edge they run past: at the start once they
// have run, at the end while they have further to run. Right to left, the start is on the right.
private fun DrawScope.runFade(shift: Float, over: Int, fade: Float): Brush {
    val start = min(fade, -shift) / size.width
    val end = min(fade, over + shift) / size.width
    val stops =
        arrayOf(
            0f to if (start > 0f) Color.Transparent else Color.Black,
            start to Color.Black,
            1f - end to Color.Black,
            1f to if (end > 0f) Color.Transparent else Color.Black,
        )
    return if (layoutDirection == LayoutDirection.Rtl) {
        Brush.horizontalGradient(*stops, startX = size.width, endX = 0f)
    } else {
        Brush.horizontalGradient(*stops)
    }
}

// While a slide leaves, the words fade at the head's top and bottom as they rise, or at its sides after a swipe.
private fun Modifier.turnFade(turn: Turn, lengths: Lengths): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (turn.isLeaving) {
                val edge = if (turn.isSideways) lengths.gap else lengths.turnFade
                drawRect(brush = edgeFade(edge, isAcross = turn.isSideways), blendMode = BlendMode.DstIn)
            }
        }
        .clipToBounds()

// Black in the middle, fading to nothing over [edge] at both ends, across or up and down.
private fun DrawScope.edgeFade(edge: Float, isAcross: Boolean): Brush {
    val stop = (edge / if (isAcross) size.width else size.height).coerceIn(0f, HALF)
    val stops = arrayOf(0f to Color.Transparent, stop to Color.Black, 1f - stop to Color.Black, 1f to Color.Transparent)
    return if (isAcross) Brush.horizontalGradient(*stops) else Brush.verticalGradient(*stops)
}

// The ring of the time of the slide that shows, around the icon, where a card icon's ring of waiting is, as round as
// the icon and the gap around it: it runs around from the middle of its top as the time does, in the glyph's ink, and
// fades over the last of it.
private fun Modifier.cycleRing(cycle: Cycle, isShown: Boolean, ink: Color, lengths: Lengths, corner: Dp): Modifier =
    drawWithCache {
        val inset = Sizes.pendingRingInset.toPx()
        val around = Rect(left = -inset, top = -inset, right = size.width + inset, bottom = size.height + inset)
        val measure = PathMeasure().apply { setPath(outlineFromTop(around, corner.toPx() + inset), true) }
        val length = measure.length
        val ring = Path()
        val stroke = Stroke(width = Sizes.pendingRing.toPx())
        onDrawWithContent {
            drawContent()
            if (!isShown) return@onDrawWithContent
            val done = (cycle.elapsed.toFloat() / cycle.length(lengths)).coerceIn(0f, 1f)
            if (done <= 0f) return@onDrawWithContent
            val fading = (1f - done) / Motion.cycleFade
            ring.rewind()
            measure.getSegment(0f, length * done, ring, startWithMoveTo = true)
            drawPath(path = ring, color = ink, alpha = Alphas.cycleRing * fading.coerceAtMost(1f), style = stroke)
        }
    }

// The outline of [around] with its corners [round] round, from the middle of its top on around as a clock's hands go,
// as the time of a slide runs.
private fun outlineFromTop(around: Rect, round: Float): Path =
    Path().apply {
        val left = around.left
        val top = around.top
        val right = around.right
        val bottom = around.bottom
        val across = round * 2
        moveTo(around.center.x, top)
        lineTo(right - round, top)
        arcTo(Rect(right - across, top, right, top + across), TOP, QUARTER_TURN, forceMoveTo = false)
        lineTo(right, bottom - round)
        arcTo(Rect(right - across, bottom - across, right, bottom), RIGHT, QUARTER_TURN, forceMoveTo = false)
        lineTo(left + round, bottom)
        arcTo(Rect(left, bottom - across, left + across, bottom), BOTTOM, QUARTER_TURN, forceMoveTo = false)
        lineTo(left, top + round)
        arcTo(Rect(left, top, left + across, top + across), LEFT, QUARTER_TURN, forceMoveTo = false)
        close()
    }

// The red of a critical slide breathing over the head's face, under what lies on it; where the phone removes
// animations it stands still at its strength.
@Composable
private fun Modifier.pulse(isOn: Boolean, isStill: Boolean): Modifier {
    if (!isOn) return this
    val colour = Zuhause.colours.warning
    val head = HeadShape
    val strength: State<Float> =
        if (isStill) {
            remember { mutableFloatStateOf(Alphas.pulse) }
        } else {
            rememberInfiniteTransition(label = "pulse").animateFloat(
                initialValue = 0f,
                targetValue = Alphas.pulse,
                animationSpec = infiniteRepeatable(Motion.pulse(), RepeatMode.Reverse),
                label = "breath",
            )
        }
    return drawBehind {
        drawOutline(head.createOutline(size, layoutDirection, this), colour, alpha = strength.value)
    }
}

// A swipe across the head: a finger that moves across it further than the touch slop, more across than up or down,
// drags its words along ([onDrag]) while it can turn ([canSwipe]); let go past [Sizes.nowSwipe], or faster than
// [Sizes.nowSwipeFling] on the whole way, it turns the head a step to the side the words went ([onEnd]), else it lets
// them go back (0). What moves up or down is the page's. While a finger is down, the head turns on its own no further.
private fun Modifier.swipes(
    held: Held,
    canSwipe: () -> Boolean,
    isRtl: Boolean,
    lengths: Lengths,
    onDrag: (Float) -> Unit,
    onEnd: (step: Int) -> Unit,
): Modifier =
    pointerInput(isRtl, lengths) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            held.isPressed = true
            var isDragging = false
            var isEnded = false
            var dx = 0f
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        if (isDragging) {
                            change.consume()
                            val time = (change.uptimeMillis - down.uptimeMillis).coerceAtLeast(1)
                            val isSwipe = abs(dx) > lengths.swipe || abs(dx) / time > lengths.fling
                            isEnded = true
                            onEnd(if (isSwipe) stepAcross(dx, isRtl) else 0)
                        }
                        break
                    }
                    val moved = change.position - down.position
                    if (!isDragging) {
                        if (change.isConsumed) break
                        val isAcross =
                            abs(moved.x) > viewConfiguration.touchSlop && abs(moved.x) >= abs(moved.y) * SLANT
                        if (!isAcross || !canSwipe()) {
                            // The page may take the finger as it scrolls.
                            awaitPointerEvent(PointerEventPass.Final)
                            if (change.isConsumed) break
                            continue
                        }
                        isDragging = true
                    }
                    dx = moved.x
                    change.consume()
                    onDrag(dx)
                }
            } finally {
                held.isPressed = false
                if (isDragging && !isEnded) onEnd(0)
            }
        }
    }

// The step a swipe takes: onward as the words go towards the start, back as they go towards the end.
private fun stepAcross(dx: Float, isRtl: Boolean): Int {
    val step = if (dx < 0f) 1 else -1
    return if (isRtl) -step else step
}

// The step an arrow key takes: onward to the end or down, back to the start or up.
private fun Key.step(isRtl: Boolean): Int {
    val across = if (isRtl) -1 else 1
    return when (this) {
        Key.DirectionRight -> across
        Key.DirectionLeft -> -across
        Key.DirectionDown -> 1
        Key.DirectionUp -> -1
        else -> 0
    }
}

// The icon at its inset and, beside it after the gap, the words' box, as tall as the card. The words have as much of
// the width as the chip is given, up to the widest slide's; the least it asks is its place's, whatever the slides. A
// chip given more width than its words ask, as a column of Home's, keeps the rest after them.
private class HeadPolicy(private val room: WordsRoom) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val inset = Spacing.inset.roundToPx()
        val gap = Spacing.nowWords.roundToPx()
        val disc = measurables[0].measure(Constraints())
        val words = (constraints.maxWidth - ends()).coerceIn(0, room.most)
        val width = constraints.constrainWidth(ends() + words)
        val height = constraints.constrainHeight(inset * 2 + max(disc.height, room.height))
        val box = measurables[1].measure(Constraints.fixed(width = words + gap * 2, height = height))
        return layout(width, height) {
            disc.placeRelative(x = inset, y = (height - disc.height) / 2)
            box.placeRelative(x = inset + disc.width, y = 0)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        (tall() * PLACE_WIDTH).roundToInt()

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        ends() + room.most

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        tall()

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        tall()

    // The inset at either end, the icon and the gap after it.
    private fun Density.ends(): Int = (Spacing.inset * 2 + Sizes.nowDisc + Spacing.nowWords).roundToPx()

    private fun Density.tall(): Int = Spacing.inset.roundToPx() * 2 + max(Sizes.nowDisc.roundToPx(), room.height)
}

// The room the slides' words ask for, in pixels: the width of the widest ([most]), as wide as its longer line, and the
// height of a title over a text, a [line]'s gap apart.
@Immutable
private class WordsRoom(val most: Int, val height: Int)

private fun wordsRoom(
    slides: List<NowSlide>,
    measurer: TextMeasurer,
    title: TextStyle,
    label: TextStyle,
    line: Int,
): WordsRoom {
    fun width(words: String, style: TextStyle): Int =
        measurer.measure(setWords(words, style), style, maxLines = 1, softWrap = false).size.width
    val widths = slides.map { slide -> max(width(slide.title, title), slide.text?.let { width(it, label) } ?: 0) }
    return WordsRoom(most = widths.max(), height = measurer.lineHeight(title) + line + measurer.lineHeight(label))
}

// The height of a line in [style].
private fun TextMeasurer.lineHeight(style: TextStyle): Int = measure("", style, maxLines = 1).size.height

/** The face of the disc of what is going on now: orange or red where it asks for a look ([urgency]), else [tone]'s. */
internal fun Colours.nowFace(tone: WeatherTone, urgency: Urgency?): Color = urgency?.let(::urgent) ?: weather(tone)

/** The ink of the glyph on that disc. */
internal fun Colours.nowInk(urgency: Urgency?): Color = urgency?.let(::urgentInk) ?: textPrimary

// What the head's motion measures, in pixels at the screen's density, and how fast words run, in pixels a millisecond.
private class Lengths(density: Density) {
    val rise: Float
    val side: Float
    val blur: Float
    val glyphBlur: Float
    val turnFade: Float
    val gap: Float
    val swipe: Float
    val fling: Float
    val swipeFade: Float
    val runningFade: Float
    val speed: Float

    init {
        with(density) {
            rise = Sizes.nowTurnRise.toPx()
            side = Sizes.nowTurnSide.toPx()
            blur = Sizes.nowTurnBlur.toPx()
            glyphBlur = Sizes.nowTurnGlyphBlur.toPx()
            turnFade = Sizes.nowTurnFade.toPx()
            gap = Spacing.nowWords.toPx()
            swipe = Sizes.nowSwipe.toPx()
            fling = Sizes.nowSwipeFling.toPx() / MILLIS_A_SECOND
            swipeFade = Sizes.nowSwipeFade.toPx()
            runningFade = Sizes.runningFade.toPx()
            speed = Sizes.runningSpeed.toPx() / MILLIS_A_SECOND
        }
    }
}

// What the chip acts on as it is now, for what happens later: whether it can turn, and what turns it.
private class Latest(val canTurn: Boolean, val onTurn: (step: Int, turn: NowTurn) -> Unit)

// Whether a finger is down on the head, and the words going back after a drag that did not turn it.
private class Held {
    var isPressed = false
    var settling: Job? = null
}

// The slide the head showed, the turn that brought it and its time, as last composed.
private class Before {
    var slide: NowSlide? = null
    var turn: Turn? = null
    var cycle: Cycle? = null
}

// How a slide's words stand, moved by [x] and [y], seen as far as [alpha] and blurred by [blur], in pixels.
@Immutable
private data class Pose(val x: Float = 0f, val y: Float = 0f, val alpha: Float = 1f, val blur: Float = 0f)

// How a glyph stands on the icon: seen as far as [alpha], at [scale] of its size and blurred by [blur], in pixels.
@Immutable
private data class GlyphPose(val alpha: Float, val scale: Float, val blur: Float)

// A turn of the head to a slide, from [from] if it came from one, whose words leave from where they stood ([start])
// and keep where their time had run them ([fromCycle]): [sign] the way it goes, 1 up or towards the start, and
// [isSideways] after a swipe. [come] is how far the slide has come in, [away] how far [from] has gone.
@Stable
private class Turn(
    val from: NowSlide?,
    val fromCycle: Cycle?,
    val start: Pose,
    val sign: Int,
    val isSideways: Boolean,
    isComing: Boolean,
    val isIntro: Boolean,
) {
    private val come = Animatable(if (isComing) 0f else 1f)
    private val away = Animatable(0f)
    var isLeaving by mutableStateOf(from != null)
        private set

    suspend fun play() {
        coroutineScope {
            if (from != null) launch { away.animateTo(1f, Motion.turnAway()) }
            if (come.value < 1f) launch { come.animateTo(1f, if (isIntro) Motion.turnFirst() else Motion.turnIn()) }
        }
        isLeaving = false
    }

    // The slide that comes, from as far the other way as [from] goes, and as far as a finger drags it ([drag]).
    fun shownPose(drag: Float, lengths: Lengths): Pose {
        val left = 1f - come.value
        val along = sign * left * if (isSideways) lengths.side else lengths.rise
        return Pose(
            x = (if (isSideways) along else 0f) + drag * Motion.dragFollow,
            y = if (isSideways) 0f else along,
            alpha = come.value.coerceIn(0f, 1f) * max(Alphas.dragLeast, 1f - abs(drag) / lengths.swipeFade),
            blur = left.coerceAtLeast(0f) * lengths.blur,
        )
    }

    fun leavingPose(lengths: Lengths): Pose {
        val gone = away.value
        return Pose(
            x = lerp(start.x, if (isSideways) -sign * lengths.side else 0f, gone),
            y = lerp(start.y, if (isSideways) 0f else -sign * lengths.rise, gone),
            alpha = lerp(start.alpha, 0f, gone),
            blur = lerp(start.blur, lengths.blur, gone),
        )
    }

    fun shownGlyph(lengths: Lengths): GlyphPose {
        val came = come.value
        return GlyphPose(
            alpha = came.coerceIn(0f, 1f),
            scale = lerp(Motion.turnGlyph, 1f, came),
            blur = (1f - came).coerceAtLeast(0f) * lengths.glyphBlur,
        )
    }

    fun leavingGlyph(lengths: Lengths): GlyphPose {
        val gone = away.value
        return GlyphPose(alpha = 1f - gone, scale = lerp(1f, Motion.turnGlyph, gone), blur = gone * lengths.glyphBlur)
    }
}

private fun GraphicsLayerScope.pose(pose: Pose) {
    translationX = pose.x
    translationY = pose.y
    alpha = pose.alpha
    renderEffect = blurred(pose.blur)
}

private fun GraphicsLayerScope.glyph(pose: GlyphPose) {
    alpha = pose.alpha
    scaleX = pose.scale
    scaleY = pose.scale
    renderEffect = blurred(pose.blur)
}

private fun blurred(radius: Float): RenderEffect? =
    if (radius < BLUR_LEAST) null else BlurEffect(radius, radius, TileMode.Decal)

// One time of the slide [key] in the head, the time it shows before it turns, as long as its words need to run along
// their lines: how long it has run ([elapsed], by the frame clock), whether its words run back to where they began
// ([isBack]), after a time that ran them to their end, and how far its longest line runs over ([over], in pixels, as
// its lines are measured). A change of the words' width ends it ([isResized]).
@Stable
private class Cycle(val key: String, val isBack: Boolean) {
    var elapsed by mutableLongStateOf(0L)
    var over = 0
        private set
    var isResized = false
        private set
    private val overs = IntArray(LINES)
    private var width = UNMEASURED

    fun measured(line: Int, over: Int, width: Int) {
        overs[line] = over
        this.over = overs.max()
        if (this.width != UNMEASURED && this.width != width) isResized = true
        this.width = width
    }

    // How long the time is: [Timing.nowTurn], or as long as the words rest, run and rest again, up to the longest.
    fun length(lengths: Lengths): Long {
        val turn = Timing.nowTurn.inWholeMilliseconds
        if (over <= 0) return turn
        val run = Timing.runningHold.inWholeMilliseconds * 2 + running(lengths)
        return max(turn, min(run, Timing.nowTurnLongest.inWholeMilliseconds))
    }

    // Where a line [over] its line by that much stands: rested at its start, run along as far as the time has come,
    // or back again; never further than its end.
    fun shift(over: Int, lengths: Lengths): Float {
        val gone = (elapsed - Timing.runningHold.inWholeMilliseconds).coerceAtLeast(0L) * lengths.speed
        val go = min(gone, over.toFloat())
        return if (isBack) go - over else -go
    }

    // Whether the words ran all the way.
    fun hasRun(lengths: Lengths): Boolean =
        over > 0 &&
            Snapshot.withoutReadObservation { elapsed } >= Timing.runningHold.inWholeMilliseconds + running(lengths)

    // Runs the time frame by frame, true where it ran out; false where it ends early, as the head went out of sight
    // for longer than [Timing.nowAway] or its words were given another width.
    suspend fun ran(lengths: Lengths): Boolean {
        val away = Timing.nowAway.inWholeMilliseconds
        val start = withInfiniteAnimationFrameMillis { it }
        var last = start
        while (true) {
            val now = withInfiniteAnimationFrameMillis { it }
            if (now - last > away || isResized) return false
            last = now
            elapsed = now - start
            if (elapsed >= length(lengths)) return true
        }
    }

    private fun running(lengths: Lengths): Long = (over / lengths.speed).roundToLong()
}

// Each time of the head after the last: its words run back where the last of the same slide ran them to their end.
private class Cycles {
    private var last: Cycle? = null

    fun next(key: String, lengths: Lengths): Cycle {
        val before = last
        val isBack = before != null && before.key == key && !before.isBack && before.hasRun(lengths)
        return Cycle(key, isBack).also { last = it }
    }
}

// How far a line runs over its line, in pixels, as last measured.
private class LineRun {
    var over = 0
}

// The head as a card is, and its icon as a card's icon box is.
private val HeadShape: Shape
    @Composable @ReadOnlyComposable
    get() = rounded(Radii.card)

private val IconShape: Shape
    @Composable @ReadOnlyComposable
    get() = rounded(Radii.control)

// How many of its heights wide the place is, and the least the chip asks: as wide as the chip with the weather now
// alone.
private const val PLACE_WIDTH = 2f

// Words over their line by no more than a pixel fit it.
private const val OVER_LEAST = 1

// A blur of less than half a pixel is none.
private const val BLUR_LEAST = 0.5f

// A drag is a swipe where it goes at least this much more across than up or down.
private const val SLANT = 1.5f

// The most the count tells in figures, and what it tells past it.
private const val MOST_COUNT = 9
private const val MANY = "9+"

private const val TITLE = 0
private const val TEXT = 1
private const val LINES = 2
private const val UNMEASURED = -1
private const val HALF = 0.5f
private const val MILLIS_A_SECOND = 1000f

// Where the ring's corners begin, in degrees around their middle as a clock's hands go from three o'clock, and how far
// each goes.
private const val TOP = -90f
private const val RIGHT = 0f
private const val BOTTOM = 90f
private const val LEFT = 180f
private const val QUARTER_TURN = 90f
