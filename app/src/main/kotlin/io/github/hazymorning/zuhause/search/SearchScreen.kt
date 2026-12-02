package io.github.hazymorning.zuhause.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.DeviceCards
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.BarOverlay
import io.github.hazymorning.zuhause.design.navigation.SearchBar
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.room.RoomTile
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.rememberRoomPicture
import io.github.hazymorning.zuhause.room.roomLight
import io.github.hazymorning.zuhause.room.roomLine
import io.github.hazymorning.zuhause.room.roomName
import kotlinx.coroutines.flow.filter

/**
 * Search, full screen over Home: the search bar, with the keyboard up as it opens, then what the home holds of what is
 * typed, as it is typed. A room found opens ([onOpenRoom]); a device or scene found is its live card, which switches
 * in place and opens its sheet. Scrolling the results puts the keyboard away.
 */
@Composable
fun SearchScreen(
    query: TextFieldState,
    state: SearchUiState,
    onBack: () -> Unit,
    onOpenRoom: (RoomId) -> Unit,
    onSend: SendCommand,
    modifier: Modifier = Modifier,
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val list = rememberLazyListState()
    // Only as it opens: back from a room it found, the results stay without the keyboard.
    var hasOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(focus) {
        if (!hasOpened) focus.requestFocus()
        hasOpened = true
    }
    LaunchedEffect(list) { snapshotFlow { list.isScrollInProgress }.filter { it }.collect { keyboard?.hide() } }
    val title = stringResource(R.string.search_title)
    val bottom =
        WindowInsets.ime
            .union(WindowInsets.navigationBars)
            .asPaddingValues()
            .calculateBottomPadding()
    BarOverlay(
        bar = {
            SearchBar(
                state = query,
                placeholder = stringResource(R.string.search_placeholder),
                onBack = onBack,
                focus = focus,
                onSearch = { keyboard?.hide() },
            )
        },
        modifier = modifier.fillMaxSize().background(Zuhause.colours.canvas).semantics { paneTitle = title },
    ) { padding ->
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            contentPadding =
            PaddingValues(
                top = padding.calculateTopPadding() + Spacing.section,
                bottom = bottom + Spacing.section,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
        ) {
            val typed = query.text.toString().trim()
            when {
                typed.isEmpty() -> item(key = HINT) { Hint() }
                state.isEmpty -> item(key = NO_MATCH) { NoMatch(typed) }
                else -> results(state, onOpenRoom = onOpenRoom, onSend = onSend)
            }
        }
    }
}

private fun LazyListScope.results(state: SearchUiState, onOpenRoom: (RoomId) -> Unit, onSend: SendCommand) {
    if (state.rooms.isNotEmpty()) {
        item(key = ROOMS) { Rooms(rooms = state.rooms, onOpenRoom = onOpenRoom, onSend = onSend) }
    }
    items(state.groups, key = { it.room.id.value }) { group ->
        Section(title = roomName(group.room)) { DeviceCards(cards = group.cards, onSend = onSend) }
    }
    if (state.more > 0) {
        item(key = MORE) {
            Text(
                text = pluralStringResource(id = R.plurals.search_more, count = state.more, state.more),
                style = Zuhause.type.label,
                colour = Zuhause.colours.inkMuted,
                modifier = Modifier.padding(horizontal = Spacing.page),
            )
        }
    }
}

// The rooms found as tiles two to a row, each opening its room.
@Composable
private fun Rooms(rooms: List<RoomSummary>, onOpenRoom: (RoomId) -> Unit, onSend: SendCommand) {
    Section(title = stringResource(R.string.search_rooms)) {
        CardGrid(count = rooms.size) { index, modifier ->
            val room = rooms[index]
            RoomTile(
                name = roomName(room),
                summary = roomLine(room, withHumidity = false),
                tone = room.tone,
                onTap = { onOpenRoom(room.id) },
                modifier = modifier.testTag(TestTags.room(room.id.value)),
                picture = rememberRoomPicture(room),
                light = roomLight(room, onSend),
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionHeader),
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
    )
}

@Composable
private fun NoMatch(typed: String) {
    MessageState(
        glyph = Glyph.Search,
        title = stringResource(R.string.search_no_match_title),
        message = stringResource(R.string.search_no_match, typed),
    )
}

private const val HINT = "hint"
private const val NO_MATCH = "no match"
private const val ROOMS = "rooms"
private const val MORE = "more"
