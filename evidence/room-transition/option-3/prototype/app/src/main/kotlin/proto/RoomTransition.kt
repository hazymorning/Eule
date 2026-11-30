package proto

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker1D
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.get
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.max

// ---------------------------------------------------------------------------------------------
// Motion parameters (in the product these are tokens in :design).
// ---------------------------------------------------------------------------------------------
private const val Stiffness = 380f
private const val Threshold = 0.001f
private val openSpring = spring(Spring.DampingRatioNoBouncy, Stiffness, Threshold)
private val closeSpring = spring(Spring.DampingRatioNoBouncy, Stiffness, Threshold)
private const val ScrimAlpha = 0.32f
private const val MaxReleaseVelocity = 8f

fun smoothstep(from: Float, to: Float, x: Float): Float {
    val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

fun cardForegroundAlpha(p: Float) = 1f - smoothstep(0f, 0.2f, p)
fun contentAlpha(p: Float) = smoothstep(0.25f, 0.75f, p)
fun toneAlpha(p: Float) = smoothstep(0.3f, 1f, p)
fun contentTakesInput(p: Float) = contentAlpha(p) >= 0.5f

// ---------------------------------------------------------------------------------------------
// Counters the prototype reads to prove that frames do no composition or measuring.
// ---------------------------------------------------------------------------------------------
object Counters {
    var homeCompositions = 0
    var roomCompositions = 0
    var roomFreshCompositions = 0
    var roomCardCompositions = 0
    var homeMeasures = 0
    var roomMeasures = 0
    var windowLayerUpdates = 0
    fun snapshot() = listOf(homeCompositions, roomCompositions, roomCardCompositions, homeMeasures, roomMeasures, windowLayerUpdates, roomFreshCompositions)
}

// ---------------------------------------------------------------------------------------------
// App-wide registry: where each room card is, and the transition of each room on screen.
// ---------------------------------------------------------------------------------------------
@Stable
class RoomCardGeometry {
    var card by mutableStateOf(Rect.Zero)
    var name by mutableStateOf(Rect.Zero)
    val isPlaced get() = card != Rect.Zero
}

@Stable
class RoomTransitions(internal val scope: CoroutineScope) {
    private val geometry = mutableStateMapOf<String, RoomCardGeometry>()
    private val states = mutableStateMapOf<String, RoomTransitionState>()
    var restoring = true

    fun geometry(roomId: String): RoomCardGeometry = geometry.getOrPut(roomId) { RoomCardGeometry() }
    fun progressOf(roomId: String): Float = states[roomId]?.progress ?: 0f
    val coversScreen: Boolean get() = states.values.any { it.progress >= 1f }

    /** Called by the room card's tap, before the key goes on the back stack. */
    fun open(roomId: String) = stateFor(roomId).open()

    internal fun stateFor(roomId: String): RoomTransitionState =
        states.getOrPut(roomId) { RoomTransitionState(roomId, startOpen = restoring, scope) }

    internal fun forget(state: RoomTransitionState) {
        if (states[state.roomId] === state) states.remove(state.roomId)
    }
}

@Stable
class RoomTransitionState internal constructor(
    val roomId: String,
    startOpen: Boolean,
    private val scope: CoroutineScope,
) {
    private val animatable = Animatable(if (startOpen) 1f else 0f, Threshold)
    val progress: Float get() = animatable.value
    var isOpen by mutableStateOf(true)
        private set
    private val tracker = VelocityTracker1D(isDataDifferential = false)
    private var releaseVelocity = 0f
    private val animationsRemoved: Boolean
        get() = (scope.coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f) == 0f

    fun open() {
        isOpen = true
        scope.launch { animatable.animateTo(1f, openSpring) }
    }

    fun close() {
        isOpen = false
        val velocity = releaseVelocity
        releaseVelocity = 0f
        scope.launch { animatable.animateTo(0f, closeSpring, initialVelocity = velocity) }
    }

    /** Suspends until the room is back in its card. A re-open keeps it waiting until cancelled. */
    suspend fun awaitClosed() {
        snapshotFlow { !isOpen && animatable.value == 0f && !animatable.isRunning }.first { it }
    }

    fun onGestureStarted() {
        tracker.resetTracking()
        scope.launch { animatable.stop() }
    }

    fun onGestureProgressed(gesture: Float, frameTimeMillis: Long) {
        if (animationsRemoved) return
        val p = 1f - gesture
        tracker.addDataPoint(if (frameTimeMillis > 0) frameTimeMillis else SystemClock.uptimeMillis(), p)
        scope.launch { animatable.snapTo(p) }
    }

    fun onGestureCancelled() = open()

    fun onGestureCompleted() {
        releaseVelocity =
            if (animationsRemoved) 0f else tracker.calculateVelocity().coerceIn(-MaxReleaseVelocity, 0f)
    }
}

class RoomTransitionScope(val state: RoomTransitionState, val geometry: RoomCardGeometry, val onReopen: () -> Unit)

val LocalRoomTransition = staticCompositionLocalOf<RoomTransitionScope?> { null }

fun LayoutCoordinates.rectInRoot(): Rect = Rect(positionInRoot(), size.toSize())

// ---------------------------------------------------------------------------------------------
// Home side
// ---------------------------------------------------------------------------------------------
/** On the room card's outer box: reports its bounds and hides it while its room is on screen. */
fun Modifier.roomCard(roomId: String, transitions: RoomTransitions): Modifier =
    onGloballyPositioned { transitions.geometry(roomId).card = it.rectInRoot() }
        .graphicsLayer { alpha = if (transitions.progressOf(roomId) > 0f) 0f else 1f }

fun Modifier.roomCardName(roomId: String, transitions: RoomTransitions): Modifier =
    onGloballyPositioned { transitions.geometry(roomId).name = it.rectInRoot() }

/** On Home's root: not drawn and hidden from accessibility while a room covers the screen. */
fun Modifier.coveredByRoom(transitions: RoomTransitions): Modifier =
    graphicsLayer { alpha = if (transitions.coversScreen) 0f else 1f }

// ---------------------------------------------------------------------------------------------
// Room side: modifiers RoomScreen puts on its parts. All reads happen in layer blocks.
// ---------------------------------------------------------------------------------------------
private val TopLeft = TransformOrigin(0f, 0f)

private class WindowShape(private val rect: Rect, private val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(rect, CornerRadius(radius)))
}

