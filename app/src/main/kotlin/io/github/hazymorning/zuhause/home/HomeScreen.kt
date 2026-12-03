package io.github.hazymorning.zuhause.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.ScrollsToTop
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
import io.github.hazymorning.zuhause.design.navigation.BarOverlay
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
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
import io.github.hazymorning.zuhause.edit.dragScrollArea
import io.github.hazymorning.zuhause.edit.longPressToEdit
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

/**
 * Home, the owner's calm head of the house: the home's name in bold with Search and Settings, then one open band with
 * the weather outside and the lights and warmth inside, the rooms as a carousel (or, after "All", as a grid) and the
 * favourites two to a row. What stands open shows in the band, in amber, only while it does. The head stays opaque
 * over what scrolls under it. Search opens in the head itself: its field slides in under the name and the results
 * take the place of the rest. A long press opens edit mode ([edit]): the head says what the screen is now with Undo
 * and Done, the tiles and rooms move, and their badges take them out of Home, which then lists them under Removed.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenRoom: (RoomId) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenStatus: () -> Unit,
    onOpenLights: () -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    updateVersion: String? = null,
    onOpenUpdate: () -> Unit = {},
    onRoomGrid: (Boolean) -> Unit = {},
    search: HomeSearch? = null,
    edit: HomeEdit = HomeEdit(),
) {
    val list = rememberLazyListState()
    ScrollsToTop(list)
    val scroll = rememberDragScroll(list)
    val bar = edit.bar
    val isSearching = search?.isOpen == true && !bar.isEditing
    val keyboard = LocalSoftwareKeyboardController.current
    BackHandler(enabled = bar.isEditing, onBack = bar.onDone)
    BackHandler(enabled = isSearching) { search?.onClose?.invoke() }
    LaunchedEffect(list, isSearching) {
        if (isSearching) snapshotFlow { list.isScrollInProgress }.filter { it }.collect { keyboard?.hide() }
    }
    BarOverlay(
        bar = {
            Head(
                name = state.name,
                bar = bar,
                search = search.takeIf { !bar.isEditing },
                onOpenSettings = onOpenSettings,
            )
        },
        modifier = modifier.fillMaxSize().background(Zuhause.colours.canvas).longPressToEdit(bar.isEditing, bar.onEdit),
    ) { head ->
        val padding =
            PaddingValues(
                top = head.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding() + Spacing.section,
            )
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize().dragScrollArea(scroll, padding),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
        ) {
            if (isSearching && search != null) {
                searchResults(
                    typed = search.query.text.toString(),
                    state = search.results,
                    onOpenRoom = onOpenRoom,
                    onSend = onSend,
                )
            } else {
                homeContent(
                    state = state,
                    actions =
                    HomeActions(
                        onOpenRoom = onOpenRoom,
                        onOpenWeather = onOpenWeather,
                        onOpenStatus = onOpenStatus,
                        onOpenLights = onOpenLights,
                        onOpenUpdate = onOpenUpdate,
                        onRoomGrid = onRoomGrid,
                        onSend = onSend,
                    ),
                    updateVersion = updateVersion,
                    edit = edit,
                    scroll = scroll,
                )
            }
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
    val onOpenWeather: () -> Unit,
    val onOpenStatus: () -> Unit,
    val onOpenLights: () -> Unit,
    val onOpenUpdate: () -> Unit,
    val onRoomGrid: (Boolean) -> Unit,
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
    if (!isEditing) {
        item(key = BAND) { Band(state = state, actions = actions, updateVersion = updateVersion) }
    }
    if (state.rooms.any { !it.isHidden } || isEditing) {
        item(key = ROOMS) {
            Rooms(byId = rooms, isGrid = state.isRoomGrid, actions = actions, edit = edit, scroll = scroll)
        }
    }
    if (state.favourites.isNotEmpty() || isEditing) {
        item(key = FAVOURITES) {
            HomeFavourites(cards = state.favourites, byKey = cards, onSend = actions.onSend, edit = edit, scroll = scroll)
        }
    }
    if (isEditing) {
        homeRemoved(state = state, byKey = cards, byId = rooms, onSend = actions.onSend, edit = edit)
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

// The head: the home's name with Search and Settings, the search field under it while search is open; in edit mode
// what the screen is now with Undo and Done.
@Composable
private fun Head(name: String, bar: EditBar, search: HomeSearch?, onOpenSettings: () -> Unit) {
    val colours = Zuhause.colours
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .background(colours.canvas)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = Spacing.page, end = Spacing.page, top = Spacing.m + Spacing.xxs, bottom = Spacing.m),
    ) {
        Crossfade(targetState = bar.isEditing, animationSpec = Motion.fade(), label = "head") { isEditing ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Text(
                    text = if (isEditing) stringResource(R.string.edit_heading) else name,
                    style = Zuhause.type.display,
                    colour = colours.ink,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                if (isEditing) {
                    EditActions(canUndo = bar.canUndo, onUndo = bar.onUndo, onDone = bar.onDone)
                } else {
                    SearchButton(search)
                    RoundButton(
                        glyph = Glyph.Settings,
                        description = stringResource(R.string.settings_heading),
                        onTap = onOpenSettings,
                        tone = RoundTone.Quiet,
                        size = Sizes.button,
                        modifier = Modifier.testTag(TestTags.HOME_SETTINGS),
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = search?.isOpen == true,
            enter = expandVertically(Motion.fold) + fadeIn(Motion.fade()),
            exit = shrinkVertically(Motion.fold) + fadeOut(Motion.fade()),
        ) {
            if (search != null) {
                TextField(
                    state = search.query,
                    placeholder = stringResource(R.string.home_search_placeholder),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    isFocusedFirst = true,
                    modifier = Modifier.padding(top = Spacing.m),
                )
            }
        }
        if (bar.isEditing) {
            Text(
                text = stringResource(R.string.edit_hint),
                style = Zuhause.type.body,
                colour = colours.inkSecondary,
                modifier = Modifier.padding(top = Spacing.s),
            )
        }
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
        size = Sizes.button,
        modifier = Modifier.testTag(TestTags.HOME_SEARCH),
    )
}

// One open band instead of boxes: the weather outside at the start, the lights and the warmth inside at the end, a
// line of amber under them while a door or window stands open, then a hairline.
@Composable
private fun Band(state: HomeUiState, actions: HomeActions, updateVersion: String?) {
    val colours = Zuhause.colours
    val locale = LocalConfiguration.current.locales[0]
    val briefing = state.briefing
    Column(modifier = Modifier.padding(horizontal = Spacing.page).testTag(TestTags.HOME_WEATHER)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
            val weather = state.weather
            if (weather != null) {
                Column(modifier = Modifier.weight(1f).tappable(onTap = actions.onOpenWeather)) {
                    Text(
                        text = weather.temperature?.let { Formats.measuredTemperature(it, locale) } ?: Formats.UNKNOWN_NUMBER,
                        style = Zuhause.type.temperature,
                        colour = colours.ink,
                        maxLines = 1,
                    )
                    Text(
                        text = weatherLine(weather),
                        style = Zuhause.type.body,
                        colour = colours.inkSecondary,
                        maxLines = 1,
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
                }
            }
            Column(
                modifier = if (weather == null) Modifier.weight(1f) else Modifier,
                horizontalAlignment = if (weather == null) Alignment.Start else Alignment.End,
            ) {
                if (briefing.hasLights) {
                    Text(
                        text =
                        if (briefing.lightsOn == 0) {
                            stringResource(R.string.home_lights_off)
                        } else {
                            pluralStringResource(R.plurals.home_lights_on, briefing.lightsOn, briefing.lightsOn)
                        },
                        style = Zuhause.type.rowStrong,
                        colour = colours.ink,
                        maxLines = 1,
                        modifier = Modifier.tappable(onTap = actions.onOpenLights),
                    )
                }
                insideTemperature(state.rooms)?.let { inside ->
                    Text(
                        text = stringResource(R.string.home_inside, Formats.measuredTemperature(inside, locale)),
                        style = Zuhause.type.body,
                        colour = colours.inkSecondary,
                        maxLines = 1,
                        align = TextAlign.End,
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
                }
            }
        }
        OpenLine(briefing = briefing, onOpen = actions.onOpenStatus)
        if (updateVersion != null) {
            Chip(
                text = stringResource(R.string.home_update, updateVersion),
                onTap = actions.onOpenUpdate,
                modifier = Modifier.padding(top = Spacing.m),
            )
        }
        Box(Modifier.padding(top = Spacing.xl).fillMaxWidth().height(Sizes.hairline).background(colours.hairline))
    }
}

// "Patio door is open", in amber with its sign, only while something stands open; a tap shows what.
@Composable
private fun OpenLine(briefing: Briefing, onOpen: () -> Unit) {
    val open = openText(doors = briefing.openDoors, windows = briefing.openWindows) ?: return
    val colours = Zuhause.colours
    Row(
        modifier = Modifier.padding(top = Spacing.m).tappable(onTap = onOpen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        GlyphIcon(glyph = Glyph.Warning, tint = colours.warning, size = Sizes.iconMark)
        Text(text = open, style = Zuhause.type.body, colour = colours.warning, maxLines = 2)
    }
}

// "Fog · −2° / 0°": the condition, then the day's low and high.
@Composable
private fun weatherLine(weather: WeatherUiState): String {
    val locale = LocalConfiguration.current.locales[0]
    val condition =
        if (weather.isUnavailable) {
            stringResource(R.string.connection_unreachable)
        } else {
            weatherText(weather.condition)?.let { stringResource(it) }
        }
    val range =
        if (weather.low != null && weather.high != null) {
            "${Formats.weatherTemperature(weather.low, locale)} / ${Formats.weatherTemperature(weather.high, locale)}"
        } else {
            null
        }
    return listOfNotNull(condition, range).joinToString(Formats.SEPARATOR).ifEmpty { Formats.UNKNOWN_NUMBER }
}

// The rooms that are not hidden as a carousel, or as tiles after "All" ([isGrid]) and in edit mode, where "New room"
// takes the heading's action.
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
                    else -> R.string.home_all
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
                tone = room.tone,
                onTap = { onOpenRoom(room.id) },
                modifier = Modifier.size(Sizes.roomCardWidth, Sizes.roomCardHeight).testTag(TestTags.room(room.id.value)),
                picture = rememberRoomPicture(room),
                light = roomLight(room, onSend),
            )
        }
    }
}

private const val BAND = "band"
private const val FAVOURITES = "favourites"
private const val ROOMS = "rooms"
private const val RESET = "reset"
