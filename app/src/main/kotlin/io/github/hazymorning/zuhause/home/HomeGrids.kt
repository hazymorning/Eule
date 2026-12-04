package io.github.hazymorning.zuhause.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.room.RoomTile
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.animateSizeWithShadows
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.HiddenGrid
import io.github.hazymorning.zuhause.edit.HiddenPart
import io.github.hazymorning.zuhause.edit.HiddenSection
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.rememberRoomPicture
import io.github.hazymorning.zuhause.room.roomLine
import io.github.hazymorning.zuhause.room.roomName

/**
 * Home's favourites, every one a tile of the one size, two to a row, a scene too, so every row is one calm line of two:
 * at most four of them; "Show all" in the heading opens all of them on a page of their own ([onOpenAll]). In edit mode
 * all of them show, and the heading's action adds a card; a long press or a grip moves a card, a tap opens its sheet.
 */
@Composable
internal fun HomeFavourites(
    cards: List<CardUiState>,
    byKey: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    onOpenAll: () -> Unit,
    edit: HomeEdit,
    scroll: DragScroll,
) {
    val isEditing = edit.bar.isEditing
    Column(
        // Its tiles' shadows stay whole under the last row as it grows and shrinks.
        modifier = Modifier.padding(horizontal = Spacing.page).animateSizeWithShadows(Motion.fold),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle),
    ) {
        SectionHeader(
            title = stringResource(R.string.home_favourites),
            action = stringResource(if (isEditing) R.string.edit_add_card else R.string.home_all),
            onAction = if (isEditing) edit.onAddCard else onOpenAll,
            isActionMuted = !isEditing,
            modifier = Modifier.testTag(TestTags.HOME_ALL_FAVOURITES),
        )
        FavouritesGrid(
            cards = if (isEditing) cards else cards.take(SHOWN_FAVOURITES),
            byKey = byKey,
            onSend = onSend,
            edit = edit,
            scroll = scroll,
        )
    }
}

/**
 * Favourites as tiles of the one size, two to a row; in edit mode a long press or a grip moves one and a tap opens its
 * sheet.
 */
@Composable
internal fun FavouritesGrid(
    cards: List<CardUiState>,
    byKey: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    edit: HomeEdit,
    scroll: DragScroll,
    modifier: Modifier = Modifier,
) {
    val isEditing = edit.bar.isEditing
    ReorderGrid(
        items = cards.map { it.key },
        isWide = { false },
        edit = GridEdit(bar = edit.bar, actions = edit.favourites, label = { byKey[it]?.name.orEmpty() }, scroll = scroll),
        shape = RoundedCornerShape(Radii.card),
        modifier = modifier,
    ) { key -> byKey[key]?.let { FavouriteCard(card = it, onSend = onSend, isEditing = isEditing) } }
}

/** The rooms as tiles two to a row: after "Overview", and always in edit mode. [byId] holds the hidden rooms too. */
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
        shape = RoundedCornerShape(Radii.card),
        modifier = Modifier.padding(horizontal = Spacing.page),
    ) { id ->
        byId[id]?.let { room ->
            HomeTile(room = room, onOpenRoom = onOpenRoom, onSend = onSend, isEditing = edit.bar.isEditing)
        }
    }
}

/** What is hidden on Home, last in edit mode while there is any: the cards taken out of the favourites and the rooms. */
internal fun LazyListScope.homeHidden(
    state: HomeUiState,
    byKey: Map<CardKey, CardUiState>,
    byId: Map<RoomId, RoomSummary>,
    onSend: SendCommand,
    edit: HomeEdit,
) {
    val cards = state.removedFavourites.map { it.key }
    val rooms = state.rooms.filter { it.isHidden }.map { it.id }
    if (cards.isEmpty() && rooms.isEmpty()) return
    item(key = HIDDEN) {
        HomeHidden(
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

// The cards taken out of the favourites, each with its room, then the hidden rooms, faint; a tap opens one's sheet,
// which shows it again.
@Composable
private fun HomeHidden(
    cards: List<CardKey>,
    rooms: List<RoomId>,
    byKey: Map<CardKey, CardUiState>,
    byId: Map<RoomId, RoomSummary>,
    onSend: SendCommand,
    edit: HomeEdit,
    modifier: Modifier = Modifier,
) {
    val more = stringResource(R.string.room_more_name)
    HiddenSection(modifier = modifier.padding(horizontal = Spacing.page)) {
        HiddenPart(isShown = cards.isNotEmpty()) {
            HiddenGrid(
                items = cards,
                isWide = { false },
                label = { byKey[it]?.name.orEmpty() },
                onTap = edit.favourites.onTap,
                shape = RoundedCornerShape(Radii.card),
            ) { key ->
                byKey[key]?.let { FavouriteCard(card = it, onSend = onSend, isEditing = false, note = it.roomName) }
            }
        }
        HiddenPart(isShown = rooms.isNotEmpty()) {
            HiddenGrid(
                items = rooms,
                isWide = { false },
                label = { byId[it]?.name ?: more },
                onTap = edit.rooms.onTap,
                shape = RoundedCornerShape(Radii.card),
            ) { id ->
                byId[id]?.let { room -> HomeTile(room = room, onOpenRoom = {}, onSend = onSend, isEditing = false) }
            }
        }
    }
}

// A favourite's tile, a scene's as whole as a device's.
@Composable
private fun FavouriteCard(card: CardUiState, onSend: SendCommand, isEditing: Boolean, note: String? = null) {
    Card(
        card = card,
        onSend = { command, isUse -> onSend(command, card.subjects, isUse) },
        isWide = false,
        isEditing = isEditing,
        note = note,
        isWholeTile = true,
    )
}

@Composable
private fun HomeTile(room: RoomSummary, onOpenRoom: (RoomId) -> Unit, onSend: SendCommand, isEditing: Boolean) {
    RoomTile(
        name = roomName(room),
        summary = roomLine(room, false),
        onTap = { onOpenRoom(room.id) },
        picture = rememberRoomPicture(room),
        isEditing = isEditing,
    )
}

private const val HIDDEN = "hidden"

// How many favourites Home shows; the page of favourites shows all of them.
private const val SHOWN_FAVOURITES = 4
