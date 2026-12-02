package io.github.hazymorning.zuhause.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.room.RoomTile
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.edit.RemovedGrid
import io.github.hazymorning.zuhause.edit.RemovedPart
import io.github.hazymorning.zuhause.edit.RemovedSection
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.rememberRoomPicture
import io.github.hazymorning.zuhause.room.roomLight
import io.github.hazymorning.zuhause.room.roomLine
import io.github.hazymorning.zuhause.room.roomName

/**
 * Home's favourites: small cards two to a row, speakers and TVs across it. A long press moves one, which pins it; in
 * edit mode a tap changes one, its badge takes it out of the favourites, and the heading offers Add card. [byKey]
 * holds the cards taken out as well, which fade on their way.
 */
@Composable
internal fun HomeFavourites(
    cards: List<CardUiState>,
    byKey: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    edit: HomeEdit,
    scroll: DragScroll,
) {
    val isEditing = edit.bar.isEditing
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
        ) { key -> byKey[key]?.let { FavouriteCard(card = it, onSend = onSend, isEditing = isEditing) } }
    }
}

/**
 * The rooms as tiles two to a row: after "All rooms", and always in edit mode, where each wears its remove badge.
 * [byId] holds the hidden rooms as well, which fade on their way.
 */
@Composable
internal fun RoomGrid(
    rooms: List<RoomSummary>,
    byId: Map<RoomId, RoomSummary>,
    onOpenRoom: (RoomId) -> Unit,
    onSend: SendCommand,
    edit: HomeEdit,
    scroll: DragScroll,
) {
    val more = stringResource(R.string.room_more_name)
    ReorderGrid(
        items = rooms.map { it.id },
        isWide = { false },
        edit = GridEdit(bar = edit.bar, actions = edit.rooms, label = { byId[it]?.name ?: more }, scroll = scroll),
        shape = RoundedCornerShape(Radii.hero),
        modifier = Modifier.padding(horizontal = Spacing.page),
    ) { id ->
        byId[id]?.let { room ->
            HomeTile(room = room, onOpenRoom = onOpenRoom, onSend = onSend, isEditing = edit.bar.isEditing)
        }
    }
}

/** What edit mode took out of Home, last, while there is any: the cards taken out of the favourites and the rooms. */
internal fun LazyListScope.homeRemoved(
    state: HomeUiState,
    byKey: Map<CardKey, CardUiState>,
    byId: Map<RoomId, RoomSummary>,
    onSend: SendCommand,
    edit: HomeEdit,
) {
    val cards = state.removedFavourites.map { it.key }
    val rooms = state.rooms.filter { it.isHidden }.map { it.id }
    if (cards.isEmpty() && rooms.isEmpty()) return
    item(key = REMOVED) {
        HomeRemoved(
            cards = cards,
            rooms = rooms,
            byKey = byKey,
            byId = byId,
            onSend = onSend,
            edit = edit,
            modifier = Modifier.animateItem(fadeInSpec = Motion.fade(), fadeOutSpec = Motion.fade()),
        )
    }
}

// The cards taken out of the favourites, each with its room, then the hidden rooms, faint; a plus brings one back.
@Composable
private fun HomeRemoved(
    cards: List<CardKey>,
    rooms: List<RoomId>,
    byKey: Map<CardKey, CardUiState>,
    byId: Map<RoomId, RoomSummary>,
    onSend: SendCommand,
    edit: HomeEdit,
    modifier: Modifier = Modifier,
) {
    val more = stringResource(R.string.room_more_name)
    RemovedSection(modifier = modifier.padding(horizontal = Spacing.page)) {
        RemovedPart(isShown = cards.isNotEmpty()) {
            RemovedGrid(
                items = cards,
                isWide = { byKey[it]?.type == CardType.Media },
                label = { byKey[it]?.name.orEmpty() },
                onRestore = edit.onRestoreFavourite,
                shape = RoundedCornerShape(Radii.card),
            ) { key ->
                byKey[key]?.let { FavouriteCard(card = it, onSend = onSend, isEditing = false, note = it.roomName) }
            }
        }
        RemovedPart(isShown = rooms.isNotEmpty()) {
            RemovedGrid(
                items = rooms,
                isWide = { false },
                label = { byId[it]?.name ?: more },
                onRestore = edit.onRestoreRoom,
                shape = RoundedCornerShape(Radii.hero),
            ) { id ->
                byId[id]?.let { room -> HomeTile(room = room, onOpenRoom = {}, onSend = onSend, isEditing = false) }
            }
        }
    }
}

@Composable
private fun FavouriteCard(card: CardUiState, onSend: SendCommand, isEditing: Boolean, note: String? = null) {
    Card(
        card = card,
        onSend = { command, isUse -> onSend(command, card.subjects, isUse) },
        isCompact = true,
        isEditing = isEditing,
        note = note,
    )
}

@Composable
private fun HomeTile(room: RoomSummary, onOpenRoom: (RoomId) -> Unit, onSend: SendCommand, isEditing: Boolean) {
    RoomTile(
        name = roomName(room),
        summary = roomLine(room, false),
        tone = room.tone,
        onTap = { onOpenRoom(room.id) },
        picture = rememberRoomPicture(room),
        light = roomLight(room, onSend),
        isEditing = isEditing,
    )
}

private const val REMOVED = "removed"
