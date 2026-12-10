package io.github.hazymorning.zuhause.edit

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.sheet.SheetAction
import io.github.hazymorning.zuhause.design.sheet.SheetGap
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.room.LocalOwnPictures
import io.github.hazymorning.zuhause.room.roomName
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets
import kotlinx.coroutines.launch

/**
 * A room itself in edit mode, from the pencil at its top, under its glyph, name and floor: its name, typed right in
 * its row, and under it who sees the room's picture. At its foot, in their words: choosing a picture, what the sheet is
 * there for besides the name, in the accent, and over it sharing this phone's own picture with everyone and removing
 * the picture, where they can be, each turning while it works. A picture is chosen with the system's photo picker,
 * which needs no permission, and goes to everyone in the home through Home Assistant where that can be, else stays on
 * this phone, which the sheet says. Null once the room is gone.
 */
@Composable
internal fun roomEditPage(app: App, sheets: Sheets, key: SheetKey.EditRoom): EditPage? {
    val state by app.state.collectUiState { roomEditUiState(it, key.room) }
    val pick =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked ->
            if (picked != null) sheets.open(SheetKey.Crop(key.room, picked.toString()))
        }
    val pictures = LocalOwnPictures.current
    val scope = rememberCoroutineScope()
    val reach by produceState<PictureReach?>(initialValue = null, key.room) { value = app.pictureReach(key.room) }
    var pending by remember(key.room) { mutableStateOf<PictureRow?>(null) }
    val shown = state ?: return null
    val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    val room = shown.room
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
    val hasOwn = shown.summary.ownPicture != null
    val isEveryone = reach == PictureReach.Everyone
    val choose = SheetAction(stringResource(R.string.edit_choose_picture), onTap = { pick.launch(request) })
    val share =
        SheetAction(
            stringResource(R.string.edit_share_picture),
            onTap = { if (pictures != null) run(PictureRow.Share) { app.shareOwnPicture(room.id, pictures) } },
            isPending = pending == PictureRow.Share,
            canWait = true,
        ).takeIf { hasOwn && isEveryone && pictures != null }
    val remove =
        when {
            hasOwn -> {
                SheetAction(
                    stringResource(R.string.edit_remove_picture),
                    onTap = { app.setRoomPicture(room.id, picture = null) },
                )
            }

            shown.summary.picture != null && isEveryone -> {
                SheetAction(
                    stringResource(R.string.edit_remove_shared_picture),
                    onTap = { run(PictureRow.Remove) { app.removeSharedRoomPicture(room.id) } },
                    isPending = pending == PictureRow.Remove,
                    canWait = true,
                )
            }

            else -> {
                null
            }
        }
    val label = stringResource(R.string.edit_name)
    val automatic = room.generatedName ?: stringResource(R.string.room_more_name)
    return EditPage(
        title = roomName(shown.summary),
        subtitle = shown.summary.floor,
        glyph = Glyph.Room,
        main = choose,
        actions = listOfNotNull(share, remove),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SheetGap)) {
            SettingsGroup(
                rows =
                listOf {
                    NameField(name = roomName(shown.summary), automatic = automatic, label = label) {
                        app.rename(LayoutKey.Room(room.id), it)
                    }
                },
            )
            reachNote(reach, hasOwn)?.let { note ->
                Text(
                    text = note,
                    style = Zuhause.type.label,
                    colour = Zuhause.colours.textSecondary,
                    modifier = Modifier.padding(horizontal = Zuhause.indent),
                )
            }
        }
    }
}

// The picture's actions that take a moment, each turning while it works.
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
