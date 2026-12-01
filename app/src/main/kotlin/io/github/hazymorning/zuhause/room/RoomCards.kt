package io.github.hazymorning.zuhause.room

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.backdrop.rememberBackdrop
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.component.RoomCard
import io.github.hazymorning.zuhause.design.component.RoomTile
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.LayoutKey

/** A room card in Home's room row, in its room's palette; the room grows from it. */
@Composable
fun HomeRoomCard(
    room: RoomSummary,
    isDisabled: Boolean,
    onOpen: (RoomId) -> Unit,
    onSend: SendCommand,
    modifier: Modifier = Modifier,
) {
    val backdrop = rememberBackdrop(room.backdrop)
    AppTheme(backdrop = backdrop) {
        RoomCard(
            name = room.name ?: stringResource(R.string.room_more_name),
            backdrop = backdrop,
            temperature = room.temperature,
            light = room.light,
            onOpen = { onOpen(room.id) },
            onToggleLight = { onSend(room.toggleLight, listOf(LayoutKey.Room(room.id)), true) },
            onEdit = null,
            modifier = modifier.roomCard(room.id).testTag(TestTags.room(room.id.value)),
            isLightPending = room.isLightPending,
            isLightError = room.isLightError,
            isDisabled = isDisabled,
        )
    }
}

/** A room tile in All rooms, in its room's palette; the room grows from it. */
@Composable
fun AllRoomsRoomTile(
    room: RoomSummary,
    isDisabled: Boolean,
    onOpen: (RoomId) -> Unit,
    onSend: SendCommand,
    modifier: Modifier = Modifier,
) {
    val backdrop = rememberBackdrop(room.backdrop)
    AppTheme(backdrop = backdrop) {
        RoomTile(
            name = room.name ?: stringResource(R.string.room_more_name),
            backdrop = backdrop,
            temperature = room.temperature,
            light = room.light,
            onOpen = { onOpen(room.id) },
            onToggleLight = { onSend(room.toggleLight, listOf(LayoutKey.Room(room.id)), true) },
            onEdit = null,
            modifier = modifier.roomCard(room.id),
            isLightPending = room.isLightPending,
            isLightError = room.isLightError,
            isDisabled = isDisabled,
        )
    }
}
