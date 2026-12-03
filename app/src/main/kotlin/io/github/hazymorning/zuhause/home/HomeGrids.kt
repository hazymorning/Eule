package io.github.hazymorning.zuhause.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardGlyph
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.ScenePill
import io.github.hazymorning.zuhause.design.control.rememberHaptics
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
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.rememberRoomPicture
import io.github.hazymorning.zuhause.room.roomLine
import io.github.hazymorning.zuhause.room.roomName

/**
 * Home's favourites: the scenes as a row of pills, then the other cards two to a row, speakers and TVs too, so every
 * row is one calm line of two and no low scene leaves a gap beside a tall tile. A long press moves a card, which pins
 * it; in edit mode the scenes are tiles of their own grid, so they move as well, a tap opens a card's sheet, which can
 * take it out of the favourites. The heading adds a card, quietly outside edit mode. [byKey] holds the cards taken out
 * as well.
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
    val (scenes, tiles) = cards.partition { it.type == CardType.Scene }
    val grid = @Composable { part: List<CardUiState> ->
        ReorderGrid(
            items = part.map { it.key },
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
    }
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle),
    ) {
        SectionHeader(
            title = stringResource(R.string.home_favourites),
            action = stringResource(if (isEditing) R.string.edit_add_card else R.string.home_add),
            onAction = edit.onAddCard,
            isActionMuted = !isEditing,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.grid)) {
            when {
                scenes.isEmpty() -> Unit
                isEditing -> grid(scenes)
                else -> ScenePills(scenes = scenes, onSend = onSend)
            }
            if (tiles.isNotEmpty()) grid(tiles)
        }
    }
}

// The favourite scenes as pills, as many to a line as fit; a tap runs one with a confirming tick.
@Composable
private fun ScenePills(scenes: List<CardUiState>, onSend: SendCommand) {
    val haptics = rememberHaptics()
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.grid),
        verticalArrangement = Arrangement.spacedBy(Spacing.grid),
    ) {
        scenes.forEach { card ->
            key(card.key) {
                ScenePill(
                    glyph = cardGlyph(card),
                    name = card.name,
                    onRun = {
                        haptics.confirm()
                        onSend(Command.Run(card.controls), card.subjects, true)
                    },
                    modifier = Modifier.testTag(TestTags.card(card.main.value)),
                    description = stringResource(R.string.card_start, card.name),
                    isPending = card.isPending,
                    error = card.error?.let { errorText(it) },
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

@Composable
private fun FavouriteCard(card: CardUiState, onSend: SendCommand, isEditing: Boolean, note: String? = null) {
    Card(
        card = card,
        onSend = { command, isUse -> onSend(command, card.subjects, isUse) },
        isWide = false,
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
        isEditing = isEditing,
    )
}

private const val HIDDEN = "hidden"
