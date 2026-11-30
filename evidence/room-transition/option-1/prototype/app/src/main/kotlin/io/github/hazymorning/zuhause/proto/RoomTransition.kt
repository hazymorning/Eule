package io.github.hazymorning.zuhause.proto

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationEventState

/** Which part of a room the key matches: the card's surface, its image, or its name. */
sealed interface RoomTransitionPart {
    val roomId: Int

    data class Container(override val roomId: Int) : RoomTransitionPart

    data class Backdrop(override val roomId: Int) : RoomTransitionPart

    data class Name(override val roomId: Int) : RoomTransitionPart
}

/** Motion values. In the product these are tokens in :design. */
object RoomTransitionTokens {
    const val SPATIAL_DAMPING = 1f
    const val SPATIAL_STIFFNESS = 380f
    const val GESTURE_DURATION_MS = 400
    const val CONTENT_FADE_IN_DELAY_MS = 90
    const val CONTENT_FADE_IN_MS = 210
    const val CONTENT_FADE_OUT_MS = 90
    const val HOLD_MS = 560
}

/** Holds "a back gesture drives this transition" from the first gesture event until the transition settles. */
@Stable
class GestureLatch(private val navigation: NavigationEventState<*>) {
    var latched by mutableStateOf(false)

    // Each gesture event replaces transitionState; derivedStateOf keeps readers from recomposing per event.
    private val inGestureState = derivedStateOf { navigation.transitionState is NavigationEventTransitionState.InProgress }

    val inGesture: Boolean
        get() = inGestureState.value

    val active: Boolean
        get() = inGesture || latched
}

@Stable
class RoomTransitionScope(
    val shared: SharedTransitionScope,
    val gesture: GestureLatch,
    val animationsRemoved: Boolean,
    val gestureAware: Boolean,
    val clip: SharedTransitionScope.OverlayClip,
) {
    private val linear: Boolean
        get() = gestureAware && gesture.active

    val config: SharedTransitionScope.SharedContentConfig =
        object : SharedTransitionScope.SharedContentConfig {
            override val SharedTransitionScope.SharedContentState.isEnabled: Boolean
                get() = !animationsRemoved
        }

    val boundsTransform: BoundsTransform = BoundsTransform { _, _ -> spatial() }

    fun spatial(): FiniteAnimationSpec<Rect> =
        if (linear) {
            tween(RoomTransitionTokens.GESTURE_DURATION_MS, easing = LinearEasing)
        } else {
            spring(
                RoomTransitionTokens.SPATIAL_DAMPING,
                RoomTransitionTokens.SPATIAL_STIFFNESS,
                Rect.VisibilityThreshold,
            )
        }

    fun progressSpec(): FiniteAnimationSpec<Float> =
        when {
            animationsRemoved -> snap()
            linear -> tween(RoomTransitionTokens.GESTURE_DURATION_MS, easing = LinearEasing)
            else -> spring(RoomTransitionTokens.SPATIAL_DAMPING, RoomTransitionTokens.SPATIAL_STIFFNESS, 0.001f)
        }

    fun contentEnter(): EnterTransition =
        fadeIn(
            tween(
                RoomTransitionTokens.CONTENT_FADE_IN_MS,
                RoomTransitionTokens.CONTENT_FADE_IN_DELAY_MS,
                if (linear) LinearEasing else LinearOutSlowInEasing,
            )
        )

    fun contentExit(): ExitTransition =
        fadeOut(
            tween(
                RoomTransitionTokens.CONTENT_FADE_OUT_MS,
                easing = if (linear) LinearEasing else FastOutLinearInEasing,
            )
        )
}

/** Prototype switch: clip the container in layout too, so hit testing follows the visible bounds. */
var CLIP_HIT_TESTING = false

val LocalRoomTransition = staticCompositionLocalOf<RoomTransitionScope?> { null }

/** Rounded rectangle whose radius follows the animated height: the card radius at card height, 0 at full height. */
class RoomTransitionClip(
    private val cardRadiusPx: Float,
    private val cardHeightPx: Float,
    private val fullHeightPx: () -> Float,
) : SharedTransitionScope.OverlayClip {
    private val path = Path()

    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path {
        val full = fullHeightPx()
        val grown = if (full > cardHeightPx) ((bounds.height - cardHeightPx) / (full - cardHeightPx)).coerceIn(0f, 1f) else 1f
        path.reset()
        path.addRoundRect(RoundRect(bounds, CornerRadius(cardRadiusPx * (1f - grown))))
        return path
    }
}

