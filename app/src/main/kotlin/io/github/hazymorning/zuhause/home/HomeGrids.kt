package io.github.hazymorning.zuhause.home

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.isWide
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.card.tileAspect
import io.github.hazymorning.zuhause.design.room.RoomCard
import io.github.hazymorning.zuhause.design.room.RoomTile
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.edit.SectionCards
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.rememberRoomPicture
import io.github.hazymorning.zuhause.room.roomLight
import io.github.hazymorning.zuhause.room.roomLine
import io.github.hazymorning.zuhause.room.roomName

/**
 * Cards as Home shows them, each in the size it has there: in a grid of two to a row, a larger one across the row, or
 * in a row that scrolls sideways ([form]), every one a tile; in edit mode a long press or a grip moves one as [edit]
 * says, and a tap opens its sheet.
 */
@Composable
internal fun HomeCards(
    cards: List<CardUiState>,
    form: SectionForm,
    columns: Columns,
    onSend: SendCommand,
    edit: GridEdit<CardKey>,
    modifier: Modifier = Modifier,
) {
    val byKey = cards.associateBy { it.key }
    SectionCards(
        form = form,
        items = cards.map { it.key },
        rowWidth = columns.column,
        edit = edit,
        modifier = modifier,
        isWide = { byKey[it]?.isWide == true },
    ) { key, shown ->
        byKey[key]?.let { card ->
            HomeCard(card = card, onSend = onSend, isEditing = edit.isEditing, isTile = shown == SectionForm.Row)
        }
    }
}

/**
 * The rooms in the [form] edit mode gave them: a row of cards a tile and a half wide, a tile's shape, which scrolls
 * sideways, or tiles two to a row. [byId] finds each.
 */
@Composable
internal fun RoomCards(
    rooms: List<RoomSummary>,
    byId: Map<RoomId, RoomSummary>,
    form: SectionForm,
    columns: Columns,
    onOpenRoom: (RoomId) -> Unit,
    onSend: SendCommand,
    edit: HomeEdit,
    scroll: DragScroll,
) {
    val more = stringResource(R.string.room_more_name)
    val aspect = tileAspect(columns)
    val isEditing = edit.isEditing
    SectionCards(
        form = form,
        items = rooms.map { it.id },
        rowWidth = columns.wide,
        edit =
        GridEdit(isEditing = isEditing, actions = edit.rooms, label = { byId[it]?.name ?: more }, scroll = scroll),
    ) { id, shown ->
        val room = byId[id] ?: return@SectionCards
        when (shown) {
            SectionForm.Grid -> {
                HomeTile(room = room, onOpenRoom = onOpenRoom, isEditing = isEditing)
            }

            SectionForm.Row -> {
                RoomCard(
                    name = roomName(room),
                    summary = roomLine(room, withHumidity = false),
                    onTap = { onOpenRoom(room.id) },
                    modifier = Modifier.aspectRatio(aspect).testTag(TestTags.room(room.id.value)),
                    picture = rememberRoomPicture(room),
                    light = roomLight(room, onSend),
                    isEditing = isEditing,
                )
            }
        }
    }
}

// A card on Home in its size there, a tile's scene as whole as a device's; in a row ([isTile]) every card is a tile.
@Composable
private fun HomeCard(card: CardUiState, onSend: SendCommand, isEditing: Boolean, isTile: Boolean) {
    val isWide = card.isWide && !isTile
    Card(
        card = card,
        onSend = { command, isUse -> onSend(command, card.subjects, isUse) },
        isWide = isWide,
        hasVolume = card.size == CardSize.Large && !isTile,
        isEditing = isEditing,
        isWholeTile = !isWide,
    )
}

@Composable
private fun HomeTile(room: RoomSummary, onOpenRoom: (RoomId) -> Unit, isEditing: Boolean) {
    RoomTile(
        name = roomName(room),
        summary = roomLine(room, false),
        onTap = { onOpenRoom(room.id) },
        picture = rememberRoomPicture(room),
        isEditing = isEditing,
    )
}

