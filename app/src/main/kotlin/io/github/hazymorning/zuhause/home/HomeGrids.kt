package io.github.hazymorning.zuhause.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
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
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.card.tileAspect
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.room.RoomCard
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
import io.github.hazymorning.zuhause.edit.SectionCards
import io.github.hazymorning.zuhause.edit.formChoice
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.rememberRoomPicture
import io.github.hazymorning.zuhause.room.roomLight
import io.github.hazymorning.zuhause.room.roomLine
import io.github.hazymorning.zuhause.room.roomName

/**
 * Home's favourites, every one a tile of the one size, a scene too, in the [form] edit mode gave them: a grid of two
 * to a row, four of them, or a row that scrolls sideways through eight; "Show all" in the heading opens all of them on
 * a page of their own ([onOpenAll]). In edit mode all of them show, and the heading holds what adds a card and the
 * choice of the form; a long press or a grip moves a card, a tap opens its sheet.
 */
@Composable
internal fun HomeFavourites(
    cards: List<CardUiState>,
    byKey: Map<CardKey, CardUiState>,
    form: SectionForm,
    columns: Columns,
    onSend: SendCommand,
    onOpenAll: () -> Unit,
    edit: HomeEdit,
    scroll: DragScroll,
) {
    val isEditing = edit.bar.isEditing
    val most = if (form == SectionForm.Row) Counts.favouriteRowSlots else Counts.favouriteSlots
    Column(
        // Its tiles' shadows stay whole under the last row as it grows and shrinks.
        modifier = Modifier.animateSizeWithShadows(Motion.fold),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle),
    ) {
        SectionHeader(
            title = stringResource(R.string.home_favourites),
            action = stringResource(if (isEditing) R.string.edit_add_card else R.string.home_all),
            onAction = if (isEditing) edit.onAddCard else onOpenAll,
            isActionMuted = !isEditing,
            modifier = Modifier.padding(horizontal = Spacing.page).testTag(TestTags.HOME_ALL_FAVOURITES),
            end = formChoice(isEditing = isEditing, form = form) { edit.onForm(Section.Favourites, it) },
        )
        FavouriteCards(
            cards = if (isEditing) cards else cards.take(most),
            byKey = byKey,
            form = form,
            columns = columns,
            onSend = onSend,
            edit = edit,
            scroll = scroll,
        )
    }
}

/**
 * Favourites as tiles of the one size, in a grid of two to a row or in a row that scrolls sideways ([form]); in edit
 * mode a long press or a grip moves one and a tap opens its sheet.
 */
@Composable
internal fun FavouriteCards(
    cards: List<CardUiState>,
    byKey: Map<CardKey, CardUiState>,
    form: SectionForm,
    columns: Columns,
    onSend: SendCommand,
    edit: HomeEdit,
    scroll: DragScroll,
) {
    val isEditing = edit.bar.isEditing
    SectionCards(
        form = form,
        items = cards.map { it.key },
        rowWidth = columns.column,
        edit = GridEdit(bar = edit.bar, actions = edit.favourites, label = { byKey[it]?.name.orEmpty() }, scroll = scroll),
    ) { key, _ -> byKey[key]?.let { FavouriteCard(card = it, onSend = onSend, isEditing = isEditing) } }
}

/**
 * The rooms in the [form] edit mode gave them: a row of cards a tile and a half wide, a tile's shape, which scrolls
 * sideways, or tiles two to a row. [byId] holds the hidden rooms too.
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
    val isEditing = edit.bar.isEditing
    SectionCards(
        form = form,
        items = rooms.map { it.id },
        rowWidth = columns.wide,
        edit = GridEdit(bar = edit.bar, actions = edit.rooms, label = { byId[it]?.name ?: more }, scroll = scroll),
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
                byId[id]?.let { room -> HomeTile(room = room, onOpenRoom = {}, isEditing = false) }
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
private fun HomeTile(room: RoomSummary, onOpenRoom: (RoomId) -> Unit, isEditing: Boolean) {
    RoomTile(
        name = roomName(room),
        summary = roomLine(room, false),
        onTap = { onOpenRoom(room.id) },
        picture = rememberRoomPicture(room),
        isEditing = isEditing,
    )
}

private const val HIDDEN = "hidden"
