package io.github.hazymorning.zuhause.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.ScrollsToTop
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.edit.EditActions
import io.github.hazymorning.zuhause.design.edit.EditHeader
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.StatusBarScrim
import io.github.hazymorning.zuhause.design.room.RoomCard
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.weather.WeatherCard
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

/**
 * Home: the greeting with the settings button and the briefing, today's weather, the favourites and the rooms, as a
 * carousel or, after "All rooms" ([onRoomGrid]), as a grid. [updateVersion] names a ready update that needs the user.
 * A long press opens edit mode ([edit]): the greeting gives way to Undo and Done, the cards and rooms move, a tap
 * changes them, and their badges take them out of Home, which then lists them under Removed. Search opens from the
 * button beside Settings ([onOpenSearch]).
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenRoom: (RoomId) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenStatus: () -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    updateVersion: String? = null,
    onOpenUpdate: () -> Unit = {},
    onRoomGrid: (Boolean) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    edit: HomeEdit = HomeEdit(),
) {
    val list = rememberLazyListState()
    ScrollsToTop(list)
    val scroll = rememberDragScroll(list)
    val bar = edit.bar
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val padding =
        PaddingValues(top = top + Spacing.section, bottom = contentPadding.calculateBottomPadding() + Spacing.section)
    val hasFavourites = state.favourites.isNotEmpty() || bar.isEditing
    val hasRooms = state.rooms.any { !it.isHidden } || bar.isEditing
    val cards = (state.favourites + state.removedFavourites).associateBy { it.key }
    val rooms = state.rooms.associateBy { it.id }
    val head =
        Head(
            updateVersion = updateVersion,
            onOpenSettings = onOpenSettings,
            onOpenStatus = onOpenStatus,
            onOpenUpdate = onOpenUpdate,
            onOpenSearch = onOpenSearch,
        )
    BackHandler(enabled = bar.isEditing, onBack = bar.onDone)
    Box(modifier.fillMaxSize().background(Zuhause.colours.canvas).longPressToEdit(bar.isEditing, bar.onEdit)) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize().dragScrollArea(scroll, padding),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
        ) {
            item(key = GREETING) { HomeHead(briefing = state.briefing, bar = bar, head = head) }
            state.weather?.let { weather ->
                item(key = WEATHER) { Weather(weather = weather, onOpen = onOpenWeather, isEditing = bar.isEditing) }
            }
            if (hasFavourites) {
                item(key = FAVOURITES) {
                    HomeFavourites(
                        cards = state.favourites,
                        byKey = cards,
                        onSend = onSend,
                        edit = edit,
                        scroll = scroll,
                    )
                }
            }
            if (hasRooms) {
                item(key = ROOMS) {
                    Rooms(
                        byId = rooms,
                        isGrid = state.isRoomGrid,
                        onGrid = onRoomGrid,
                        onOpenRoom = onOpenRoom,
                        onSend = onSend,
                        edit = edit,
                        scroll = scroll,
                    )
                }
            }
            if (bar.isEditing) {
                homeRemoved(state = state, byKey = cards, byId = rooms, onSend = onSend, edit = edit)
                item(key = RESET) { ResetEverything(edit.onReset) }
            }
        }
        StatusBarScrim(isShown = list.canScrollBackward)
        ScrolledEditHeader(bar = bar, isShown = list.canScrollBackward)
    }
}

// What the greeting offers besides the briefing: the ready update, Settings, the house status.
private data class Head(
    val updateVersion: String?,
    val onOpenSettings: () -> Unit,
    val onOpenStatus: () -> Unit,
    val onOpenUpdate: () -> Unit,
    val onOpenSearch: () -> Unit,
)

// The greeting, or in edit mode what the screen is now, with Undo and Done.
@Composable
private fun HomeHead(briefing: Briefing, bar: EditBar, head: Head) {
    Crossfade(targetState = bar.isEditing, animationSpec = Motion.fade(), label = "greeting") { isEditing ->
        if (isEditing) {
            EditTitle(bar)
        } else {
            Greeting(
                briefing = briefing,
                updateVersion = head.updateVersion,
                onOpenSettings = head.onOpenSettings,
                onOpenStatus = head.onOpenStatus,
                onOpenUpdate = head.onOpenUpdate,
                onOpenSearch = head.onOpenSearch,
            )
        }
    }
}

// Once Home has scrolled in edit mode, Undo and Done stay at hand in the header.
@Composable
private fun ScrolledEditHeader(bar: EditBar, isShown: Boolean) {
    AnimatedVisibility(
        visible = bar.isEditing && isShown,
        enter = fadeIn(Motion.fade()),
        exit = fadeOut(Motion.fade()),
    ) {
        EditHeader(
            title = stringResource(R.string.edit_home_heading),
            canUndo = bar.canUndo,
            onUndo = bar.onUndo,
            onDone = bar.onDone,
        )
    }
}

@Composable
private fun ResetEverything(onReset: () -> Unit) {
    WideButton(
        text = stringResource(R.string.edit_reset_everything),
        onTap = onReset,
        isQuiet = true,
        modifier = Modifier.padding(horizontal = Spacing.page),
    )
}

@Composable
private fun Greeting(
    briefing: Briefing,
    updateVersion: String?,
    onOpenSettings: () -> Unit,
    onOpenStatus: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    val colours = Zuhause.colours
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.buttons),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.buttons),
        ) {
            Text(
                text = stringResource(R.string.home_greeting),
                style = Zuhause.type.greeting,
                colour = colours.ink,
                modifier = Modifier.weight(1f),
            )
            RoundButton(
                glyph = Glyph.Search,
                description = stringResource(R.string.search_title),
                onTap = onOpenSearch,
                tone = RoundTone.Muted,
                size = Sizes.header,
                modifier = Modifier.testTag(TestTags.HOME_SEARCH),
            )
            RoundButton(
                glyph = Glyph.Settings,
                description = stringResource(R.string.settings_heading),
                onTap = onOpenSettings,
                tone = RoundTone.Muted,
                size = Sizes.header,
                modifier = Modifier.testTag(TestTags.HOME_SETTINGS),
            )
        }
        briefingPhrases(briefing)?.let { phrases ->
            FlowRow(
                modifier =
                Modifier
                    .widthIn(max = Sizes.weatherBriefing)
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClickLabel = stringResource(R.string.status_title),
                        role = Role.Button,
                        onClick = onOpenStatus,
                    ),
            ) {
                phrases.forEach { phrase ->
                    Text(text = phrase, style = Zuhause.type.briefing, colour = colours.inkMuted)
                }
            }
        }
        if (updateVersion != null) {
            Chip(
                text = stringResource(R.string.home_update, updateVersion),
                onTap = onOpenUpdate,
                modifier = Modifier.padding(top = Spacing.buttons),
            )
        }
    }
}

// Edit mode's head in the greeting's place: what the screen is now, Undo and Done, and how the cards move.
@Composable
private fun EditTitle(bar: EditBar) {
    val colours = Zuhause.colours
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.buttons),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.edit_home_heading),
                style = Zuhause.type.greeting,
                colour = colours.ink,
                modifier = Modifier.weight(1f),
            )
            EditActions(canUndo = bar.canUndo, onUndo = bar.onUndo, onDone = bar.onDone)
        }
        Text(
            text = stringResource(R.string.edit_hint),
            style = Zuhause.type.briefing,
            colour = colours.inkMuted,
            modifier = Modifier.widthIn(max = Sizes.weatherBriefing),
        )
    }
}

// In edit mode the weather stays as it is: a tap there opens nothing.
@Composable
private fun Weather(weather: WeatherUiState, onOpen: () -> Unit, isEditing: Boolean) {
    val locale = LocalConfiguration.current.locales[0]
    val condition =
        if (weather.isUnavailable) {
            stringResource(R.string.connection_unreachable)
        } else {
            weatherText(weather.condition)?.let { stringResource(it) } ?: Formats.UNKNOWN_NUMBER
        }
    val feels =
        weather.apparentTemperature?.let {
            stringResource(R.string.weather_feels_like, Formats.weatherTemperature(it, locale))
        }
    val degrees = { value: Double? -> value?.let { Formats.weatherTemperature(it, locale) } ?: Formats.UNKNOWN_NUMBER }
    WeatherCard(
        temperature = weather.temperature?.let { Formats.measuredTemperature(it, locale) } ?: Formats.UNKNOWN_NUMBER,
        glyph = weatherGlyph(weather.condition),
        condition = listOfNotNull(condition, feels).joinToString(Formats.SEPARATOR),
        low = degrees(weather.low),
        high = degrees(weather.high),
        onTap = { if (!isEditing) onOpen() },
        modifier = Modifier.padding(horizontal = Spacing.page).testTag(TestTags.HOME_WEATHER),
    )
}

// The rooms that are not hidden as a carousel, or as tiles after "All rooms" ([isGrid], which [onGrid] changes) and in
// edit mode, where "New room" takes the heading's action. [byId] holds the hidden ones as well.
@Composable
private fun Rooms(
    byId: Map<RoomId, RoomSummary>,
    isGrid: Boolean,
    onGrid: (Boolean) -> Unit,
    onOpenRoom: (RoomId) -> Unit,
    onSend: SendCommand,
    edit: HomeEdit,
    scroll: DragScroll,
) {
    val isEditing = edit.bar.isEditing
    val shown = byId.values.filter { !it.isHidden }
    val toggle = { onGrid(!isGrid) }
    val action =
        when {
            isEditing -> R.string.edit_new_room
            isGrid -> R.string.home_fewer_rooms
            else -> R.string.home_all_rooms
        }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sectionHeader)) {
        SectionHeader(
            title = stringResource(R.string.home_rooms),
            action = stringResource(action),
            onAction = if (isEditing) edit.onNewRoom else toggle,
            modifier = Modifier.padding(horizontal = Spacing.page),
        )
        Crossfade(targetState = isGrid || isEditing, animationSpec = Motion.fade(), label = "rooms") { isTiles ->
            if (isTiles) {
                RoomGrid(
                    rooms = shown,
                    byId = byId,
                    onOpenRoom = onOpenRoom,
                    onSend = onSend,
                    edit = edit,
                    scroll = scroll,
                )
            } else {
                Carousel(shown, onOpenRoom, onSend)
            }
        }
    }
}

@Composable
private fun Carousel(rooms: List<RoomSummary>, onOpenRoom: (RoomId) -> Unit, onSend: SendCommand) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Spacing.page),
        horizontalArrangement = Arrangement.spacedBy(Spacing.grid),
    ) {
        items(rooms, key = { it.id.value }) { room ->
            RoomCard(
                name = roomName(room),
                summary = roomLine(room, withHumidity = false),
                tone = room.tone,
                onTap = { onOpenRoom(room.id) },
                modifier =
                Modifier
                    .fillParentMaxWidth(Sizes.roomCardWidth)
                    .testTag(TestTags.room(room.id.value)),
                picture = rememberRoomPicture(room),
                light = roomLight(room, onSend),
            )
        }
    }
}

private const val GREETING = "greeting"
private const val WEATHER = "weather"
private const val FAVOURITES = "favourites"
private const val ROOMS = "rooms"
private const val RESET = "reset"
