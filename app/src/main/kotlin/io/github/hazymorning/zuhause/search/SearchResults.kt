package io.github.hazymorning.zuhause.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.DeviceCards
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.room.RoomTile
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.rememberRoomPicture
import io.github.hazymorning.zuhause.room.roomLine
import io.github.hazymorning.zuhause.room.roomName

/**
 * What the home holds of what is [typed], as it is typed: the rooms found as tiles, each opening its room, then room
 * by room the live cards of the devices and scenes found, which switch in place and open their sheets. Before anything
 * is typed a hint says what search finds; when nothing matches, it says so.
 */
fun LazyListScope.searchResults(
    typed: String,
    state: SearchUiState,
    onOpenRoom: (RoomId) -> Unit,
    onSend: SendCommand,
) {
    when {
        typed.isBlank() -> item(key = HINT) { Hint() }
        state.isEmpty -> item(key = NO_MATCH) { NoMatch(typed.trim()) }
        else -> results(state, onOpenRoom, onSend)
    }
}

private fun LazyListScope.results(state: SearchUiState, onOpenRoom: (RoomId) -> Unit, onSend: SendCommand) {
    if (state.rooms.isNotEmpty()) {
        item(key = ROOMS) {
            Section(title = stringResource(R.string.search_rooms)) { Rooms(rooms = state.rooms, onOpenRoom = onOpenRoom) }
        }
    }
    // A room's id is the area's own, so it is kept apart from the fixed keys of this list.
    items(state.groups, key = { "$GROUP${it.room.id.value}" }) { group ->
        Section(title = roomName(group.room)) { DeviceCards(cards = group.cards, onSend = onSend) }
    }
    if (state.more > 0) {
        item(key = MORE) {
            Text(
                text = pluralStringResource(id = R.plurals.search_more, count = state.more, state.more),
                style = Zuhause.type.label,
                colour = Zuhause.colours.inkSecondary,
                modifier = Modifier.padding(horizontal = Spacing.page),
            )
        }
    }
}

// The rooms found as tiles two to a row, each opening its room.
@Composable
private fun Rooms(rooms: List<RoomSummary>, onOpenRoom: (RoomId) -> Unit) {
    CardGrid(count = rooms.size) { index, modifier ->
        val room = rooms[index]
        RoomTile(
            name = roomName(room),
            summary = roomLine(room, withHumidity = false),
            tone = room.tone,
            onTap = { onOpenRoom(room.id) },
            modifier = modifier.testTag(TestTags.room(room.id.value)),
            picture = rememberRoomPicture(room),
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle),
    ) {
        SectionHeader(title = title)
        content()
    }
}

@Composable
private fun Hint() {
    MessageState(
        glyph = Glyph.Search,
        title = stringResource(R.string.search_hint_title),
        message = stringResource(R.string.search_hint),
        modifier = Modifier.padding(vertical = Spacing.xxxl),
    )
}

@Composable
private fun NoMatch(typed: String) {
    MessageState(
        glyph = Glyph.Search,
        title = stringResource(R.string.search_no_match_title),
        message = stringResource(R.string.search_no_match, typed),
        modifier = Modifier.padding(vertical = Spacing.xxxl),
    )
}

private const val HINT = "search hint"
private const val NO_MATCH = "search no match"
private const val ROOMS = "search rooms"
private const val GROUP = "search room "
private const val MORE = "search more"
