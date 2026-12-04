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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.edit.EditActions
import io.github.hazymorning.zuhause.design.edit.EditHint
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
import java.time.LocalDate
import java.time.ZoneId

/**
 * Home, the owner's calm head of the house, a tab like the others: the home's name in bold, under it one line that
 * tells how the house is, its temperature and its lights, a tap on which shows the house's status, and at the end of
 * the head the weather now, small, which opens the weather ([onOpenWeather]). Then the rooms as a carousel (or, after
 * "All", as a grid), four favourites two to a row, whose "Show all" opens all of them ([onOpenFavourites]), and the
 * days ahead, each on its tile. The head goes up with them as they scroll, as the top of the page does, and stays in
 * its place only while edit mode is open, whose controls it holds. A pull down past the top moves the whole page and
 * loads the home afresh ([onRefresh]). In edit mode ([edit]), which Settings opens for the whole app, the head says
 * what the screen is now with Undo and Done and what to do, the tiles and the rooms move, a tap opens the sheet of any
 * of them, and what is hidden shows last under Hidden.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenRoom: (RoomId) -> Unit,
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
    edit: HomeEdit = HomeEdit(),
) {
    val list = rememberLazyListState()
    val scroll = rememberDragScroll(list)
    val bar = edit.bar
    BackHandler(enabled = bar.isEditing, onBack = bar.onDone)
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
        header = { Head(state = state, bar = bar, actions = actions) },
        contentPadding = contentPadding,
        modifier = modifier,
        scroll = scroll,
        isHeaderFixed = bar.isEditing,
        onRefresh = onRefresh.takeIf { !bar.isEditing },
    ) {
        homeContent(state = state, actions = actions, updateVersion = updateVersion, edit = edit, scroll = scroll)
    }
}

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
    if (state.isLoading) {
        homeSkeleton()
        return
    }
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
        item(key = WEATHER) { HomeWeather(weather = weather, days = days, onOpen = actions.onOpenWeather) }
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

// The head, laid out as every tab's: the home's name over how the house is, and at their end the weather now; in edit
// mode what the screen is now with Undo and Done, and under them what to do. A name too long for its line takes a
// second one.
@Composable
private fun Head(state: HomeUiState, bar: EditBar, actions: HomeActions) {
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
            Row(
                verticalAlignment = if (isEditing) Alignment.Top else Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEditing) stringResource(R.string.edit_heading) else state.name,
                        style = Zuhause.type.display,
                        colour = colours.textPrimary,
                        maxLines = 2,
                        modifier = Modifier.padding(top = titleInset()).semantics { heading() },
                    )
                    if (!isEditing) Status(state = state, actions = actions)
                }
                if (isEditing) {
                    OnTitleLine { EditActions(canUndo = bar.canUndo, onUndo = bar.onUndo, onDone = bar.onDone) }
                } else {
                    state.weather?.let { weather ->
                        HomeWeatherChip(
                            weather = weather,
                            isUnavailable = state.isWeatherUnavailable,
                            onOpen = actions.onOpenWeather,
                            modifier = Modifier.testTag(TestTags.HOME_WEATHER),
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = bar.isEditing,
            enter = expandVertically(Motion.fold) + fadeIn(Motion.fade()),
            exit = shrinkVertically(Motion.fold) + fadeOut(Motion.fade()),
        ) {
            EditHint(text = stringResource(R.string.edit_hint), modifier = Modifier.padding(top = Spacing.xs))
        }
    }
}

// How the house is, under its name, as a room's card tells how the room is: "20.6° · 4 lights on". A tap on the line
// shows the house's status, with what stands open among it.
@Composable
private fun Status(state: HomeUiState, actions: HomeActions) {
    val summary = summary(state) ?: return
    Text(
        text = summary,
        style = Zuhause.type.body,
        colour = Zuhause.colours.textSecondary,
        maxLines = 2,
        modifier = Modifier.padding(top = Spacing.xs).tappable(onTap = actions.onOpenStatus),
    )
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

// The room cards side by side on the page's line, each narrow enough for the next one to show; a fling settles a card
// on the line.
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
