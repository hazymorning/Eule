package io.github.hazymorning.zuhause.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.TextField
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.edit.EditActions
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.navigation.OnTitleLine
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.titleInset
import io.github.hazymorning.zuhause.design.room.RoomCard
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.EditBar
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.edit.rememberDragScroll
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.rememberRoomPicture
import io.github.hazymorning.zuhause.room.roomLight
import io.github.hazymorning.zuhause.room.roomLine
import io.github.hazymorning.zuhause.room.roomName
import io.github.hazymorning.zuhause.search.SearchUiState
import io.github.hazymorning.zuhause.search.searchResults
import kotlinx.coroutines.flow.filter
import java.time.LocalDate
import java.time.ZoneId

/**
 * Home, the owner's calm head of the house, a tab like the others: the home's name in bold with Search and Settings,
 * and under it one line that tells how the house is, its temperature and its lights, and a line with a sign while a
 * door or window stands open. A tap on these lines shows the house's status, with the weather outside. Then the rooms
 * as a carousel (or, after "All", as a grid), four favourites two to a row, whose "Show all" opens all of them
 * ([onOpenFavourites]), and the days ahead on the weather card, a tap on which opens the weather ([onOpenWeather]). The
 * head goes up with them as they scroll, as the top of the page does, and stays in its place only while search or edit
 * mode is open, whose controls it holds. A pull down past the top moves the whole page and loads the home afresh
 * ([onRefresh]). Search opens in the head itself: its field takes the place of the line and the results that of the
 * rest. In edit mode ([edit]), which Settings opens for the whole app, the head says what the screen is now with Undo
 * and Done and what to do, the tiles and the rooms move, a tap opens the sheet of any of them, and what is hidden shows
 * last under Hidden.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenRoom: (RoomId) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStatus: () -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onOpenWeather: () -> Unit = {},
    updateVersion: String? = null,
    onOpenUpdate: () -> Unit = {},
    onRoomGrid: (Boolean) -> Unit = {},
    onOpenFavourites: () -> Unit = {},
    onRefresh: (suspend () -> Unit)? = null,
    search: HomeSearch? = null,
    edit: HomeEdit = HomeEdit(),
) {
    val list = rememberLazyListState()
    val scroll = rememberDragScroll(list)
    val bar = edit.bar
    val isSearching = search?.isOpen == true && !bar.isEditing
    val keyboard = LocalSoftwareKeyboardController.current
    BackHandler(enabled = bar.isEditing, onBack = bar.onDone)
    BackHandler(enabled = isSearching) { search?.onClose?.invoke() }
    LaunchedEffect(list, isSearching) {
        if (isSearching) snapshotFlow { list.isScrollInProgress }.filter { it }.collect { keyboard?.hide() }
    }
    val actions =
        HomeActions(
            onOpenRoom = onOpenRoom,
            onOpenStatus = onOpenStatus,
            onOpenWeather = onOpenWeather,
            onOpenUpdate = onOpenUpdate,
            onRoomGrid = onRoomGrid,
            onOpenFavourites = onOpenFavourites,
            onSend = onSend,
        )
    HeaderList(
        header = {
            Head(
                state = state,
                bar = bar,
                search = search.takeIf { !bar.isEditing },
                actions = actions,
                onOpenSettings = onOpenSettings,
            )
        },
        contentPadding = contentPadding,
        modifier = modifier,
        scroll = scroll,
        isHeaderFixed = bar.isEditing || isSearching,
        onRefresh = onRefresh.takeIf { !bar.isEditing && !isSearching },
    ) {
        if (isSearching && search != null) {
            searchResults(
                typed = search.query.text.toString(),
                state = search.results,
                onOpenRoom = onOpenRoom,
                onSend = onSend,
            )
        } else {
            homeContent(state = state, actions = actions, updateVersion = updateVersion, edit = edit, scroll = scroll)
        }
    }
}

/**
 * Search on Home: what is typed ([query]), whether the field shows ([isOpen]), what it found ([results]); [onOpen]
 * and [onClose] show and hide it, and closing empties it.
 */
class HomeSearch(
    val query: TextFieldState,
    val isOpen: Boolean,
    val results: SearchUiState,
    val onOpen: () -> Unit,
    val onClose: () -> Unit,
)

// Where Home's parts lead.
private class HomeActions(
    val onOpenRoom: (RoomId) -> Unit,
    val onOpenStatus: () -> Unit,
    val onOpenWeather: () -> Unit,
    val onOpenUpdate: () -> Unit,
    val onRoomGrid: (Boolean) -> Unit,
    val onOpenFavourites: () -> Unit,
    val onSend: SendCommand,
)

