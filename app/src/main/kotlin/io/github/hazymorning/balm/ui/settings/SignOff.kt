package io.github.hazymorning.balm.ui.settings

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.ui.theme.BalmTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * What Settings ends on, as a book ends on its colophon: a mandala in the shapes of the app's mark, drawn in fine,
 * faint lines as the ground of the app's [name], which stands in its middle in the lettering of the logo.
 *
 * It is made of what the mark is made of, rings, arcs that leave a ring and wind inwards, and dots, three times over
 * and more. In its middle, under the name, ripples widen as on still water. Around them six arcs, where the mark has
 * two, leave its ring and wind in towards the name, as the mark's do. Round that ring stands a crown of twelve arches,
 * each over the next, which together make as many petals, a dot in each; round the crown, a ring of points, every sixth
 * larger, and a last ring that holds it all.
 *
 * It comes each time it is shown ([isShown]), and goes once it is not, to come anew: its ring draws itself round from
 * the top, its arcs leave it one after another, the arches of its crown rise one after another round it, a dot showing
 * in each petal as its arch closes over it, the points show as a sweep passes them and its outer ring draws itself
 * round, every line starting as softly as it ends; from halfway on, the name rises a little into its place as it fades
 * in, slowly enough that it never springs into sight. Meanwhile the whole of it turns the last of its way into its
 * place, and turns on from there without a stop. Then, for as long as it is in sight, it lives on as slowly as a tide:
 * it turns on, the way its arcs wind, ripples widen from its middle, and a light goes round it, catching its lines as
 * it passes. Where the phone plays no animations, it rests, whole.
 */
@Composable
fun SignOff(name: String, isShown: Boolean, modifier: Modifier = Modifier) {
    val palette = BalmTheme.palette
    val wordmark = painterResource(R.drawable.brand_wordmark)
    val time = rememberMandalaTime(isShown)
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .height(ART)
            .mandala(time = time, ink = palette.ink),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = wordmark,
            contentDescription = name,
            colorFilter = ColorFilter.tint(palette.inkMuted),
            modifier =
            Modifier
                .width(NAME)
                .aspectRatio(wordmark.intrinsicSize.width / wordmark.intrinsicSize.height)
                .graphicsLayer {
                    val shown = eased(time.longValue, NAME_FROM, NAME_TO)
                    alpha = shown
                    translationY = (1f - shown) * RISE.toPx()
                },
        )
    }
}

// How long the mandala has been coming, in milliseconds: none until it is shown, then ticking with the frames, as
// slowly as the phone plays its animations, and none again once it is not shown; at once come, and held there, where
// the phone plays none. Its coming is a finite animation; its life after, an endless one, which a test holds still.
@Composable
private fun rememberMandalaTime(isShown: Boolean): LongState {
    val time = remember { mutableLongStateOf(0L) }
    LaunchedEffect(isShown) {
        if (!isShown) {
            time.longValue = 0L
            return@LaunchedEffect
        }
        val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        if (scale == 0f) {
            time.longValue = maxOf(time.longValue, COME)
            return@LaunchedEffect
        }
        val from = time.longValue
        val start = withFrameMillis { it }
        val tick = { frame: Long -> time.longValue = from + ((frame - start) / scale).toLong() }
        while (time.longValue < LIVING) withFrameMillis(tick)
        while (true) withInfiniteAnimationFrameMillis(tick)
    }
    return time
}

