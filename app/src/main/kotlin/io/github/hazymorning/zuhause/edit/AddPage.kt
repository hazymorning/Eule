package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.R as DesignR
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.SwitchBar
import io.github.hazymorning.zuhause.design.control.TextField
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.navigation.MOST_TABS
import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.added
import io.github.hazymorning.zuhause.design.navigation.removed
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.room.title
import io.github.hazymorning.zuhause.setTabs
import io.github.hazymorning.zuhause.sheet.AddPlace
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets
import io.github.hazymorning.zuhause.tabs

/**
 * The list behind edit mode's Add for the page [key] names: all that can stand on the page, each in a row that is
 * ticked while it does; a tap puts it there or takes it off, one after the other without leaving the list, each at
 * once. What was taken off last leads, so that it is brought back in one tap. The lists that grow long are searched
 * by name and room. Home's list ends its rooms with the way to a new one; the menu's shows each tab's glyph, a tap on
 * which opens the glyphs it can wear, and says how many of its places are taken.
 */
@Composable
internal fun addPage(app: App, sheets: Sheets, key: SheetKey.Add): EditPage {
    val place = key.place
    val appState by app.state.collectAsStateWithLifecycle()
    val query = rememberTextFieldState()
    val typed = query.text.toString().trim()
    val more = stringResource(R.string.room_more_name)
    val state = remember(appState, place, typed, more) { addUiState(appState, place, typed, more) }
    val isMenu = place == AddPlace.Menu
    return EditPage(
        title = stringResource(if (isMenu) R.string.edit_tabs else DesignR.string.edit_add),
        subtitle =
        if (isMenu) {
            stringResource(R.string.edit_tabs_taken, appState.tabs.size, MOST_TABS)
        } else {
            pageName(place) { room -> appState.nameOf(room) ?: more }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
            if (state.isSearched) {
                // A room takes anything of the home, which the search then finds.
                val search = if (place is AddPlace.Room) R.string.edit_search_home else R.string.edit_search
                TextField(
                    state = query,
                    placeholder = stringResource(search),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                )
            }
            state.groups.forEach { group ->
                Group(
                    group = group,
                    onToggle = { row, isOn -> app.setOnPage(place, row.item, isOn) },
                    onGlyph = { tab -> sheets.open(SheetKey.TabGlyph(tab.key)) },
                    onNewRoom = { sheets.open(SheetKey.NewRoom) }.takeIf { place == AddPlace.Home && typed.isEmpty() },
                )
            }
            if (state.groups.isEmpty() && typed.isNotEmpty()) Hint(stringResource(R.string.edit_no_match, typed))
        }
    }
}

// A group under its heading: its rows on one block, and under it how many more a search found.
@Composable
private fun Group(
    group: AddGroup,
    onToggle: (AddRow, Boolean) -> Unit,
    onGlyph: (ShownTab) -> Unit,
    onNewRoom: (() -> Unit)?,
) {
    val rows =
        buildList<@Composable () -> Unit> {
            group.rows.forEach { row -> add { Row(row = row, onToggle = { onToggle(row, it) }, onGlyph = onGlyph) } }
            if (onNewRoom != null && group.heading == AddHeading.Rooms) {
                add {
                    ListRow(
                        title = stringResource(R.string.edit_new_room),
                        onTap = onNewRoom,
                        isPlain = true,
                        action = { Plus() },
                    )
                }
            }
        }
    Field(headingOf(group.heading)) {
        SettingsGroup(rows = rows)
        if (group.more > 0) Hint(pluralStringResource(id = R.plurals.edit_more_matches, count = group.more, group.more))
    }
}

// A row, ticked while what it stands for is on the page. A tab that the menu has leads with its glyph, a tap on which
// opens the glyphs it can wear.
@Composable
private fun Row(row: AddRow, onToggle: (Boolean) -> Unit, onGlyph: (ShownTab) -> Unit) {
    val tab = (row.item as? AddItem.Tab)?.tab
    SwitchBar(
        label = tab?.let { tabName(it) } ?: row.name,
        isOn = row.isOn,
        onToggle = onToggle,
        detail = row.detail,
        isEnabled = row.isEnabled,
        lead =
        tab?.let { shown ->
            {
                if (row.isOn) {
                    RoundButton(
                        glyph = shown.glyph,
                        description = stringResource(R.string.edit_glyph),
                        onTap = { onGlyph(shown) },
                        tone = RoundTone.Quiet,
                    )
                } else {
                    Box(Modifier.size(Sizes.action), contentAlignment = Alignment.Center) {
                        val tint = Zuhause.colours.textSecondary
                        GlyphIcon(glyph = shown.glyph, tint = tint, size = Sizes.iconNavigation)
                    }
                }
            }
        },
    )
}

