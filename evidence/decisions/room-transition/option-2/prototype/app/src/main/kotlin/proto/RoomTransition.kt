package proto

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import kotlin.math.max

data object HomeKey : NavKey

data class RoomKey(val room: Int) : NavKey

/** What the prototype records so the test can print it. Not part of the proposed mechanism. */
class Recorder {
    var roomCompositions = 0
    var roomContentMeasures = 0
    var containerLayerBlocks = 0
    var homeCompositions = 0
    var homeTaps = 0
    var roomLightTaps = 0
    var progress: State<Float>? = null
    var homeComposed = false
    var roomComposed = false
    var animationsRemoved: Boolean? = null
}

/** Where each room card is laid out, so the room can grow from it. */
@Stable
class RoomCardPositions {
    private val coordinates = mutableStateMapOf<Int, LayoutCoordinates>()

    fun place(room: Int, layoutCoordinates: LayoutCoordinates) {
        if (coordinates[room] !== layoutCoordinates) coordinates[room] = layoutCoordinates
    }

    fun boundsOf(room: Int): Rect? = coordinates[room]?.takeIf { it.isAttached }?.boundsInRoot()
}

// Starting values only; the design specification owns the real tokens.
var RoomOpenEasing: androidx.compose.animation.core.Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val RoomCloseSpec = tween<Float>(durationMillis = 300, easing = LinearEasing)
private val CardCorner = 24.dp
private val CardSize = Size(280f, 360f) // dp
private val CardNameInset = 16.dp
private val RoomNameTop = 72.dp
private val RoomNameStart = 24.dp
private const val CardNameScale = 22f / 34f // card name text size / room name text size
private val RoomNameStyle = TextStyle(fontSize = 34.sp, lineHeight = 40.sp)

private val HomeSurface = Color(0xFFF2EFEA)
private val RoomSurface = Color(0xFF1E2A33)
private val CardNameColour = Color(0xFFFFFFFF)
private val RoomNameColour = Color(0xFFE8EEF2)
private val RoomCardSurface = Color(0xFF2C3A45)

// The room draws the whole transition itself; NavDisplay only keeps the screen below it composed
// until the one progress value has finished. KeepUntilTransitionsFinished is only reachable inside
// AnimatedContentTransitionScope, so the transform is built in each lambda.
val RoomTransitionMetadata: Map<String, Any> =
    NavDisplay.transitionSpec { ContentTransform(EnterTransition.None, ExitTransition.KeepUntilTransitionsFinished) } +
        NavDisplay.popTransitionSpec { ContentTransform(EnterTransition.None, ExitTransition.KeepUntilTransitionsFinished) } +
        NavDisplay.predictivePopTransitionSpec { ContentTransform(EnterTransition.None, ExitTransition.KeepUntilTransitionsFinished) }

/** Opens a room; a room never stacks on a room. */
fun SnapshotStateList<NavKey>.openRoom(room: Int) {
    val top = last()
    when {
        top == RoomKey(room) -> Unit
        top is RoomKey -> set(lastIndex, RoomKey(room))
        else -> add(RoomKey(room))
    }
}

@Composable
fun App(
    backStack: SnapshotStateList<NavKey>,
    positions: RoomCardPositions,
    images: Images,
    recorder: Recorder,
) {
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<HomeKey> { HomeScreen(onOpen = { backStack.openRoom(it) }, positions, images, recorder) }
            entry<RoomKey>(metadata = RoomTransitionMetadata) { key ->
                RoomScreen(key.room, onOpen = { backStack.openRoom(it) }, positions, images, recorder)
            }
        },
    )
}

/** The one value that drives the room transition: 0 is the card, 1 is the room. */
@Composable
fun roomTransitionProgress(): State<Float> {
    val transition = LocalNavAnimatedContentScope.current.transition
    val progress = transition.animateFloat(
        transitionSpec = { if (targetState == EnterExitState.Visible) tween(400, easing = RoomOpenEasing) else RoomCloseSpec },
        label = "room transition",
    ) { state -> if (state == EnterExitState.Visible) 1f else 0f }
    return if (animationsRemoved()) Opened else progress
}

