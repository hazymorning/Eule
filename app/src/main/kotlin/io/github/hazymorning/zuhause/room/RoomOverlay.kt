package io.github.hazymorning.zuhause.room

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.zIndex
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.OverlayScene
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.coroutines.launch
import java.util.Objects

/** A room over the scene beneath it; it closes before it leaves composition. */
class RoomOverlay(
    room: NavEntry<NavKey>,
    private val roomId: RoomId,
    below: List<NavEntry<NavKey>>,
    private val transitions: RoomTransitions,
    onBack: () -> Unit,
) : OverlayScene<NavKey> {
    override val key: Any = room.contentKey
    override val entries: List<NavEntry<NavKey>> = listOf(room)
    override val previousEntries: List<NavEntry<NavKey>> = below
    override val overlaidEntries: List<NavEntry<NavKey>> = below
    override val content: @Composable () -> Unit = {
        RoomOverlayContent(room = roomId, transitions = transitions, onBack = onBack) { room.Content() }
    }

    override suspend fun onRemove() {
        val state = transitions.stateOf(roomId)
        state.close()
        state.awaitClosed()
        transitions.forget(roomId)
    }

    override fun equals(other: Any?): Boolean = other is RoomOverlay && key == other.key && entries == other.entries

    override fun hashCode(): Int = Objects.hash(key, entries)
}

/** The transition of the room composed here, for its content's fade; null at rest outside an overlay. */
val LocalRoomTransitionState = staticCompositionLocalOf<RoomTransitionState?> { null }

// A room over the scene beneath (room transition decision 5.3): the scrim over that scene, and the room inside an
// outline that grows from its card to the window. The room's own back handler comes first, so a sheet in the room
// closes before the room does, and the back gesture moves the room with the thumb.
@Composable
private fun RoomOverlayContent(
    room: RoomId,
    transitions: RoomTransitions,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = transitions.stateOf(room)
    RoomBackHandler(state = state, onBack = onBack)
    val scrim = AppTheme.palette.backdropTop
    Box(Modifier.zIndex(if (state.isOpen) 1f else 0f).fillMaxSize()) {
        Box(Modifier.fillMaxSize().drawBehind { drawRect(Scrims.roomTransition(scrim, state.progress)) })
        Box(
            Modifier
                .fillMaxSize()
                .roomOutline(room = room, state = state, transitions = transitions)
                .roomOutlineInput(state = state, onReopen = { transitions.open(room) }),
        ) {
            CompositionLocalProvider(LocalRoomTransitionState provides state, content = content)
        }
    }
}

@Composable
private fun RoomBackHandler(state: RoomTransitionState, onBack: () -> Unit) {
    val navigation = rememberNavigationEventState(NavigationEventInfo.None)
    val scope = rememberCoroutineScope()
    NavigationBackHandler(
        state = navigation,
        isBackEnabled = state.isOpen,
        onBackCancelled = { scope.launch { state.open() } },
        onBackCompleted = onBack,
    )
    LaunchedEffect(navigation, state) {
        // With "Remove animations" nothing moves under the thumb; the completed gesture cuts to the scene beneath.
        val isCut = coroutineContext[MotionDurationScale]?.scaleFactor == 0f
        snapshotFlow { navigation.transitionState }.collect { gesture ->
            if (gesture is NavigationEventTransitionState.InProgress && !isCut) {
                state.follow(1f - gesture.latestEvent.progress)
            }
        }
    }
}
