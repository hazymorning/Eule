package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.sheet.SheetAction
import io.github.hazymorning.zuhause.design.sheet.SheetGap
import io.github.hazymorning.zuhause.design.sheet.SheetMessage
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.haclient.RoomId

/**
 * The confirmation of a reset to automatic, of [room] or, when it is null, of everything: what goes back, how many
 * changes that are, and that Undo brings them back, over Reset, which stays where it is, faded, while there is nothing
 * to reset, as every key that cannot act yet does. Home Assistant is never touched. Reset ends with [onDone]; a pull
 * down cancels.
 */
@Composable
internal fun resetPage(app: App, room: RoomId?, onDone: () -> Unit): EditPage {
    val count by app.state.collectUiState { it.resetCount(room) }
    val name by app.state.collectUiState { state -> state.layout?.run { rooms.find { it.id == room }?.name } }
    val more = stringResource(R.string.room_more_name)
    val body =
        if (room == null) {
            stringResource(R.string.edit_reset_everything_body)
        } else {
            stringResource(R.string.edit_reset_room_body, name ?: more)
        }
    val summary =
        if (count > 0) {
            pluralStringResource(id = R.plurals.edit_reset_count, count = count, count)
        } else {
            stringResource(R.string.edit_reset_none)
        }
    val reset =
        SheetAction(
            text = stringResource(R.string.edit_reset_button),
            onTap = {
                app.reset(room)
                onDone()
            },
            isEnabled = count > 0,
        )
    return EditPage(
        title = stringResource(R.string.edit_reset_heading),
        subtitle = room?.let { name ?: more },
        answers = listOf(reset),
    ) {
        Column(modifier = Modifier.endingOnWords(), verticalArrangement = Arrangement.spacedBy(SheetGap)) {
            SheetMessage(text = body)
            SheetMessage(text = summary)
        }
    }
}
