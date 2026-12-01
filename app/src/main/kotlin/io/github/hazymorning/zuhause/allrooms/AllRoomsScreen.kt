package io.github.hazymorning.zuhause.allrooms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.backdrop.rememberBackdrop
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.component.AllRoomsGrid
import io.github.hazymorning.zuhause.design.component.GeneratedBackdrop
import io.github.hazymorning.zuhause.design.component.HomeBackdrop
import io.github.hazymorning.zuhause.design.component.TopBar
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.room.AllRoomsRoomTile
import io.github.hazymorning.zuhause.room.coveredByRoom

/** All rooms (screens 2), on Home's palette: the pinned top bar with back, and the room tiles by level. */
@Composable
fun AllRoomsScreen(
    state: AllRoomsUiState,
    onBack: () -> Unit,
    onOpenRoom: (RoomId) -> Unit,
    onSend: SendCommand,
    modifier: Modifier = Modifier,
) {
    val backdrop = rememberBackdrop(state.backdrop)
    AppTheme(backdrop = backdrop) {
        Box(modifier.fillMaxSize().coveredByRoom()) {
            if (backdrop is BackdropImage) HomeBackdrop(backdrop) else GeneratedBackdrop()
            val grid = rememberLazyGridState()
            val isScrolled by remember {
                derivedStateOf { grid.firstVisibleItemIndex > 0 || grid.firstVisibleItemScrollOffset > 0 }
            }
            val other = stringResource(R.string.all_rooms_other)
            val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + Sizes.topBarHeight
            AllRoomsGrid(
                heading = stringResource(R.string.home_all_rooms),
                levels = state.levels.map { (name, rooms) -> (name ?: other.takeIf { state.hasLevels }) to rooms },
                key = { it.id.value },
                state = grid,
                contentPadding = PaddingValues(top = top),
            ) { room ->
                AllRoomsRoomTile(room = room, isDisabled = state.isDisabled, onOpen = onOpenRoom, onSend = onSend)
            }
            TopBar(onBack = onBack, connection = state.notice, isFilled = isScrolled)
        }
    }
}
