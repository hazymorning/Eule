package io.github.hazymorning.zuhause.search

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.PageSection
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SectionHeading
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.room.RoomTile
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.GridActions
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.SectionCards
import io.github.hazymorning.zuhause.edit.SectionDrag
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.rememberRoomPicture
import io.github.hazymorning.zuhause.room.roomLine
import io.github.hazymorning.zuhause.room.roomName

/**
 * What the home holds of what is [typed], as it is typed: the rooms found as tiles, each opening its room, then room
 * by room the live cards of the devices and scenes found, which switch in place and open their sheets. Each is a
 * section of the page as every page has them ([parts]): it shows its first alone at first, the rest a tap away. Before
 * anything is typed a hint says what search finds; when nothing matches, it says so.
 */
internal fun LazyListScope.searchResults(typed: String, state: SearchUiState, parts: SearchParts) {
    when {
        typed.isBlank() -> item(key = HINT) { Hint() }
        state.isEmpty -> item(key = NO_MATCH) { NoMatch(typed.trim()) }
        else -> results(state, parts)
    }
}

/**
 * What the results are drawn with: the [columns] their rows share, the sections of the page ([drag]), which search
 * never arranges, and where they lead.
 */
internal class SearchParts(
    val columns: Columns,
    val drag: SectionDrag<String>,
    val onOpenRoom: (RoomId) -> Unit,
    val onSend: SendCommand,
)

private fun LazyListScope.results(state: SearchUiState, parts: SearchParts) {
    if (state.rooms.isNotEmpty()) {
        item(key = ROOMS) {
            Section(key = ROOMS, title = stringResource(R.string.search_rooms), parts = parts) {
                Rooms(rooms = state.rooms, parts = parts)
            }
        }
    }
    items(state.groups, key = ::groupKey) { group ->
        Section(key = groupKey(group), title = roomName(group.room), parts = parts) {
            Devices(cards = group.cards, parts = parts)
        }
    }
}

@Composable
private fun LazyItemScope.Section(key: String, title: String, parts: SearchParts, content: @Composable () -> Unit) {
    PageSection(
        key = key,
        heading = SectionHeading(title = title),
        drag = parts.drag,
        isEditing = false,
        onChange = {},
        content = content,
    )
}

// The rooms found as tiles two to a row, each opening its room.
@Composable
private fun Rooms(rooms: List<RoomSummary>, parts: SearchParts) {
    val byId = rooms.associateBy { it.id }
    Found(items = rooms.map { it.id }, parts = parts) { id ->
        byId[id]?.let { room ->
            RoomTile(
                name = roomName(room),
                summary = roomLine(room, withHumidity = false),
                glyph = room.glyph,
                onTap = { parts.onOpenRoom(room.id) },
                modifier = Modifier.testTag(TestTags.room(room.id.value)),
                picture = rememberRoomPicture(room),
                isActive = room.isLightOn,
            )
        }
    }
}

// The devices and scenes found in a room, two to a row, then the speakers and TVs, whose card takes the full width.
@Composable
private fun Devices(cards: List<CardUiState>, parts: SearchParts) {
    val (players, devices) = cards.partition { it.type == CardType.Media }
    val byKey = cards.associateBy { it.key }
    Found(
        items = (devices + players).map { it.key },
        parts = parts,
        isWide = { byKey[it]?.type == CardType.Media },
    ) { key ->
        byKey[key]?.let { card ->
            Card(card = card, onSend = { command, isUse -> parts.onSend(command, card.subjects, isUse) })
        }
    }
}

// What a section of the results holds, as a grid like every section's cards. Search arranges nothing, so its grid
// never names a card for edit mode.
@Composable
private fun <K : Any> Found(
    items: List<K>,
    parts: SearchParts,
    isWide: (K) -> Boolean = { false },
    item: @Composable (K) -> Unit,
) {
    SectionCards(
        form = SectionForm.Grid,
        items = items,
        columns = parts.columns,
        rowWidth = parts.columns.column,
        edit = GridEdit(isEditing = false, actions = GridActions(), label = { "" }, scroll = parts.drag.scroll),
        isWide = isWide,
    ) { key, _ -> item(key) }
}

@Composable
private fun Hint() {
    MessageState(
        glyph = Glyph.Search,
        title = stringResource(R.string.search_hint_title),
        message = stringResource(R.string.search_hint),
        modifier = Modifier.padding(vertical = Spacing.section),
    )
}

@Composable
private fun NoMatch(typed: String) {
    MessageState(
        glyph = Glyph.Search,
        title = stringResource(R.string.search_no_match_title),
        message = stringResource(R.string.search_no_match, typed),
        modifier = Modifier.padding(vertical = Spacing.section),
    )
}

// A room's id is the area's own, so it is kept apart from the fixed keys of this list.
private fun groupKey(group: SearchGroup): String = GROUP + group.room.id.value

private const val HINT = "search hint"
private const val NO_MATCH = "search no match"
private const val ROOMS = "search rooms"
private const val GROUP = "search room "