private object Opened : State<Float> {
    override val value: Float = 1f
}

@Composable
fun animationsRemoved(): Boolean =
    rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor == 0f

@Composable
fun HomeScreen(onOpen: (Int) -> Unit, positions: RoomCardPositions, images: Images, recorder: Recorder) {
    SideEffect { recorder.homeCompositions++ }
    androidx.compose.runtime.DisposableEffect(Unit) {
        recorder.homeComposed = true
        onDispose { recorder.homeComposed = false }
    }
    Column(Modifier.fillMaxSize().background(HomeSurface).padding(top = 48.dp)) {
        BasicText("Good evening", Modifier.padding(start = 24.dp), style = TextStyle(fontSize = 15.sp))
        BasicText(
            "All quiet",
            Modifier.padding(start = 24.dp, top = 4.dp).testTag("status").clickable { recorder.homeTaps++ },
            style = TextStyle(fontSize = 22.sp),
        )
        Spacer(Modifier.height(120.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(start = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            listOf(1, 2, 3).forEach { room -> RoomCard(room, onOpen, positions, images) }
        }
    }
}

@Composable
fun RoomCard(room: Int, onOpen: (Int) -> Unit, positions: RoomCardPositions, images: Images) {
    Box(
        Modifier
            .size(CardSize.width.dp, CardSize.height.dp)
            .onPlaced { positions.place(room, it) }
            .clip(RoundedCornerShape(CardCorner))
            .testTag("card-$room")
            .clickable { onOpen(room) }
            .drawBehind { drawCropped(images.sharp(room), Rect(Offset.Zero, size), 1f) },
    ) {
        BasicText(
            "Room $room",
            Modifier.align(Alignment.BottomStart).padding(CardNameInset),
            style = RoomNameStyle.copy(fontSize = RoomNameStyle.fontSize * CardNameScale, lineHeight = RoomNameStyle.lineHeight * CardNameScale),
            color = { CardNameColour },
        )
    }
}

@Composable
fun RoomScreen(room: Int, onOpen: (Int) -> Unit, positions: RoomCardPositions, images: Images, recorder: Recorder) {
    val transition = LocalNavAnimatedContentScope.current.transition
    val progress = roomTransitionProgress()
    recorder.progress = progress
    recorder.animationsRemoved = animationsRemoved()
    SideEffect { recorder.roomCompositions++ }
    androidx.compose.runtime.DisposableEffect(Unit) {
        recorder.roomComposed = true
        onDispose { recorder.roomComposed = false }
    }
    val p = { progress.value }
    RoomTransitionContainer(
        progress = p,
        cardBounds = { positions.boundsOf(room) },
        recorder = recorder,
    ) { cardBounds ->
        Box(
            Modifier.fillMaxSize().drawBehind { drawRoomBackdrop(images, room, p(), cardBounds()) },
        )
        RoomName("Room $room", p, cardBounds)
        Column(
            Modifier
                .fillMaxSize()
                .layout { measurable, constraints ->
                    recorder.roomContentMeasures++
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }
                .graphicsLayer {
                    val fraction = p()
                    alpha = ((fraction - 0.5f) / 0.5f).coerceIn(0f, 1f)
                    translationY = (1f - fraction) * 48.dp.toPx()
                }
                .roomTaps(p, closing = { transition.targetState != EnterExitState.Visible }, onReopen = { onOpen(room) })
                .padding(top = 220.dp, start = 24.dp, end = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            repeat(4) { index ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(RoomCardSurface)
                        .testTag("light-$index")
                        .clickable { recorder.roomLightTaps++ },
                )
            }
        }
    }
}

/**
 * Taps reach the room's controls only once they can be seen. Before that, a tap on a room that is
 * closing opens it again, and a tap on a room that is opening does nothing.
 */
fun Modifier.roomTaps(progress: () -> Float, closing: () -> Boolean, onReopen: () -> Unit): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (progress() < 0.5f) {
                    event.changes.forEach { it.consume() }
                    if (closing() && event.changes.any { it.changedToUpIgnoreConsumed() }) onReopen()
                }
            }
        }
    }

