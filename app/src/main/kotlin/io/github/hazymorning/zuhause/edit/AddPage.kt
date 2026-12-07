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
import io.github.hazymorning.zuhause.AppState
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
import io.github.hazymorning.zuhause.design.sheet.Field
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.GroupTopic
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.room.title
import io.github.hazymorning.zuhause.setTabs
import io.github.hazymorning.zuhause.sheet.AddPlace
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets
import io.github.hazymorning.zuhause.tabs

/**
 * The list behind edit mode's Add for the page [key] names, or behind a section's Choose tiles for that section: all
 * that can stand there, each in a row that is ticked while it does; a tap puts it there or takes it off, one after the
 * other without leaving the list, each at once. What was taken off last leads, so that it is brought back in one tap.
 * The lists that grow long are searched by name and room. A page's list holds its sections too, ticked while the page
 * shows them, which end with the way to a new one, as Home's rooms end with the way to a new room; the menu's shows
 * each tab's glyph, a tap on which opens the glyphs it can wear, and says how many of its places are taken.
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
    val section = (place as? AddPlace.Of)?.section
    return EditPage(
        title =
        stringResource(
            when {
                isMenu -> R.string.edit_tabs
                section == Section.Rooms -> R.string.edit_choose_rooms
                section != null -> R.string.edit_choose_cards
                else -> DesignR.string.edit_add
            },
        ),
        subtitle =
        when {
            isMenu -> stringResource(R.string.edit_tabs_taken, appState.tabs.size, MOST_TABS)
            section != null -> sectionNameOf(appState, section)
            else -> pageName(place) { room -> appState.nameOf(room) ?: more }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
            if (state.isSearched) {
                // A room takes anything of the home, which the search then finds.
                val search = if (place is AddPlace.Room) R.string.edit_search_home else R.string.edit_search
                TextField(
                    state = query,
                    placeholder = stringResource(search),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                )
            }
            val isFresh = typed.isEmpty()
            val newRoom = { sheets.open(SheetKey.NewRoom) }
            val room = (place as? AddPlace.Room)?.room
            state.groups.forEach { group ->
                Group(
                    group = group,
                    onToggle = { row, isOn -> app.setOnPage(place, row.item, isOn) },
                    onGlyph = { tab -> sheets.open(SheetKey.TabGlyph(tab.key)) },
                    onNewRoom = newRoom.takeIf { isFresh && (place == AddPlace.Home || section == Section.Rooms) },
                    onNewSection = { sheets.open(SheetKey.NewSection(room)) }.takeIf { isFresh },
                )
            }
            if (state.groups.isEmpty() && typed.isNotEmpty()) Hint(stringResource(R.string.edit_no_match, typed))
        }
    }
}

// A group under its heading: its rows on one block, and under it how many more a search found. Home's rooms end with
// the way to a new room ([onNewRoom]), and a page's sections with the way to a new section ([onNewSection]).
@Composable
private fun Group(
    group: AddGroup,
    onToggle: (AddRow, Boolean) -> Unit,
    onGlyph: (ShownTab) -> Unit,
    onNewRoom: (() -> Unit)?,
    onNewSection: (() -> Unit)?,
) {
    val new =
        when (group.heading) {
            AddHeading.Rooms -> onNewRoom?.let { R.string.edit_new_room to it }
            AddHeading.Sections -> onNewSection?.let { R.string.edit_new_section to it }
            else -> null
        }
    val rows =
        buildList<@Composable () -> Unit> {
            group.rows.forEach { row -> add { Row(row = row, onToggle = { onToggle(row, it) }, onGlyph = onGlyph) } }
            if (new != null) {
                add {
                    ListRow(
                        title = stringResource(new.first),
                        onTap = new.second,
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
    val section = (row.item as? AddItem.Part)?.section
    SwitchBar(
        label =
        tab?.let { tabName(it) }
            ?: row.name
            ?: section?.let { stringResource(automaticName(it, row.topic)) }.orEmpty(),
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
        is AddHeading.Part -> heading.name ?: stringResource((heading.topic ?: GroupTopic.Other).title)
        AddHeading.Sections -> stringResource(R.string.edit_sections)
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
        is AddPlace.Of -> stringResource(R.string.edit_section)
    }

// The name of [section] as its heading says it.
@Composable
private fun sectionNameOf(state: AppState, section: Section): String {
    val shown = sectionEditUiState(state, section)
    return shown?.name ?: shown?.automatic ?: stringResource(automaticName(section, shown?.topic))
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = Zuhause.type.label, colour = Zuhause.colours.textSecondary)
}

/**
 * Puts what [item] stands for on the page [place], or takes it off there alone, as one edit step: a room on Home, a
 * section on Home or a room's page, a card among the favourites, in a section of the user's own, on its room's page,
 * in one section of it, or in Lights, a player in Music or on the remote, a source on the remote, a tab in the menu.
 * A card ticked on the page of another room than its own moves there, and a control without a card gets one where it
 * is ticked.
 */
internal fun App.setOnPage(place: AddPlace, item: AddItem, isOn: Boolean) {
    when (item) {
        is AddItem.Room -> setOnHome(item.room, isOn)
        is AddItem.Part -> setPartOnPage(place, item.section, isOn)
        is AddItem.Card -> setCardOnPage(place, item, isOn)
        is AddItem.Control -> if (isOn) addControl(place, item.control)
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

// A section of a room's page with the cards taken off with it, or one of Home's.
private fun App.setPartOnPage(place: AddPlace, section: Section, isOn: Boolean) {
    val room = (place as? AddPlace.Room)?.room
    when {
        section is Section.Group && room != null -> {
            if (isOn) restoreSection(room, section.group) else removeSection(room, section.group)
        }

        section !is Section.Group -> {
            setOnHome(section, isOn)
        }
    }
}

// A control without a card gets one where it is ticked: in a room's section, on a room's page, or among the
// favourites.
private fun App.addControl(place: AddPlace, control: ControlId) {
    when (place) {
        is AddPlace.Room -> addCard(control, place.room)
        is AddPlace.Of -> {
            val group = (place.section as? Section.Group)?.group
            val room = state.value.layout?.rooms?.find { room -> room.groups.any { it.id == group } }?.id
            if (room != null) addCard(control, room, group)
        }

        AddPlace.Home, AddPlace.Favourites -> addCard(control, room = null)
        AddPlace.Lights, AddPlace.Music, AddPlace.Remote, AddPlace.Menu -> Unit
    }
}

private fun App.setCardOnPage(place: AddPlace, item: AddItem.Card, isOn: Boolean) {
    val card = state.value.layout?.run { statusCards.find { it.key == item.card } } ?: return
    when (place) {
        AddPlace.Home, AddPlace.Favourites -> setFavourite(card.key, isOn)
        is AddPlace.Of -> {
            when (val section = place.section) {
                is Section.Group -> {
                    if (isOn) moveCard(card.key, section.group, before = null) else setOnRoomPage(card.key, false)
                }

                is Section.Own -> setInSection(section.id, card.key, isOn)
                Section.Favourites -> setFavourite(card.key, isOn)
                Section.Rooms, Section.Weather, is Section.InRoom -> Unit
            }
        }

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