fun Modifier.roomScrim(state: RoomTransitionState): Modifier =
    graphicsLayer { alpha = ScrimAlpha * state.progress }

/** The window the room grows in: a rounded rectangle from the card's bounds to the screen. */
fun Modifier.roomWindow(state: RoomTransitionState, geometry: RoomCardGeometry, cardRadius: Float): Modifier =
    graphicsLayer {
        Counters.windowLayerUpdates++
        val p = state.progress
        val full = Rect(Offset.Zero, size)
        val from = if (geometry.isPlaced) geometry.card else full.deflate(full.width * 0.04f)
        clip = true
        shape = WindowShape(lerp(from, full, p), lerp(cardRadius, 0f, p))
        if (!geometry.isPlaced) alpha = p
    }

/** The backdrop image moves as one rigid picture from its card crop to its screen crop. */
fun Modifier.roomBackdropImage(state: RoomTransitionState, geometry: RoomCardGeometry, image: Size): Modifier =
    graphicsLayer {
        if (!geometry.isPlaced) return@graphicsLayer
        val p = state.progress
        val card = geometry.card
        val roomScale = max(size.width / image.width, size.height / image.height)
        val roomOrigin = Offset((size.width - image.width * roomScale) / 2, (size.height - image.height * roomScale) / 2)
        val cardScale = max(card.width / image.width, card.height / image.height)
        val cardOrigin = Offset(
            card.left + (card.width - image.width * cardScale) / 2,
            card.top + (card.height - image.height * cardScale) / 2,
        )
        val k = lerp(cardScale, roomScale, p) / roomScale
        val origin = lerp(cardOrigin, roomOrigin, p)
        transformOrigin = TopLeft
        scaleX = k
        scaleY = k
        translationX = origin.x - k * roomOrigin.x
        translationY = origin.y - k * roomOrigin.y
    }

fun Modifier.roomTone(state: RoomTransitionState): Modifier = graphicsLayer { alpha = toneAlpha(state.progress) }

/** The card's own foreground (switch, count, temperature), pinned to the card, fading out. */
fun Modifier.roomCardForeground(state: RoomTransitionState, geometry: RoomCardGeometry): Modifier =
    layout { measurable, constraints ->
        val card = geometry.card
        val placeable = measurable.measure(
            if (geometry.isPlaced) Constraints.fixed(card.width.toInt(), card.height.toInt()) else Constraints.fixed(0, 0),
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.placeWithLayer(0, 0) {
                translationX = geometry.card.left
                translationY = geometry.card.top
                alpha = if (geometry.isPlaced) cardForegroundAlpha(state.progress) else 0f
            }
        }
    }

