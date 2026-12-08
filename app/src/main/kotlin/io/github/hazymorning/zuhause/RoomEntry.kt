package io.github.hazymorning.zuhause

import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.edit.LocalEditMode
import io.github.hazymorning.zuhause.edit.rememberRoomEdit
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.home.homeRooms
import io.github.hazymorning.zuhause.room.RoomScreen
import io.github.hazymorning.zuhause.room.roomUiState
import io.github.hazymorning.zuhause.sheet.LocalSheets
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * The rooms in Home's order side by side, the one [key] opened in front: a sideways swipe on a room's hero moves to the
 * next or the previous room, and each room's header follows with it. The key stays the room that was opened, and Back
 * from any of them leads to where it was opened. Settling on another room is a use of it; in edit mode the room stays.
 * A room opened that Home does not show, such as one taken off it, stands alone. A room that is gone closes its key.
 * A pull down closes the room as Back does ([onClose]), unless it is a tab of the bottom navigation, a place rather than
 * a page over Home, or edit mode arranges it.
 */
@Composable
fun RoomEntry(app: App, backStack: NavBackStack<NavKey>, key: RoomKey, padding: PaddingValues, onClose: () -> Unit) {
    val order by app.state.collectUiState { state ->
        state.layout?.run { homeRooms().map { it.id to it.name } }.orEmpty()
    }
    val rooms = order.takeIf { rooms -> rooms.any { it.first == key.roomId } } ?: listOf(key.roomId to null)
    val pager = rememberPagerState(initialPage = rooms.indexOfFirst { it.first == key.roomId }) { rooms.size }
    val shown by rememberUpdatedState(rooms)
    LaunchedEffect(pager) {
        snapshotFlow { shown.getOrNull(pager.settledPage)?.first }
            .distinctUntilChanged()
            .drop(1)
            .collect { room -> if (room != null) app.countUse(room) }
    }
    val isEditing = LocalEditMode.current.isOn
    val scope = rememberCoroutineScope()
    val fling = PagerDefaults.flingBehavior(state = pager)
    val isReversed = ScrollableDefaults.reverseDirection(LocalLayoutDirection.current, Orientation.Horizontal, false)
    val more = stringResource(R.string.room_more_name)
    HorizontalPager(
        state = pager,
        userScrollEnabled = false,
        beyondViewportPageCount = 0,
        key = { rooms[it].first.value },
    ) { page ->
        val room = rooms[page].first
        val state by app.state.collectUiState { roomUiState(it, room) }
        val isTab by app.state.collectUiState { shown -> shown.tabs.any { it.room == room.value } }
        val shownRoom = state
        // TalkBack moves as the swipe does, by the actions of the hero.
        val previous = (page - 1).takeIf { it >= 0 }
        val next = (page + 1).takeIf { it < rooms.size }
        val previousLabel = previous?.let { stringResource(R.string.room_previous, rooms[it].second ?: more) }
        val nextLabel = next?.let { stringResource(R.string.room_next, rooms[it].second ?: more) }
        val move = { to: Int, label: String ->
            CustomAccessibilityAction(label) {
                scope.launch { pager.animateScrollToPage(to) }
                true
            }
        }
        val actions =
            listOfNotNull(
                previous?.let { move(it, checkNotNull(previousLabel)) },
                next?.let { move(it, checkNotNull(nextLabel)) },
            )
        if (shownRoom == null) {
            LaunchedEffect(key) { backStack.remove(key) }
        } else {
            RoomScreen(
                state = shownRoom,
                onSend = app::send,
                contentPadding = padding,
                swipe =
                if (isEditing || rooms.size == 1) {
                    Modifier
                } else {
                    Modifier.swipeRooms(pager = pager, fling = fling, isReversed = isReversed, actions = actions)
                },
                edit = rememberRoomEdit(app, LocalSheets.current, room),
                onClose = onClose.takeUnless { isEditing || isTab },
            )
        }
    }
}

// A sideways swipe moves the pager on its own snapping fling; TalkBack offers the same as [actions].
private fun Modifier.swipeRooms(
    pager: PagerState,
    fling: FlingBehavior,
    isReversed: Boolean,
    actions: List<CustomAccessibilityAction>,
): Modifier =
    semantics(mergeDescendants = true) { customActions = actions }
        .scrollable(
            state = pager,
            orientation = Orientation.Horizontal,
            reverseDirection = isReversed,
            flingBehavior = fling,
        )