@Composable
fun Modifier.roomTransitionContainer(roomId: Int): Modifier {
    val t = LocalRoomTransition.current ?: return this
    val visibility: AnimatedVisibilityScope = LocalNavAnimatedContentScope.current
    return with(t.shared) {
        this@roomTransitionContainer.sharedBounds(
            rememberSharedContentState(RoomTransitionPart.Container(roomId), t.config),
            visibility,
            enter = t.contentEnter(),
            exit = t.contentExit(),
            boundsTransform = t.boundsTransform,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.TopCenter),
            zIndexInOverlay = 2f,
            clipInOverlayDuringTransition = t.clip,
        ).then(if (CLIP_HIT_TESTING) Modifier.clipToBounds() else Modifier)
    }
}

@Composable
fun Modifier.roomTransitionBackdrop(roomId: Int): Modifier {
    val t = LocalRoomTransition.current ?: return this
    val visibility: AnimatedVisibilityScope = LocalNavAnimatedContentScope.current
    return with(t.shared) {
        this@roomTransitionBackdrop.sharedElement(
            rememberSharedContentState(RoomTransitionPart.Backdrop(roomId), t.config),
            visibility,
            boundsTransform = t.boundsTransform,
            zIndexInOverlay = 1f,
            clipInOverlayDuringTransition = t.clip,
        )
    }
}

@Composable
fun Modifier.roomTransitionName(roomId: Int): Modifier {
    val t = LocalRoomTransition.current ?: return this
    val visibility: AnimatedVisibilityScope = LocalNavAnimatedContentScope.current
    return with(t.shared) {
        this@roomTransitionName.sharedBounds(
            rememberSharedContentState(RoomTransitionPart.Name(roomId), t.config),
            visibility,
            // One rendering, scaled: the incoming name shows at once and the outgoing one hides at once.
            // A cross-fade of two text sizes doubles the glyphs (prototype run 2).
            enter = EnterTransition.None,
            exit = fadeOut(snap()),
            boundsTransform = t.boundsTransform,
            zIndexInOverlay = 3f,
        )
    }
}

/** 0 at the card, 1 in the room; a child of the navigation transition, so it seeks, reverses and snaps with it. */
@Composable
fun rememberRoomProgress(): State<Float> {
    val t = LocalRoomTransition.current
    val visibility = LocalNavAnimatedContentScope.current
    if (t == null || t.animationsRemoved) return remember { mutableFloatStateOf(1f) }
    return visibility.transition.animateFloat(
        transitionSpec = { t?.progressSpec() ?: snap() },
        label = "room progress",
    ) { if (it == EnterExitState.Visible) 1f else 0f }
}

/** Clears the gesture latch once the entry's transition has settled and no gesture runs. */
@Composable
fun ReleaseGestureLatch() {
    val t = LocalRoomTransition.current ?: return
    val transition = LocalNavAnimatedContentScope.current.transition
    LaunchedEffect(transition, t.gesture) {
        snapshotFlow { t.gesture.inGesture || transition.isRunning }
            .collect { busy -> if (!busy) t.gesture.latched = false }
    }
    LaunchedEffect(t.gesture) {
        snapshotFlow { t.gesture.inGesture }.collect { if (it) t.gesture.latched = true }
    }
}

/** True while the system's animator duration scale is 0, which is what "Remove animations" sets. */
@Composable
fun rememberAnimationsRemoved(): State<Boolean> {
    val removed = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val scale = coroutineContext[MotionDurationScale]
        snapshotFlow { scale?.scaleFactor == 0f }.collect { removed.value = it }
    }
    return removed
}

/** Root height for the clip, set from the SharedTransitionLayout's size. */
@Stable
class RootHeight {
    var px by mutableFloatStateOf(0f)
}

/** Where the growing or shrinking room is visible, in root coordinates; null when at rest. */
@Stable
class RoomHitArea {
    var visible by mutableStateOf<Rect?>(null)
}

/**
 * Limits hit testing of the room entry to the part of the screen the room covers during the transition:
 * a graphicsLayer clip with an outline is checked by hit testing, while shared content draws in the overlay
 * and is not affected.
 */
fun Modifier.roomTransitionHitArea(area: RoomHitArea, active: () -> Boolean): Modifier =
    graphicsLayer {
        val rect = area.visible
        if (HIT_AREA && active() && rect != null) {
            clip = true
            shape = GenericShape { _, _ -> addRect(rect) }
        } else {
            clip = false
            shape = RectangleShape
        }
    }

var HIT_AREA = true
