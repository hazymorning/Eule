package io.github.hazymorning.zuhause.proto

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.NavigationBackHandler
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable
import kotlin.math.max

@Serializable data object HomeKey : NavKey

@Serializable data class RoomKey(val roomId: Int) : NavKey

class ProtoRoom(
    val id: Int,
    val name: String,
    val sharp: ImageBitmap,
    val soft: ImageBitmap,
    val surface: Color,
    val onSurface: Color,
)

/** Test hooks: bounds per frame, recomposition counts, taps. No-op unless a test installs one. */
open class Probe {
    open fun bounds(name: String, rect: Rect) {}

    open fun composed(name: String) {}

    open fun tapped(name: String) {}
}

val LocalProbe = staticCompositionLocalOf { Probe() }

var HOLD_AS_DELAYED_FADE = false

var HIDE_POPPED = true

val HomeSurface = Color(0xFFE9E4DC)
val HomeOnSurface = Color(0xFF2A2723)
val CardRadius = 28.dp
val CardWidth = 320.dp
val CardHeight = 400.dp

@Composable
fun ProtoApp(rooms: List<ProtoRoom>, backStack: NavBackStack<NavKey>, gestureAware: Boolean) {
    val animationsRemoved by rememberAnimationsRemoved()
    val rootHeight = remember { RootHeight() }
    val density = LocalDensity.current
    val clip = remember(density) {
        with(density) { RoomTransitionClip(CardRadius.toPx(), CardHeight.toPx()) { rootHeight.px } }
    }
    SharedTransitionLayout(Modifier.fillMaxSize().onSizeChanged { rootHeight.px = it.height.toFloat() }) {
        val onBack: () -> Unit = { backStack.removeLastOrNull() }
        val entries =
            rememberDecoratedNavEntries(
                backStack,
                listOf(rememberSaveableStateHolderNavEntryDecorator()),
                entryProvider {
                    entry<HomeKey> {
                        ReleaseGestureLatch()
                        ProtoHome(rooms) { id -> if (backStack.last() !is RoomKey) backStack.add(RoomKey(id)) }
                    }
                    entry<RoomKey> { key ->
                        ReleaseGestureLatch()
                        // A popped room draws nothing in place; while its shared parts are matched they draw in
                        // the overlay, which this alpha does not reach (prototype run 4: ghost on retarget).
                        // Hidden only while a shared transition draws in the overlay: before it starts (the first
                        // frames of a pop) the room must still show in place, or the screen is empty (run 5).
                        Box(
                            Modifier.graphicsLayer {
                                alpha = if (HIDE_POPPED && key !in backStack && isTransitionActive) 0f else 1f
                            }
                        ) {
                            ProtoRoomScreen(rooms.first { it.id == key.roomId })
                        }
                    }
                },
            )
        val sceneState = rememberSceneState(entries, listOf(SinglePaneSceneStrategy()), onBack = onBack)
        val navigationEventState = rememberNavigationEventState(sceneState)
        NavigationBackHandler(sceneState, navigationEventState, onBackCompleted = onBack)
        val latch = remember(navigationEventState) { GestureLatch(navigationEventState) }
        val scope = RoomTransitionScope(this, latch, animationsRemoved, gestureAware, clip)
        CompositionLocalProvider(LocalRoomTransition provides scope) {
            NavDisplay(
                sceneState,
                navigationEventState,
                transitionSpec = {
                    if (animationsRemoved) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        fadeIn(tween(RoomTransitionTokens.CONTENT_FADE_IN_MS)) togetherWith
                            if (HOLD_AS_DELAYED_FADE) {
                                // Holds Home under the growing room, then drops it. Unlike KeepUntilTransitionsFinished
                                // (target alpha 1) it also keeps an older, already faded room at alpha 0 when a
                                // room card is tapped during a pop (prototype run 4).
                                fadeOut(tween(durationMillis = 1, delayMillis = RoomTransitionTokens.HOLD_MS))
                            } else {
                                ExitTransition.KeepUntilTransitionsFinished
                            }
                    }
                },
                popTransitionSpec = {
                    EnterTransition.None togetherWith
                        if (animationsRemoved) ExitTransition.None else fadeOut(tween(RoomTransitionTokens.CONTENT_FADE_OUT_MS))
                },
                predictivePopTransitionSpec = {
                    EnterTransition.None togetherWith
                        if (animationsRemoved) ExitTransition.None else fadeOut(tween(RoomTransitionTokens.CONTENT_FADE_OUT_MS))
                },
            )
        }
    }
}

@Composable
fun ProtoHome(rooms: List<ProtoRoom>, onOpen: (Int) -> Unit) {
    val probe = LocalProbe.current
    SideEffect { probe.composed("Home") }
    Column(Modifier.fillMaxSize().drawBehind { drawRect(HomeSurface) }.padding(top = 56.dp)) {
        BasicText(
            "Good evening",
            Modifier.padding(horizontal = 24.dp).testTag("greeting").clickable { probe.tapped("greeting") },
            style = TextStyle(fontSize = 15.sp, color = HomeOnSurface),
        )
        BasicText(
            "2 lights on",
            Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium, color = HomeOnSurface),
        )
        Spacer(Modifier.height(24.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(rooms, key = { it.id }) { room -> ProtoRoomCard(room, onOpen) }
        }
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(96.dp).clip(RoundedCornerShape(20.dp))
                .drawBehind { drawRect(Color(0xFFF7F4EF)) }
                .testTag("favourite")
                .onGloballyPositioned { probe.bounds("home.favourite", it.boundsInRoot()) }
                .clickable { probe.tapped("favourite") },
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicText("Kitchen light", Modifier.padding(20.dp), style = TextStyle(fontSize = 17.sp, color = HomeOnSurface))
        }
    }
}

