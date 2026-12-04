package io.github.hazymorning.zuhause.edit

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.room.LocalOwnPictures
import io.github.hazymorning.zuhause.room.roomName
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets
import kotlinx.coroutines.launch

/**
 * A room in edit mode: its name, its picture, opening it (from Home and Lights), and last whether it shows. A picture
 * is chosen with the system's photo picker, which needs no permission, and goes to everyone in the home through Home
 * Assistant where that can be, else stays on this phone, which the page says. Hiding or showing the room ends with
 * [onDone]; null once the room is gone.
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
            onDone = onDone,
        )
    }
}

@Composable
private fun RoomEdit(
    app: App,
    shown: RoomEditUiState,
    onOpen: (() -> Unit)?,
    onPick: () -> Unit,
    onDone: () -> Unit,
) {
    val room = shown.room
    val subject = LayoutKey.Room(room.id)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        Field(stringResource(R.string.edit_name)) {
            NameField(
                name = roomName(shown.summary),
                automatic = room.generatedName ?: stringResource(R.string.room_more_name),
            ) { app.rename(subject, it) }
        }
        Field(stringResource(R.string.edit_picture)) { Picture(app = app, shown = shown, onPick = onPick) }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.grid)) {
            if (onOpen != null) {
                WideButton(text = stringResource(R.string.edit_open_room), onTap = onOpen, isQuiet = true)
            }
            WideButton(
                text = stringResource(if (room.isHidden) R.string.edit_show_room else R.string.edit_hide_room),
                onTap = {
                    app.setShown(subject, isShown = room.isHidden)
                    onDone()
                },
                isQuiet = true,
            )
        }
    }
}

// Choose, share this phone's own picture, remove; under them, who sees the room's picture.
@Composable
private fun Picture(app: App, shown: RoomEditUiState, onPick: () -> Unit) {
    val room = shown.room.id
    val pictures = LocalOwnPictures.current
    val scope = rememberCoroutineScope()
    val reach by produceState<PictureReach?>(initialValue = null, room) { value = app.pictureReach(room) }
    var pending by remember(room) { mutableStateOf<PictureRow?>(null) }
    val run = { row: PictureRow, work: suspend () -> Unit ->
        pending = row
        scope.launch {
            try {
                work()
            } finally {
                pending = null
            }
        }
    }
    val mark = { row: PictureRow -> if (pending == row) RowMark.Pending else RowMark.None }
    val hasOwn = shown.summary.ownPicture != null
    val isEveryone = reach == PictureReach.Everyone
    val choose = stringResource(R.string.edit_choose_picture)
    val share = stringResource(R.string.edit_share_picture)
    val removeOwn = stringResource(R.string.edit_remove_picture)
    val removeShared = stringResource(R.string.edit_remove_shared_picture)
    val forEveryone = stringResource(R.string.edit_picture_for_everyone)
    val rows =
        buildList<@Composable () -> Unit> {
            add { ListRow(title = choose, onTap = onPick) }
            if (hasOwn && isEveryone && pictures != null) {
                add {
                    ListRow(title = share, mark = mark(PictureRow.Share), onTap = {
                        run(PictureRow.Share) { app.shareOwnPicture(room, pictures) }
                    })
                }
            }
            if (hasOwn) {
                add { ListRow(title = removeOwn, onTap = { app.setRoomPicture(room, picture = null) }) }
            } else if (shown.summary.picture != null && isEveryone) {
                add {
                    ListRow(title = removeShared, detail = forEveryone, mark = mark(PictureRow.Remove), onTap = {
                        run(PictureRow.Remove) { app.removeSharedRoomPicture(room) }
                    })
                }
            }
        }
    SettingsGroup(rows = rows)
    reachNote(reach, hasOwn)?.let { note ->
        Text(text = note, style = Zuhause.type.label, colour = Zuhause.colours.textSecondary)
    }
}

// The rows of the picture that take a moment, each turning while it works.
private enum class PictureRow { Share, Remove }

// Who sees the room's picture: everyone in the home, or this phone only and why; nothing while that is not known.
@Composable
private fun reachNote(reach: PictureReach?, hasOwn: Boolean): String? =
    when (reach) {
        PictureReach.Everyone -> {
            stringResource(if (hasOwn) R.string.edit_picture_this_phone else R.string.edit_picture_everyone)
        }

        PictureReach.NotAdmin -> {
            stringResource(R.string.edit_picture_not_admin)
        }

        PictureReach.AppRoom -> {
            stringResource(R.string.edit_picture_app_room, stringResource(R.string.app_name))
        }

        null -> {
            null
        }
    }