private fun LazyListScope.homeContent(
    state: HomeUiState,
    actions: HomeActions,
    updateVersion: String?,
    edit: HomeEdit,
    scroll: DragScroll,
) {
    val isEditing = edit.bar.isEditing
    val cards = (state.favourites + state.removedFavourites).associateBy { it.key }
    val rooms = state.rooms.associateBy { it.id }
    if (updateVersion != null && !isEditing) {
        item(key = UPDATE) {
            Chip(
                text = stringResource(R.string.home_update, updateVersion),
                onTap = actions.onOpenUpdate,
                modifier = Modifier.padding(horizontal = Spacing.page),
            )
        }
    }
    if (state.rooms.any { !it.isHidden } || isEditing) {
        item(key = ROOMS) {
            Rooms(byId = rooms, isGrid = state.isRoomGrid, actions = actions, edit = edit, scroll = scroll)
        }
    }
    if (state.favourites.isNotEmpty() || isEditing) {
        item(key = FAVOURITES) {
            HomeFavourites(
                cards = state.favourites,
                byKey = cards,
                onSend = actions.onSend,
                onOpenAll = actions.onOpenFavourites,
                edit = edit,
                scroll = scroll,
            )
        }
    }
    val weather = state.weather
    val days = weather?.let { weatherDays(it, today = LocalDate.now(), zone = ZoneId.systemDefault()) }.orEmpty()
    if (weather != null && isForecast(days) && !isEditing) {
        item(key = WEATHER) {
            HomeWeather(
                weather = weather,
                days = days,
                isUnavailable = state.isWeatherUnavailable,
                onOpen = actions.onOpenWeather,
                modifier = Modifier.padding(horizontal = Spacing.page),
            )
        }
    }
    if (isEditing) {
        homeHidden(state = state, byKey = cards, byId = rooms, onSend = actions.onSend, edit = edit)
        item(key = RESET) {
            WideButton(
                text = stringResource(R.string.edit_reset_everything),
                onTap = edit.onReset,
                isQuiet = true,
                modifier = Modifier.padding(horizontal = Spacing.page),
            )
        }
    }
}

// The head, laid out as every tab's: the home's name with Search, Edit and Settings, and under it how the house is,
// or the search field while search is open; in edit mode what the screen is now with Undo and Done, and what to do. A
// name too long for its line beside the buttons takes a second line, the buttons staying level with the first.
@Composable
private fun Head(
    state: HomeUiState,
    bar: EditBar,
    search: HomeSearch?,
    actions: HomeActions,
    onOpenSettings: () -> Unit,
) {
    val colours = Zuhause.colours
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .background(colours.bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = Spacing.page, end = Spacing.page, top = Spacing.m, bottom = Spacing.l),
    ) {
        Crossfade(targetState = bar.isEditing, animationSpec = Motion.fade(), label = "head") { isEditing ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(
                    text = if (isEditing) stringResource(R.string.edit_heading) else state.name,
                    style = Zuhause.type.display,
                    colour = colours.textPrimary,
                    maxLines = 2,
                    modifier = Modifier.weight(1f).padding(top = titleInset()).semantics { heading() },
                )
                OnTitleLine {
                    if (isEditing) {
                        EditActions(canUndo = bar.canUndo, onUndo = bar.onUndo, onDone = bar.onDone)
                    } else {
                        HeadButtons(search = search, onOpenSettings = onOpenSettings)
                    }
                }
            }
        }
        val line =
            when {
                bar.isEditing -> HeadLine.Hint
                search?.isOpen == true -> HeadLine.Search
                else -> HeadLine.Status
            }
        AnimatedContent(
            targetState = line,
            transitionSpec = {
                fadeIn(Motion.fade()) togetherWith fadeOut(Motion.fade()) using SizeTransform { _, _ -> Motion.fold }
            },
            label = "line",
        ) { shown ->
            when (shown) {
                HeadLine.Status -> Status(state = state, actions = actions)
                HeadLine.Search ->
                    if (search != null) {
                        TextField(
                            state = search.query,
                            placeholder = stringResource(R.string.home_search_placeholder),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            isFocusedFirst = true,
                            modifier = Modifier.padding(top = Spacing.m),
                        )
                    }
                HeadLine.Hint ->
                    Text(
                        text = stringResource(R.string.edit_hint),
                        style = Zuhause.type.body,
                        colour = colours.textSecondary,
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
            }
        }
    }
}

// What the head shows under the name.
private enum class HeadLine { Status, Search, Hint }

// Search and Settings, the head's buttons outside edit mode; edit mode opens from Settings.
@Composable
private fun HeadButtons(search: HomeSearch?, onOpenSettings: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        SearchButton(search)
        RoundButton(
            glyph = Glyph.Settings,
            description = stringResource(R.string.settings_heading),
            onTap = onOpenSettings,
            tone = RoundTone.Quiet,
            size = Sizes.headerButton,
            modifier = Modifier.testTag(TestTags.HOME_SETTINGS),
        )
    }
}