@Composable
fun ProtoRoomCard(room: ProtoRoom, onOpen: (Int) -> Unit) {
    val probe = LocalProbe.current
    SideEffect { probe.composed("RoomCard-${room.id}") }
    Box(
        Modifier.width(CardWidth).height(CardHeight).testTag("card-${room.id}")
            .clip(RoundedCornerShape(CardRadius))
            .clickable { probe.tapped("card-${room.id}"); onOpen(room.id) }
    ) {
        Box(
            Modifier.matchParentSize()
                .roomTransitionBackdrop(room.id)
                .onGloballyPositioned { probe.bounds("card.backdrop-${room.id}", it.boundsInRoot()) }
                .drawBehind { drawCrop(room.sharp) }
        )
        Box(
            Modifier.matchParentSize()
                .roomTransitionContainer(room.id)
                .onGloballyPositioned { probe.bounds("card.container-${room.id}", it.boundsInRoot()) }
        ) {
            Box(
                Modifier.matchParentSize().drawBehind {
                    drawRect(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color(0x99000000)))
                }
            )
            Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                BasicText(
                    room.name,
                    Modifier.roomTransitionName(room.id).onGloballyPositioned { probe.bounds("card.name-${room.id}", it.boundsInRoot()) },
                    style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Medium, color = Color.White),
                )
                BasicText("21.5° · 2 lights on", style = TextStyle(fontSize = 14.sp, color = Color(0xE6FFFFFF)))
            }
        }
    }
}

@Composable
fun ProtoRoomScreen(room: ProtoRoom) {
    val probe = LocalProbe.current
    SideEffect { probe.composed("RoomScreen") }
    val progress = rememberRoomProgress()
    val hitArea = remember { RoomHitArea() }
    val shared = LocalRoomTransition.current?.shared
    Box(Modifier.fillMaxSize().roomTransitionHitArea(hitArea) { shared?.isTransitionActive == true }) {
        Box(
            Modifier.fillMaxSize()
                .roomTransitionBackdrop(room.id)
                .onGloballyPositioned {
                    probe.bounds("room.backdrop-${room.id}", it.boundsInRoot())
                    hitArea.visible = it.boundsInRoot()
                }
                .drawBehind { drawCrop(room.sharp) }
        )
        Box(
            Modifier.fillMaxSize()
                .roomTransitionContainer(room.id)
                .onGloballyPositioned { probe.bounds("room.container-${room.id}", it.boundsInRoot()) }
        ) {
            // Soft, toned lower part: transparent at the top so the image stays sharp there.
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawBehind {
                        drawImage(
                            room.soft,
                            srcOffset = IntOffset.Zero,
                            srcSize = IntSize(room.soft.width, room.soft.height),
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                            filterQuality = FilterQuality.Low,
                        )
                        drawRect(lerp(HomeSurface, room.surface, progress.value).copy(alpha = 0.55f))
                        drawRect(
                            Brush.verticalGradient(0f to Color.Transparent, 0.26f to Color.Transparent, 0.40f to Color.Black),
                            blendMode = BlendMode.DstIn,
                        )
                    }
            )
            LazyColumn(Modifier.fillMaxSize().testTag("room-list"), contentPadding = PaddingValues(top = 120.dp, bottom = 32.dp)) {
                item {
                    Column(Modifier.padding(horizontal = 24.dp)) {
                        BasicText(
                            room.name,
                            Modifier.roomTransitionName(room.id).onGloballyPositioned { probe.bounds("room.name-${room.id}", it.boundsInRoot()) },
                            style = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.Medium, color = Color.White),
                        )
                        Spacer(Modifier.height(16.dp))
                        Box(
                            Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(32.dp))
                                .drawBehind { drawRect(Color(0x33FFFFFF)) }
                                .testTag("room-light")
                                .clickable { probe.tapped("room-light") },
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            BasicText("Lights · 60 %", Modifier.padding(horizontal = 24.dp), style = TextStyle(fontSize = 17.sp, color = Color.White))
                        }
                        Spacer(Modifier.height(180.dp))
                    }
                }
                items(3) { group -> ProtoGroup(room, group, progress::value) }
            }
        }
    }
}

@Composable
fun ProtoGroup(room: ProtoRoom, group: Int, progress: () -> Float) {
    val probe = LocalProbe.current
    SideEffect { probe.composed("Group") }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        BasicText(
            listOf("Lights", "Climate", "Windows")[group],
            Modifier.padding(start = 8.dp, bottom = 8.dp),
            color = { lerp(HomeOnSurface, room.onSurface, progress()) },
            style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
        )
        repeat(2) { row ->
            Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) { column ->
                    val name = "card-$group-$row-$column"
                    Box(
                        Modifier.weight(1f).height(96.dp).clip(RoundedCornerShape(20.dp))
                            .drawBehind { drawRect(lerp(Color(0xFFF7F4EF), room.surface, progress())) }
                            .testTag(name)
                            .clickable { probe.tapped(name) },
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        BasicText(
                            "Lamp ${row * 2 + column + 1}",
                            Modifier.padding(16.dp),
                            color = { lerp(HomeOnSurface, room.onSurface, progress()) },
                            style = TextStyle(fontSize = 15.sp),
                        )
                    }
                }
            }
        }
    }
}

fun DrawScope.drawCrop(image: ImageBitmap) {
    val scale = max(size.width / image.width, size.height / image.height)
    val srcW = (size.width / scale).toInt().coerceIn(1, image.width)
    val srcH = (size.height / scale).toInt().coerceIn(1, image.height)
    drawImage(
        image,
        srcOffset = IntOffset((image.width - srcW) / 2, (image.height - srcH) / 2),
        srcSize = IntSize(srcW, srcH),
        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
        filterQuality = FilterQuality.Low,
    )
}