@Composable
fun RoomTransitionContainer(
    progress: () -> Float,
    cardBounds: () -> Rect?,
    recorder: Recorder,
    content: @Composable (cardBounds: () -> Rect) -> Unit,
) {
    var full = Rect.Zero
    val bounds = { cardBounds() ?: full }
    Box(
        Modifier
            .fillMaxSize()
            .onPlaced { full = Rect(Offset.Zero, it.size.toSize()) }
            .graphicsLayer {
                recorder.containerLayerBlocks++
                val fraction = progress()
                val whole = Rect(Offset.Zero, size)
                val from = cardBounds() ?: whole
                shape = ContainerShape(lerp(from, whole, fraction), lerp(CardCorner.toPx(), 0f, fraction))
                clip = true
            }
            .background(RoomSurface),
    ) {
        content(bounds)
    }
}

private fun IntSize.toSize() = Size(width.toFloat(), height.toFloat())

private data class ContainerShape(val rect: Rect, val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(rect, CornerRadius(radius)))
}

@Composable
private fun RoomName(name: String, progress: () -> Float, cardBounds: () -> Rect) {
    BasicText(
        name,
        Modifier
            .padding(start = RoomNameStart, top = RoomNameTop)
            .graphicsLayer {
                val fraction = progress()
                val card = cardBounds()
                val inset = CardNameInset.toPx()
                // Where the card shows its name: bottom start, inset, at the card's text size.
                val cardNameX = card.left + inset
                val cardNameY = card.bottom - inset - size.height * CardNameScale
                val roomNameX = RoomNameStart.toPx()
                val roomNameY = RoomNameTop.toPx()
                transformOrigin = TransformOrigin(0f, 0f)
                translationX = lerp(cardNameX - roomNameX, 0f, fraction)
                translationY = lerp(cardNameY - roomNameY, 0f, fraction)
                val scale = lerp(CardNameScale, 1f, fraction)
                scaleX = scale
                scaleY = scale
            },
        style = RoomNameStyle,
        color = { lerp(CardNameColour, RoomNameColour, progress()) },
    )
}

/** The card's sharp image moves into the top of the room while the soft image fills in behind. */
private fun DrawScope.drawRoomBackdrop(images: Images, room: Int, fraction: Float, card: Rect) {
    val whole = Rect(Offset.Zero, size)
    val roomTop = Rect(0f, 0f, size.width, size.height * 0.42f)
    drawCropped(images.soft(room), whole, fraction)
    drawCropped(images.sharp(room), lerp(card, roomTop, fraction), 1f)
    // The sharp image dissolves into the soft one at its lower edge, more as the room opens.
    val top = lerp(card, roomTop, fraction)
    val fadeHeight = top.height * 0.45f * fraction
    if (fadeHeight > 0f) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(RoomSurface.copy(alpha = 0f), RoomSurface.copy(alpha = 0.55f * fraction)),
                startY = top.bottom - fadeHeight,
                endY = top.bottom,
            ),
            topLeft = Offset(top.left, top.bottom - fadeHeight),
            size = Size(top.width, fadeHeight),
        )
    }
}

/** Draws [image] into [destination] like ContentScale.Crop. */
fun DrawScope.drawCropped(image: ImageBitmap, destination: Rect, alpha: Float) {
    if (destination.width <= 0f || destination.height <= 0f || alpha <= 0f) return
    val scale = max(destination.width / image.width, destination.height / image.height)
    val srcWidth = (destination.width / scale).toInt().coerceAtMost(image.width)
    val srcHeight = (destination.height / scale).toInt().coerceAtMost(image.height)
    drawImage(
        image,
        srcOffset = IntOffset((image.width - srcWidth) / 2, (image.height - srcHeight) / 2),
        srcSize = IntSize(srcWidth, srcHeight),
        dstOffset = IntOffset(destination.left.toInt(), destination.top.toInt()),
        dstSize = IntSize(destination.width.toInt(), destination.height.toInt()),
        alpha = alpha,
    )
}
