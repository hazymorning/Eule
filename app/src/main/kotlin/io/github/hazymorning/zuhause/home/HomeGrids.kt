package io.github.hazymorning.zuhause.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.room.RoomTile
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.rememberRoomPicture
import io.github.hazymorning.zuhause.room.roomLight
import io.github.hazymorning.zuhause.room.roomLine
import io.github.hazymorning.zuhause.room.roomName

/**
 * Home's favourites: small cards two to a row, speakers and TVs across it. A long press moves one, which pins it; in
 * edit mode a tap changes one and the heading offers Add card.
 */
@Composable
internal fun HomeFavourites(cards: List<CardUiState>, onSend: SendCommand, edit: HomeEdit, scroll: DragScroll) {
    val isEditing = edit.bar.isEditing
    val byKey = cards.associateBy { it.key }
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionHeader),
    ) {
        SectionHeader(
            title = stringResource(R.string.home_favourites),
            action = stringResource(R.string.edit_add_card).takeIf { isEditing },
            onAction = edit.onAddCard,
        )
        ReorderGrid(
            items = cards.map { it.key },
            isWide = { byKey[it]?.type == CardType.Media },
            edit =
            GridEdit(
                bar = edit.bar,
                actions = edit.favourites,
                label = { byKey[it]?.name.orEmpty() },
                scroll = scroll,
            ),
            shape = RoundedCornerShape(Radii.card),
        ) { key ->
            byKey[key]?.let { card ->
                Card(
                    card = card,
                    onSend = { command, isUse -> onSend(command, card.subjects, isUse) },
                    isCompact = true,
                    isEditing = isEditing,
                )
            }
        }
    }
}

/** The rooms as tiles two to a row: after "All rooms", and always in edit mode, where the hidden ones show faintly. */
@Composable
internal fun RoomGrid(
    rooms: List<RoomSummary>,
    onOpenRoom: (RoomId) -> Unit,
    onSend: SendCommand,
    edit: HomeEdit,
    scroll: DragScroll,
) {
    val isEditing = edit.bar.isEditing
    val byId = rooms.associateBy { it.id }
    val more = stringResource(R.string.room_more_name)
    ReorderGrid(
        items = rooms.map { it.id },
        isWide = { false },
        edit = GridEdit(bar = edit.bar, actions = edit.rooms, label = { byId[it]?.name ?: more }, scroll = scroll),
        shape = RoundedCornerShape(Radii.hero),
        modifier = Modifier.padding(horizontal = Spacing.page),
    ) { id ->
        byId[id]?.let { room ->
            RoomTile(
                name = roomName(room),
                summary = if (room.isHidden) stringResource(R.string.edit_hidden) else roomLine(room, false),
                tone = room.tone,
                onTap = { onOpenRoom(room.id) },
                modifier = Modifier.alpha(if (room.isHidden) Alphas.hidden else 1f),
                picture = rememberRoomPicture(room),
                light = roomLight(room, onSend),
                isEditing = isEditing,
            )
        }
    }
}
