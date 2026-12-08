package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.isMotionReduced
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Which card of a screen shows its back: one at a time, as turning a card over turns the one before it back. Once its
 * back has rested untouched for a while ([Motion.flipRest]) it turns to its front again by itself, so that a screen
 * comes back to its calm state. The app holds one for all its screens ([ProvideCardTurns]) and turns its card back as
 * the screen changes or edit mode comes ([turnBack]).
 */
@Stable
public class CardTurns {
    internal var turned: Int? by mutableStateOf(null)

    // Each touch of the back, which starts its rest anew, and whether a finger is on it, while which it never turns.
    internal var touches: Int by mutableIntStateOf(0)
    internal var isHeld: Boolean by mutableStateOf(false)

    /** Turns the card that shows its back, if any, to its front again. */
    public fun turnBack() {
        turned = null
    }
}

/** The turns of the cards drawn; without one, as in a render, every card turns on its own. */
public val LocalCardTurns: ProvidableCompositionLocal<CardTurns?> = staticCompositionLocalOf { null }

/** Gives the cards of [content] the one [turns], and turns their card back once its back has rested. */
@Composable
public fun ProvideCardTurns(turns: CardTurns, content: @Composable () -> Unit) {
    Resting(turns)
    CompositionLocalProvider(LocalCardTurns provides turns, content = content)
}

// Turns the card back once its back has gone untouched for a while.
@Composable
private fun Resting(turns: CardTurns) {
    val turned = turns.turned
    val touches = turns.touches
    val isHeld = turns.isHeld
    LaunchedEffect(turned, touches, isHeld) {
        if (turned != null && !isHeld) {
            delay(Motion.flipRest)
            turns.turnBack()
        }
    }
}

/** One card's turn among the screen's: whether it shows its back, and turning it over or back. */
@Stable
internal class CardTurn(private val turns: CardTurns, private val key: Int) {
    val isTurned: Boolean get() = turns.turned == key

    fun turn() {
        turns.turned = key
        turns.touches++
    }

    fun turnBack() {
        if (turns.turned == key) turns.turned = null
    }

    // A touch of the back: its rest starts anew when the finger lifts.
    fun touch(isDown: Boolean) {
        turns.isHeld = isDown
        turns.touches++
    }
}

/**
 * The turn of the card drawn at this place of the screen, [key] telling it from the screen's others: among the
 * screen's ([LocalCardTurns]), or, without them, of its own.
 */
@Composable
internal fun rememberCardTurn(key: Int): CardTurn {
    val screen = LocalCardTurns.current
    val own = remember { CardTurns() }
    if (screen == null) Resting(own)
    val turns = screen ?: own
    return remember(turns, key) { CardTurn(turns, key) }
}

/** Tells [turn] of every touch on what it modifies, a card's back, without taking any. */
internal fun Modifier.touchesOf(turn: CardTurn): Modifier =
    pointerInput(turn) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            turn.touch(isDown = true)
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                } while (event.changes.any { it.pressed })
            } finally {
                turn.touch(isDown = false)
            }
        }
    }

/**
 * A card of two faces, [front] and [back], each given the modifier that turns it. While [isTurned] it shows its back:
 * it turns about its upright middle as a card on a table turned over, the front going away edge-on and the back coming
 * round from behind it ([Motion.flip]), at once where motion is reduced. The card is as tall as its front, or as its
 * height is given, and so keeps its size as it turns: its back fits that room. Where its back needs more room than that
 * ([backHeight]), as a compact card's, the card grows to it in the first half of the turn, while the front still shows,
 * and shrinks again in the second half of the turn back, so that the back always shows whole. The back is drawn only
 * while the card turns or shows it, and only the face in sight is placed, so only that one takes a touch and is read
 * out.
 */
@Composable
internal fun FlipCard(
    isTurned: Boolean,
    front: @Composable (Modifier) -> Unit,
    back: (@Composable (Modifier) -> Unit)?,
    modifier: Modifier = Modifier,
    backHeight: Dp? = null,
) {
    val turn = remember { Animatable(if (isTurned && back != null) HALF_TURN else 0f) }
    val target = if (isTurned && back != null) HALF_TURN else 0f
    LaunchedEffect(target) {
        if (isMotionReduced()) turn.snapTo(target) else turn.animateTo(target, Motion.flip())
    }
    val showsBack by remember { derivedStateOf { turn.value > QUARTER_TURN } }
    val isBackDrawn = back != null && (target > 0f || turn.value > 0f)
    val grown = backHeight.takeIf { back != null }
    val policy =
        remember(grown) {
            FlipPolicy(
                showsBack = { showsBack },
                growth = { (turn.value / QUARTER_TURN).coerceIn(0f, 1f) },
                backHeight = grown,
            )
        }
    Layout(
        content = {
            front(
                Modifier
                    .graphicsLayer { rotationY = turn.value }
                    .then(if (showsBack) Modifier.clearAndSetSemantics {} else Modifier),
            )
            if (isBackDrawn && back != null) {
                back(
                    Modifier
                        .graphicsLayer { rotationY = turn.value - HALF_TURN }
                        .then(if (showsBack) Modifier else Modifier.clearAndSetSemantics {}),
                )
            }
        },
        modifier = modifier,
        measurePolicy = policy,
    )
}

// Both faces as large as the front, or as the card is given, and grown towards the back's height by how far the turn
// has come ([growth]) where it is taller; only the one in sight placed. A card asked how tall it would be answers for
// its front, grown as far as it has turned, so that a grid that asks makes room for its back.
private class FlipPolicy(
    private val showsBack: () -> Boolean,
    private val growth: () -> Float,
    private val backHeight: Dp?,
) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val front = measurables.first()
        val width =
            if (constraints.hasBoundedWidth) constraints.maxWidth else front.maxIntrinsicWidth(constraints.maxHeight)
        val height =
            if (constraints.hasFixedHeight) {
                constraints.maxHeight
            } else {
                val own = front.minIntrinsicHeight(width).coerceIn(constraints.minHeight, constraints.maxHeight)
                grown(own).coerceAtMost(constraints.maxHeight)
            }
        val faces = measurables.map { it.measure(Constraints.fixed(width, height)) }
        return layout(width, height) {
            val shown = faces.getOrNull(1)?.takeIf { showsBack() } ?: faces.first()
            shown.place(0, 0)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        grown(measurables.first().minIntrinsicHeight(width))

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        grown(measurables.first().maxIntrinsicHeight(width))

    // The front's height [own], grown towards the back's by how far the card has turned.
    private fun Density.grown(own: Int): Int {
        val more = ((backHeight?.roundToPx() ?: own) - own).coerceAtLeast(0)
        return own + (more * growth()).roundToInt()
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables.first().minIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables.first().maxIntrinsicWidth(height)
}

// A card turned over, and the moment its back comes into sight, in degrees about its upright middle.
private const val HALF_TURN = 180f
private const val QUARTER_TURN = 90f