// The plus at the end of the row that makes something new, where a row's tick stands.
@Composable
private fun Plus() {
    Box(Modifier.size(Sizes.switchMark), contentAlignment = Alignment.Center) {
        GlyphIcon(glyph = Glyph.Plus, tint = Zuhause.colours.textSecondary, size = Sizes.iconSmall)
    }
}

@Composable
private fun headingOf(heading: AddHeading): String =
    when (heading) {
        AddHeading.Recent -> stringResource(R.string.edit_recent)
        AddHeading.Rooms -> stringResource(R.string.home_rooms)
        is AddHeading.Named -> heading.name
        is AddHeading.Kind -> stringResource(heading.kind.title)
        AddHeading.Matches -> stringResource(R.string.edit_matches)
        AddHeading.Speakers -> stringResource(R.string.edit_music_speakers)
        AddHeading.Tvs -> stringResource(R.string.edit_remote_tvs)
        is AddHeading.Sources -> {
            val tv = heading.tv
            if (tv == null) {
                stringResource(R.string.remote_sources)
            } else {
                stringResource(R.string.edit_remote_sources_of, tv)
            }
        }

        AddHeading.Pages -> stringResource(R.string.edit_tabs_pages)
    }

// The name of the page a list fills, as its tab or its room is named.
@Composable
private fun pageName(place: AddPlace, roomName: (RoomId) -> String): String =
    when (place) {
        AddPlace.Home -> tabName(Tab.Home)
        AddPlace.Favourites -> tabName(Tab.Favourites)
        is AddPlace.Room -> roomName(place.room)
        AddPlace.Lights -> tabName(Tab.Lights)
        AddPlace.Music -> tabName(Tab.Music)
        AddPlace.Remote -> tabName(Tab.Remote)
        AddPlace.Menu -> stringResource(R.string.edit_tabs)
    }

@Composable
private fun Hint(text: String) {
    Text(text = text, style = Zuhause.type.label, colour = Zuhause.colours.textSecondary)
}

/**
 * Puts what [item] stands for on the page [place], or takes it off there alone, as one edit step: a room on Home, a
 * card among the favourites, on its room's page or in Lights, a player in Music or on the remote, a source on the
 * remote, a tab in the menu. A card ticked on the page of another room than its own moves there, and a control
 * without a card gets one where it is ticked.
 */
internal fun App.setOnPage(place: AddPlace, item: AddItem, isOn: Boolean) {
    when (item) {
        is AddItem.Room -> setOnHome(item.room, isOn)
        is AddItem.Card -> setCardOnPage(place, item, isOn)
        is AddItem.Control -> if (isOn) addCard(item.control, (place as? AddPlace.Room)?.room)
        is AddItem.Player -> {
            val view = if (place == AddPlace.Remote) Container.Remote else Container.Music
            setShownIn(view, LayoutKey.Player(item.control), isOn)
        }

        is AddItem.Source -> setShownIn(Container.Remote, LayoutKey.Source(item.tv, item.name), isOn)
        is AddItem.Tab -> {
            val tabs = state.value.tabs
            setTabs(if (isOn) tabs.added(item.tab) else tabs.removed(item.tab.key))
        }
    }
}

private fun App.setCardOnPage(place: AddPlace, item: AddItem.Card, isOn: Boolean) {
    val card = state.value.layout?.run { statusCards.find { it.key == item.card } } ?: return
    when (place) {
        AddPlace.Home, AddPlace.Favourites -> setFavourite(card.key, isOn)
        AddPlace.Lights -> setShownIn(Container.Lights, LayoutKey.Card(card.key), isOn)
        is AddPlace.Room -> {
            when {
                card.room == place.room -> setOnRoomPage(card.key, isOn)
                isOn -> addCard(card.mainControl, place.room)
            }
        }

        AddPlace.Music, AddPlace.Remote, AddPlace.Menu -> Unit
    }
}