/** The name: laid out where the header puts it, drawn from the card's name to there. */
fun Modifier.roomName(state: RoomTransitionState, geometry: RoomCardGeometry): Modifier {
    val own = RectHolder()
    return onGloballyPositioned { own.rect = it.rectInRoot() }
        .graphicsLayer {
            val target = own.rect
            if (!geometry.isPlaced || geometry.name == Rect.Zero || target == Rect.Zero) return@graphicsLayer
            val r = lerp(geometry.name, target, state.progress)
            val k = r.height / target.height
            transformOrigin = TopLeft
            scaleX = k
            scaleY = k
            translationX = r.left - target.left
            translationY = r.top - target.top
        }
}

@Stable
private class RectHolder {
    var rect by mutableStateOf(Rect.Zero)
}

/**
 * Inside the window every touch belongs to the room, so nothing reaches Home beneath it; outside
 * the window (clipped by the layer before this) touches reach Home. A tap on a closing room
 * reopens it.
 */
fun Modifier.roomWindowInput(scope: RoomTransitionScope): Modifier =
    pointerInput(scope.state) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (scope.state.isOpen) return@awaitEachGesture
            // A closing room owns the whole gesture, so nothing inside it reacts; lifting reopens.
            down.consume()
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
                if (event.changes.all { !it.pressed }) {
                    scope.onReopen()
                    break
                }
            }
        }
    }

/** The room's controls and cards: fade in, and take input only once they can be seen. */
fun Modifier.roomContent(state: RoomTransitionState): Modifier =
    graphicsLayer { alpha = contentAlpha(state.progress) }
        .pointerInput(state) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (!state.isOpen || !contentTakesInput(state.progress)) event.changes.forEach { it.consume() }
                }
            }
        }

// ---------------------------------------------------------------------------------------------
// Navigation 3: the room is an in-window OverlayScene over the scene that holds Home.
// ---------------------------------------------------------------------------------------------
data object RoomIdKey : NavMetadataKey<String>

class RoomOverlayStrategy(private val transitions: RoomTransitions) : SceneStrategy<Any> {
    override fun SceneStrategyScope<Any>.calculateScene(entries: List<NavEntry<Any>>): Scene<Any>? {
        val room = entries.lastOrNull() ?: return null
        val roomId = room.metadata[RoomIdKey] ?: return null
        if (entries.size < 2) return null
        return RoomOverlay(roomId, room, entries.dropLast(1), transitions, onBack)
    }
}

private class RoomOverlay(
    private val roomId: String,
    private val room: NavEntry<Any>,
    override val previousEntries: List<NavEntry<Any>>,
    private val transitions: RoomTransitions,
    private val onBack: () -> Unit,
) : OverlayScene<Any> {
    override val key: Any get() = room.contentKey
    override val entries: List<NavEntry<Any>> get() = listOf(room)
    override val overlaidEntries: List<NavEntry<Any>> get() = previousEntries

    override val content: @Composable () -> Unit = {
        RoomOverlayContent(transitions.stateFor(roomId), transitions.geometry(roomId), room, transitions, onBack)
    }

    override suspend fun onRemove() {
        val state = transitions.stateFor(roomId)
        if (state.isOpen) state.close()
        state.awaitClosed()
        transitions.forget(state)
    }

    override fun equals(other: Any?): Boolean =
        other is RoomOverlay && room == other.room && previousEntries == other.previousEntries

    override fun hashCode(): Int = room.hashCode() * 31 + previousEntries.hashCode()
}

var reopenRequest: ((String) -> Unit)? = null

@Composable
private fun RoomOverlayContent(
    state: RoomTransitionState,
    geometry: RoomCardGeometry,
    room: NavEntry<Any>,
    transitions: RoomTransitions,
    onBack: () -> Unit,
) {
    val navigationState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navigationState,
        isBackEnabled = state.isOpen,
        onBackCancelled = { state.onGestureCancelled() },
        onBackCompleted = {
            state.onGestureCompleted()
            state.close()
            onBack()
        },
    )
    LaunchedEffect(navigationState) {
        var inGesture = false
        snapshotFlow { navigationState.transitionState }.collect { transition ->
            when (transition) {
                is NavigationEventTransitionState.InProgress -> {
                    if (!inGesture) state.onGestureStarted()
                    inGesture = true
                    state.onGestureProgressed(transition.latestEvent.progress, transition.latestEvent.frameTimeMillis)
                }
                NavigationEventTransitionState.Idle -> inGesture = false
            }
        }
    }
    Box(Modifier.fillMaxSize().zIndex(if (state.isOpen) 2f else 1f)) {
        val scope = androidx.compose.runtime.remember(state, geometry) {
            RoomTransitionScope(state, geometry) { reopenRequest?.invoke(state.roomId) }
        }
        CompositionLocalProvider(LocalRoomTransition provides scope) { room.Content() }
    }
}