// The mandala behind the name, in [ink], as far as [time] has come. It is drawn on a layer of its own, so that the
// light going round it can pass over all its lines at once: they are drawn as strong as where the light is, and the
// light, laid over them, takes them down to their own strength everywhere else.
private fun Modifier.mandala(time: LongState, ink: Color): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithCache {
            val line = LINE.toPx()
            val mandala = Mandala(centre = size.center, radius = (ART.toPx() - line) / 2)
            val stroke = Stroke(width = line, cap = StrokeCap.Round)
            val part = Path()
            onDrawWithContent {
                val now = time.longValue
                if (now > 0L) {
                    val light = eased(now, LIGHT_FROM, LIGHT_TO)
                    val strength = ART_STRENGTH * (1f + SHEEN * light)
                    val turn = (eased(now, 0f, TURN_TO) - 1f) * TURN + drift(now)
                    rotate(degrees = turn, pivot = mandala.centre) {
                        drawRings(mandala, now, ink, strength, stroke)
                        drawCurves(mandala.arms, now, ink, strength, stroke, part)
                        drawCurves(mandala.arches, now, ink, strength, stroke, part)
                        drawDots(mandala, now, ink, strength, line)
                    }
                    drawRipples(mandala, now, ink.copy(alpha = strength * RIPPLE_WEIGHT), stroke)
                    if (light > 0f) {
                        // The light, round from the top, the way the mandala turns.
                        val at = (now - COME) * FULL_TURN / SHEEN_ROUND - QUARTER_TURN
                        rotate(degrees = at, pivot = mandala.centre) {
                            drawCircle(
                                brush = if (light < 1f) lightBrush(mandala.centre, light) else mandala.light,
                                radius = mandala.radius * LIGHT_REACH,
                                center = mandala.centre,
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    }
                }
                drawContent()
            }
        }

// The ring the arcs leave and the one that holds it all, each drawing itself round from the top.
private fun DrawScope.drawRings(mandala: Mandala, now: Long, ink: Color, strength: Float, stroke: Stroke) {
    RINGS.forEach { ring ->
        val drawn = eased(now, ring.from, ring.from + RING_DRAW)
        if (drawn == 0f) return@forEach
        val reach = ring.reach * mandala.radius
        drawArc(
            color = ink.copy(alpha = strength * ring.weight),
            startAngle = -QUARTER_TURN,
            sweepAngle = FULL_TURN * drawn,
            useCenter = false,
            topLeft = mandala.centre - Offset(reach, reach),
            size = Size(reach * 2, reach * 2),
            style = stroke,
        )
    }
}

// As much of each of [curves] as has come, from its start.
private fun DrawScope.drawCurves(
    curves: List<Curve>,
    now: Long,
    ink: Color,
    strength: Float,
    stroke: Stroke,
    part: Path,
) {
    curves.forEach { curve ->
        val drawn = eased(now, curve.from, curve.from + curve.drawing)
        if (drawn == 0f) return@forEach
        val colour = ink.copy(alpha = strength * curve.weight)
        if (drawn == 1f) {
            drawPath(curve.path, colour, style = stroke)
        } else {
            part.reset()
            curve.measure.getSegment(0f, curve.length * drawn, part, startWithMoveTo = true)
            drawPath(part, colour, style = stroke)
        }
    }
}

// The dot in each petal, as its arch closes over it, and the ring of points, each as the sweep round from the top
// passes it, [line] being a line's width.
private fun DrawScope.drawDots(mandala: Mandala, now: Long, ink: Color, strength: Float, line: Float) {
    val petal = ink.copy(alpha = strength * PETAL_DOT_WEIGHT)
    mandala.petalDots.forEachIndexed { index, dot ->
        val from = archFrom(index - 1) + ARCH_DRAW * ARCH_OVER_DOT
        val seen = eased(now, from, from + DOT_FADE)
        if (seen > 0f) drawCircle(petal.copy(alpha = petal.alpha * seen), radius = line * PETAL_DOT / 2, center = dot)
    }
    val point = ink.copy(alpha = strength * POINT_WEIGHT)
    if (now >= (POINTS_FROM + POINTS_SWEEP + DOT_FADE) * COME) {
        drawPoints(mandala.points, PointMode.Points, point, strokeWidth = line * POINT, cap = StrokeCap.Round)
        drawPoints(mandala.marks, PointMode.Points, point, strokeWidth = line * MARK, cap = StrokeCap.Round)
        return
    }
    mandala.places.forEachIndexed { place, at ->
        val from = POINTS_FROM + place.toFloat() / POINTS_ROUND * POINTS_SWEEP
        val seen = eased(now, from, from + DOT_FADE)
        val width = line * if (isMark(place)) MARK else POINT
        if (seen > 0f) drawCircle(point.copy(alpha = point.alpha * seen), radius = width / 2, center = at)
    }
}

// The ripples, which widen from the middle to the arcs' ends, strongest on their way, and fade as they go.
private fun DrawScope.drawRipples(mandala: Mandala, now: Long, colour: Color, stroke: Stroke) {
    val coming = eased(now, RIPPLES_FROM, RIPPLES_TO)
    if (coming == 0f) return
    val since = now - RIPPLES_FROM * COME
    repeat(RIPPLES) { index ->
        val life = (since / RIPPLE_ROUND + index.toFloat() / RIPPLES) % 1f
        val reach = RIPPLE_SMALLEST + life * (RIPPLE_LARGEST - RIPPLE_SMALLEST)
        val alpha = coming * sin(PI.toFloat() * life) * (1f - life * RIPPLE_FADING)
        drawCircle(
            color = colour.copy(alpha = colour.alpha * alpha),
            radius = reach * mandala.radius,
            center = mandala.centre,
            style = stroke,
        )
    }
}

// How far the mandala has turned on at [now], in degrees, once its turn into place has ended: once round in the
// drift's time, gathering its pace from a stand until the light has come, so that its turn flows on without a stop.
private fun drift(now: Long): Float {
    val from = TURN_TO * COME
    val gathering = (LIGHT_TO - TURN_TO) * COME
    val since = (now - from).coerceAtLeast(0f)
    val moved = if (since < gathering) since * since / (2 * gathering) else since - gathering / 2
    return moved * FULL_TURN / DRIFT_ROUND
}

// How far a part that comes between [from] and [to], as shares of the mandala's coming, has come at [now], eased.
private fun eased(now: Long, from: Float, to: Float): Float {
    val way = ((now - from * COME) / ((to - from) * COME)).coerceIn(0f, 1f)
    return EASING.transform(way)
}

// The light laid over the mandala, as strong as [light] has come: whole where it is, at the right, and as much less
// elsewhere as the lines are drawn stronger than their own strength, softly between.
private fun lightBrush(centre: Offset, light: Float): Brush {
    val most = 1f + SHEEN * light
    val stops =
        Array(LIGHT_STOPS + 1) { step ->
            val share = step.toFloat() / LIGHT_STOPS
            val degrees = (share * FULL_TURN).let { if (it > HALF_TURN) it - FULL_TURN else it }
            val near = exp(-(degrees * degrees) / (2 * LIGHT_WIDTH * LIGHT_WIDTH))
            share to Color.Black.copy(alpha = (1f + SHEEN * light * near) / most)
        }
    return Brush.sweepGradient(*stops, center = centre)
}

// A curve of the mandala: its [path], how strong it is against the others ([weight]), and when it starts to draw
// itself ([from]) and how long it takes ([drawing]), as shares of the mandala's coming.
private class Curve(val path: Path, val weight: Float, val from: Float, val drawing: Float) {
    val measure = PathMeasure().apply { setPath(path, forceClosed = false) }
    val length = measure.length
}

// A ring of the mandala: how far out it lies, against its radius, how strong it is and when it starts to draw itself.
private class Ring(val reach: Float, val weight: Float, val from: Float)

// The mandala around [centre], its outer ring at [radius], laid out once for its size. Angles go clockwise from the
// right, as on the screen; all it holds starts from the top.
private class Mandala(val centre: Offset, val radius: Float) {
    // The ring of points: every place round it, those that are points and those that are its larger marks.
    val places = List(POINTS_ROUND) { place -> at(POINTS_REACH, place * FULL_TURN / POINTS_ROUND - QUARTER_TURN) }
    val points = places.filterIndexed { place, _ -> !isMark(place) }
    val marks = places.filterIndexed { place, _ -> isMark(place) }

    // The dot in each petal: over each foot of the crown, under the top of the arch that spans it.
    val petalDots = List(ARCHES) { index -> at(PETAL_DOT_REACH, index * ARCH_STEP - QUARTER_TURN) }

    // The arcs: each leaves the ring along it, so that it seems to grow out of it, winds in, and settles, running
    // along a circle again, where its end looks at the name; one leaves where another ends.
    val arms =
        List(ARMS) { index ->
            val start = index * FULL_TURN / ARMS - QUARTER_TURN
            Curve(
                path =
                line(start, ARM_SWEEP) { way ->
                    val left = (1f + cos(PI.toFloat() * way)) / 2
                    ARMS_END + (RING - ARMS_END) * left
                },
                weight = ARM_WEIGHT,
                from = ARMS_FROM + index * ARMS_AFTER,
                drawing = ARM_DRAW,
            )
        }

    // The crown: arches, each a circle's arc from one foot to the next but one, so that each stands over the foot
    // between and every two cross over it, and together they make a petal over each foot.
    val arches =
        List(ARCHES) { index ->
            val half = radians(ARCH_SPAN / 2)
            val chord = RING * sin(half)
            val round = (chord * chord + ARCH_RISE * ARCH_RISE) / (2 * ARCH_RISE)
            Curve(
                path =
                line(index * ARCH_STEP - QUARTER_TURN, ARCH_SPAN) { way ->
                    val across = (way - 0.5f) * 2 * chord
                    RING + sqrt((round * round - across * across).coerceAtLeast(0f)) - (round - ARCH_RISE)
                },
                weight = ARCH_WEIGHT,
                from = archFrom(index),
                drawing = ARCH_DRAW,
            )
        }

    val light = lightBrush(centre, light = 1f)

    private fun at(reach: Float, degrees: Float): Offset {
        val angle = radians(degrees)
        return Offset(centre.x + reach * radius * cos(angle), centre.y + reach * radius * sin(angle))
    }

    // A line from [from] degrees clockwise over [sweep] degrees, in fine steps, [reach] out at each share of its way.
    private fun line(from: Float, sweep: Float, reach: (Float) -> Float): Path =
        Path().apply {
            val steps = (sweep / STEP).toInt()
            repeat(steps + 1) { step ->
                val way = step.toFloat() / steps
                val point = at(reach(way), from + sweep * way)
                if (step == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
            }
        }
}

private fun isMark(place: Int): Boolean = place % MARK_EVERY == 0

private fun archFrom(index: Int): Float = ARCHES_FROM + Math.floorMod(index, ARCHES) * ARCHES_AFTER

private fun radians(degrees: Float): Float = degrees * PI.toFloat() / HALF_TURN

// How far out each part lies, as shares of the mandala's radius: the ring the arcs leave, where they end, how far the
// crown's arches rise over it and where the dot in each petal lies, the ring of points, and the rings.
private const val RING = 0.712f
private const val ARMS_END = 0.404f
private const val ARCH_RISE = 0.163f
private const val PETAL_DOT_REACH = 0.785f
private const val POINTS_REACH = 0.942f
private val RINGS =
    listOf(
        Ring(reach = RING, weight = 1f, from = 0f),
        Ring(reach = 1f, weight = 0.5f, from = 0.22f),
    )

// The arcs: how many, how far round each winds, in degrees, and how strong they are.
private const val ARMS = 6
private const val ARM_SWEEP = 180f
private const val ARM_WEIGHT = 1f

// The crown: how many arches, a foot every so many degrees, each spanning two of those, and how strong they are; the
// dot in each petal, against a line's width, and how strong.
private const val ARCHES = 12
private const val ARCH_STEP = 30f
private const val ARCH_SPAN = 60f
private const val ARCH_WEIGHT = 0.8f
private const val PETAL_DOT = 1.6f
private const val PETAL_DOT_WEIGHT = 0.9f

// The ring of points: how many places round it, every sixth a mark, how large a point and a mark are against a
// line's width, and how strong.
private const val POINTS_ROUND = 72
private const val MARK_EVERY = 6
private const val POINT = 1f
private const val MARK = 1.7f
private const val POINT_WEIGHT = 0.8f

// The ripples: how many at once, from how far out to how far, against the mandala's radius, how much they fade on
// their way, and how strong they are.
private const val RIPPLES = 3
private const val RIPPLE_SMALLEST = 0.06f
private const val RIPPLE_LARGEST = 0.38f
private const val RIPPLE_FADING = 0.4f
private const val RIPPLE_WEIGHT = 1f

// The light: how wide it is, in degrees; the steps it is laid in; and how far out it reaches, past the outer ring.
private const val LIGHT_WIDTH = 22f
private const val LIGHT_STOPS = 72
private const val LIGHT_REACH = 1.05f

// When each part comes, as shares of the mandala's coming: the turn into place; a ring's drawing; the arcs, the first
// and how much later each next one, and how long each takes; the arches likewise, and how far one is drawn before the
// dot under its top shows; the sweep that passes the points, and how long a dot takes to show; the ripples; the name;
// and the light, which comes once all else has and with which the mandala gathers its pace.
private const val TURN_TO = 0.85f
private const val RING_DRAW = 0.42f
private const val ARMS_FROM = 0.16f
private const val ARMS_AFTER = 0.045f
private const val ARM_DRAW = 0.42f
private const val ARCHES_FROM = 0.28f
private const val ARCHES_AFTER = 0.02f
private const val ARCH_DRAW = 0.3f
private const val ARCH_OVER_DOT = 0.5f
private const val POINTS_FROM = 0.1f
private const val POINTS_SWEEP = 0.35f
private const val DOT_FADE = 0.08f
private const val RIPPLES_FROM = 0.58f
private const val RIPPLES_TO = 0.96f
private const val NAME_FROM = 0.42f
private const val NAME_TO = 1f
private const val LIGHT_FROM = 1f
private const val LIGHT_TO = 1.38f

// The mandala's coming, in milliseconds, and when its life after begins, once its light has come.
private val COME: Long = COMING.toLong()
private val LIVING: Long = (LIGHT_TO * COME).toLong()

// A step along a curve, in degrees: fine enough that it stays round, a line's width long at most.
private const val STEP = 1f

private const val QUARTER_TURN = 90f
private const val HALF_TURN = 180f
private const val FULL_TURN = 360f

// The mandala's size, a line's width and the name's, and how far the name rises into its place.
private val ART = 119.dp
private val LINE = 0.5.dp
private val NAME = 52.dp
private val RISE = 8.dp

// How strong its lines are, as faint as a watermark over the page, and how much stronger where its light passes.
private const val ART_STRENGTH = 0.14f
private const val SHEEN = 0.8f

// Its coming, in milliseconds, on a curve that starts as softly as it ends, while it turns the last degrees into its
// place; then how long its light takes to go round, a ripple to widen and the whole to turn once: slow, as a tide.
private const val COMING = 2600
private const val TURN = 40f
private const val SHEEN_ROUND = 8000
private const val RIPPLE_ROUND = 4200
private const val DRIFT_ROUND = 80_000
private val EASING = CubicBezierEasing(a = 0.37f, b = 0f, c = 0.63f, d = 1f)
