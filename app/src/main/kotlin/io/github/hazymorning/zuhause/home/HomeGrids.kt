package io.github.hazymorning.zuhause.home

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.FoldLink
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.room.RoomTile
import io.github.hazymorning.zuhause.design.settings.TabRow
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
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
 * at most four of them, and under them, while there are more, a quiet "More favourites" in the middle that unfolds the
 * rest and then folds them back. In edit mode all of them show; a long press or a grip moves a card, a tap opens its
 * sheet, which can take it out of the favourites. The heading adds a card, quietly outside edit mode. [byKey] holds the
 * cards taken out as well.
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
    var isUnfolded by rememberSaveable { mutableStateOf(false) }
    val isCut = !isEditing && cards.size > SHOWN_FAVOURITES
    val shown = if (isCut && !isUnfolded) cards.take(SHOWN_FAVOURITES) else cards
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page).animateContentSize(Motion.fold),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle),
    ) {
        SectionHeader(
            title = stringResource(R.string.home_favourites),
            action = stringResource(if (isEditing) R.string.edit_add_card else R.string.home_add),
            onAction = edit.onAddCard,
            isActionMuted = !isEditing,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.grid)) {
            ReorderGrid(
                items = shown.map { it.key },
                isWide = { false },
                edit =
                GridEdit(
                    bar = edit.bar,
                    actions = edit.favourites,
                    label = { byKey[it]?.name.orEmpty() },
                    scroll = scroll,
                ),
                shape = RoundedCornerShape(Radii.card),
            ) { key -> byKey[key]?.let { FavouriteCard(card = it, onSend = onSend, isEditing = isEditing) } }
            if (isCut) {
                FoldLink(
                    text =
                    stringResource(if (isUnfolded) R.string.home_fewer_favourites else R.string.home_more_favourites),
                    onTap = { isUnfolded = !isUnfolded },
                    modifier = Modifier.testTag(TestTags.HOME_MORE_FAVOURITES),
                )
            }
        }
    }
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

/**
 * The bottom bar's tabs in edit mode, each a row across the page with its glyph and name: a long press or its grip
 * moves it, a tap opens its sheet, where it chooses its glyph.
 */
@Composable
internal fun HomeTabs(edit: HomeEdit, scroll: DragScroll) {
    val names = Tab.entries.associateWith { tabName(it) }
    val glyphs = edit.tabs.associate { it.tab to it.glyph }
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle),
    ) {
        SectionHeader(title = stringResource(R.string.edit_tabs))
        ReorderGrid(
            items = edit.tabs.map { it.tab },
            isWide = { true },
            edit = GridEdit(bar = edit.bar, actions = edit.tabActions, label = names::getValue, scroll = scroll),
            shape = RoundedCornerShape(Radii.card),
        ) { tab -> glyphs[tab]?.let { TabRow(glyph = it, name = names.getValue(tab)) } }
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
        tone = room.tone,
        onTap = { onOpenRoom(room.id) },
        picture = rememberRoomPicture(room),
        isEditing = isEditing,
    )
}

private const val HIDDEN = "hidden"

// How many favourites Home shows until the rest are unfolded.
private const val SHOWN_FAVOURITES = 4
