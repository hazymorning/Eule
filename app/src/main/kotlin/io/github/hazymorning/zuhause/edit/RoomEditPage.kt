package io.github.hazymorning.zuhause.edit

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.room.roomName
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/**
 * A room in edit mode: opening it (from Home), its name, its picture from the phone or Home Assistant's, whether it
 * shows, and its reset. A picture is chosen with the system's photo picker, which needs no permission; null once the
 * room is gone.
 */
@Composable
internal fun roomEditPage(
    app: App,
    sheets: Sheets,
    key: SheetKey.EditRoom,
    onOpenRoom: (RoomId) -> Unit,
    onDone: () -> Unit,
): EditPage? {
    val state by app.state.collectUiState { roomEditUiState(it, key.room) }
    val pick =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked ->
            if (picked != null) sheets.open(SheetKey.Crop(key.room, picked.toString()))
        }
    val shown = state ?: return null
    val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    val open = {
        onDone()
        onOpenRoom(key.room)
    }
    return EditPage(title = roomName(shown.summary), subtitle = shown.summary.floor) {
        RoomEdit(
            app = app,
            shown = shown,
            onOpen = open.takeIf { key.canOpen },
            onPick = { pick.launch(request) },
            onReset = { sheets.open(SheetKey.Reset(key.room)) },
        )
    }
}

@Composable
private fun RoomEdit(
    app: App,
    shown: RoomEditUiState,
    onOpen: (() -> Unit)?,
    onPick: () -> Unit,
    onReset: () -> Unit,
) {
    val room = shown.room
    val subject = LayoutKey.Room(room.id)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.controlGroup)) {
        if (onOpen != null) WideButton(text = stringResource(R.string.edit_open_room), onTap = onOpen)
        Field(stringResource(R.string.edit_name)) {
            NameField(
                name = roomName(shown.summary),
                automatic = room.generatedName ?: stringResource(R.string.room_more_name),
            ) { app.rename(subject, it) }
        }
        Field(stringResource(R.string.edit_picture)) {
            val choose = stringResource(R.string.edit_choose_picture)
            val remove = stringResource(R.string.edit_remove_picture)
            val rows =
                buildList<@Composable () -> Unit> {
                    add { ListRow(title = choose, onTap = onPick) }
                    if (shown.summary.ownPicture != null) {
                        add { ListRow(title = remove, onTap = { app.setRoomPicture(room.id, picture = null) }) }
                    }
                }
            SettingsGroup(rows = rows)
        }
        WideButton(
            text = stringResource(if (room.isHidden) R.string.edit_show_room else R.string.edit_hide_room),
            onTap = { app.setShown(subject, isShown = room.isHidden) },
            isQuiet = true,
        )
        WideButton(text = stringResource(R.string.edit_reset_room), onTap = onReset, isQuiet = true)
    }
}
