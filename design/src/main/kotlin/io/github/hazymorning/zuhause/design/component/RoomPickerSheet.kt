package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R

/**
 * The room a card is in (components 7.19), opened in place of the card edit sheet: every room, the
 * [current] one checked, no chevrons (a tap chooses), and New room last with its add icon, which
 * opens the new room sheet in place of this one.
 */
@Composable
public fun RoomPickerSheet(
    cardName: String,
    rooms: List<String>,
    current: Int?,
    onPick: (Int) -> Unit,
    onNewRoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        SheetHead(icon = R.drawable.icon_rooms, name = stringResource(R.string.edit_room), subLine = cardName)
        rooms.forEachIndexed { index, room ->
            ValueRow(
                name = room,
                onTap = { onPick(index) },
                isSelected = index == current,
                hasDivider = index > 0,
                isChoice = true,
            )
        }
        ValueRow(
            name = stringResource(R.string.edit_new_room),
            onTap = onNewRoom,
            leadingIcon = R.drawable.icon_add,
            hasDivider = rooms.isNotEmpty(),
            isChoice = true,
        )
    }
}