@Composable
private fun SearchButton(search: HomeSearch?) {
    if (search == null) return
    val isOpen = search.isOpen
    RoundButton(
        glyph = if (isOpen) Glyph.Close else Glyph.Search,
        description = stringResource(if (isOpen) R.string.home_search_close else R.string.search_title),
        onTap = if (isOpen) search.onClose else search.onOpen,
        tone = if (isOpen) RoundTone.Inverted else RoundTone.Quiet,
        size = Sizes.headerButton,
        modifier = Modifier.testTag(TestTags.HOME_SEARCH),
    )
}

// How the house is, under its name, as a room's card tells how the room is: "20.6° · 4 lights on", and under it, in the
// primary ink with a sign, what stands open while something does: a state, not a problem, so not in red. A tap on the
// lines shows the house's status.
@Composable
private fun Status(state: HomeUiState, actions: HomeActions) {
    val summary = summary(state)
    val open = openText(doors = state.briefing.openDoors, windows = state.briefing.openWindows)
    if (summary == null && open == null) return
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs).tappable(onTap = actions.onOpenStatus),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        if (summary != null) {
            Text(text = summary, style = Zuhause.type.body, colour = Zuhause.colours.textSecondary, maxLines = 2)
        }
        if (open != null) OpenLine(open)
    }
}

// "20.6° · 4 lights on": the home's temperature, then its lights; null without either.
@Composable
private fun summary(state: HomeUiState): String? {
    val locale = LocalConfiguration.current.locales[0]
    val briefing = state.briefing
    val lights =
        when {
            !briefing.hasLights -> null
            briefing.lightsOn == 0 -> stringResource(R.string.home_lights_off)
            else -> pluralStringResource(R.plurals.home_lights_on, briefing.lightsOn, briefing.lightsOn)
        }
    val parts = listOfNotNull(insideTemperature(state.rooms)?.let { Formats.measuredTemperature(it, locale) }, lights)
    return parts.takeIf { it.isNotEmpty() }?.joinToString(Formats.SEPARATOR)
}

// "Patio door is open", with its sign.
@Composable
private fun OpenLine(text: String) {
    val colours = Zuhause.colours
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        GlyphIcon(glyph = Glyph.Warning, tint = colours.textPrimary, size = Sizes.iconSmall)
        Text(text = text, style = Zuhause.type.body, colour = colours.textPrimary, maxLines = 2)
    }
}

// The rooms that are not hidden as a carousel, or as tiles after "Overview" ([isGrid]) and in edit mode, where "New
// room" takes the heading's action.
@Composable
private fun Rooms(
    byId: Map<RoomId, RoomSummary>,
    isGrid: Boolean,
    actions: HomeActions,
    edit: HomeEdit,
    scroll: DragScroll,
) {
    val isEditing = edit.bar.isEditing
    val shown = byId.values.filter { !it.isHidden }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
        SectionHeader(
            title = stringResource(R.string.home_rooms),
            action =
            stringResource(
                when {
                    isEditing -> R.string.edit_new_room
                    isGrid -> R.string.home_fewer_rooms
                    else -> R.string.home_overview
                },
            ),
            onAction = if (isEditing) edit.onNewRoom else { -> actions.onRoomGrid(!isGrid) },
            isActionMuted = !isEditing,
            modifier = Modifier.padding(horizontal = Spacing.page),
        )
        Crossfade(targetState = isGrid || isEditing, animationSpec = Motion.fade(), label = "rooms") { isTiles ->
            if (isTiles) {
                RoomGrid(
                    rooms = shown,
                    byId = byId,
                    onOpenRoom = actions.onOpenRoom,
                    onSend = actions.onSend,
                    edit = edit,
                    scroll = scroll,
                )
            } else {
                Carousel(rooms = shown, onOpenRoom = actions.onOpenRoom, onSend = actions.onSend)
            }
        }
    }
}

// The room cards side by side on the page's line, each 260 dp wide so the next one shows; a fling settles a card on
// the line.
@Composable
private fun Carousel(rooms: List<RoomSummary>, onOpenRoom: (RoomId) -> Unit, onSend: SendCommand) {
    val state = rememberLazyListState()
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = Spacing.page),
        horizontalArrangement = Arrangement.spacedBy(Spacing.grid),
        flingBehavior = rememberSnapFlingBehavior(lazyListState = state, snapPosition = SnapPosition.Start),
    ) {
        items(rooms, key = { it.id.value }) { room ->
            RoomCard(
                name = roomName(room),
                summary = roomLine(room, withHumidity = false),
                onTap = { onOpenRoom(room.id) },
                modifier = Modifier.size(Sizes.roomCardWidth, Sizes.roomCardHeight).testTag(TestTags.room(room.id.value)),
                picture = rememberRoomPicture(room),
                light = roomLight(room, onSend),
            )
        }
    }
}

private const val FAVOURITES = "favourites"
private const val ROOMS = "rooms"
private const val RESET = "reset"
private const val UPDATE = "update"
private const val WEATHER = "weather"
