package io.github.hazymorning.zuhause.home

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.card.pageColumns
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.edit.EditActions
import io.github.hazymorning.zuhause.design.edit.EditHint
import io.github.hazymorning.zuhause.design.navigation.OnTitleLine
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.titleInset
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.EditBar
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.edit.formChoice
import io.github.hazymorning.zuhause.edit.rememberDragScroll
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.room.RoomSummary
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * Home, the owner's calm head of the house, a tab like the others: the home's name in bold, under it the time and the
 * day, and at the end of the head the weather now, small, which opens the weather ([onOpenWeather]). Then three rows
 * that share one shape and grow smaller down the page: the rooms, each on a card a tile and a half wide, the
 * favourites on their tiles, whose "Show all" opens all of them ([onOpenFavourites]), and the days ahead, each on a
 * tile half as wide, turned on its side. The rooms' heading tells what they measure, as one reading for the home, and
 * a tap on it shows the house's status ([onOpenStatus]). The head goes up with them as they scroll, as the top of the
 * page does, and stays in its place only while edit mode is open, whose controls it holds. A pull down past the top
 * moves the whole page and loads the home afresh ([onRefresh]). In edit mode ([edit]), which Settings opens for the
 * whole app, the head says what the screen is now with Undo and Done and what to do, the tiles and the rooms move, a
 * tap opens the sheet of any of them, the rooms and the favourites each take the form chosen in their heading, a grid
 * or a row that scrolls sideways, and what is hidden shows last under Hidden.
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
            onOpenFavourites = onOpenFavourites,
            onSend = onSend,
        )
    BoxWithConstraints(modifier.fillMaxSize()) {
        val columns = pageColumns(maxWidth)
        HeaderList(
            header = { Head(state = state, bar = bar, actions = actions) },
            contentPadding = contentPadding,
            scroll = scroll,
            isHeaderFixed = bar.isEditing,
            onRefresh = onRefresh.takeIf { !bar.isEditing },
        ) {
            val parts = HomeParts(state = state, columns = columns, actions = actions, edit = edit, scroll = scroll)
            homeContent(parts = parts, updateVersion = updateVersion)
        }
    }
}

// Where Home's parts lead.
private class HomeActions(
    val onOpenRoom: (RoomId) -> Unit,
    val onOpenStatus: () -> Unit,
    val onOpenWeather: () -> Unit,
    val onOpenUpdate: () -> Unit,
    val onOpenFavourites: () -> Unit,
    val onSend: SendCommand,
)

// What every part of Home is drawn from: the home, the columns its rows share, where its parts lead, and edit mode.
private class HomeParts(
    val state: HomeUiState,
    val columns: Columns,
    val actions: HomeActions,
    val edit: HomeEdit,
    val scroll: DragScroll,
)

private fun LazyListScope.homeContent(parts: HomeParts, updateVersion: String?) {
    val state = parts.state
    val actions = parts.actions
    val edit = parts.edit
    if (state.isLoading) {
        homeSkeleton(parts.columns)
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
        item(key = ROOMS) { Rooms(byId = rooms, parts = parts) }
    }
    if (state.favourites.isNotEmpty() || isEditing) {
        item(key = FAVOURITES) {
            HomeFavourites(
                cards = state.favourites,
                byKey = cards,
                form = state.favouritesForm,
                columns = parts.columns,
                onSend = actions.onSend,
                onOpenAll = actions.onOpenFavourites,
                edit = edit,
                scroll = parts.scroll,
            )
        }
    }
    val weather = state.weather
    val days = weather?.let { weatherDays(it, today = LocalDate.now(), zone = ZoneId.systemDefault()) }.orEmpty()
    if (weather != null && isForecast(days) && !isEditing) {
        item(key = WEATHER) {
            HomeWeather(weather = weather, days = days, columns = parts.columns, onOpen = actions.onOpenWeather)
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

// The head, laid out as every tab's: the home's name over the time and the day, and at their end the weather now; in
// edit mode what the screen is now with Undo and Done, and under them what to do. A name too long for its line takes a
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
                    if (!isEditing) Today()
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

// The time and the day under the home's name, as the phone tells them, the month in short so that the line stays
// short beside the weather: "18:32 · Saturday, 5 Dec".
@Composable
private fun Today() {
    val locale = LocalConfiguration.current.locales[0]
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val day = remember(locale) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY), locale) }
    val now = rememberMinute()
    Text(
        text = Formats.timeOfDay(now.toLocalTime(), locale, is24Hour) + Formats.SEPARATOR + day.format(now),
        style = Zuhause.type.body,
        colour = Zuhause.colours.textSecondary,
        maxLines = 2,
        modifier = Modifier.padding(top = Spacing.xs),
    )
}

// The time now to the minute: it changes as each minute begins, and at once when the screen is back in front, as a
// phone that slept counts no time on.
@Composable
private fun rememberMinute(): LocalDateTime {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val minute by produceState(initialValue = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val now = LocalDateTime.now()
                value = now.truncatedTo(ChronoUnit.MINUTES)
                delay(Duration.between(now, value.plusMinutes(1)).toMillis().coerceAtLeast(1))
            }
        }
    }
    return minute
}

// The rooms that are not hidden, in the form edit mode gave them: a row of cards, or tiles two to a row. Their heading
// tells what they measure as one reading for the home, a tap on which shows the house's status; in edit mode it holds
// "New room" and the choice of the form.
@Composable
private fun Rooms(byId: Map<RoomId, RoomSummary>, parts: HomeParts) {
    val edit = parts.edit
    val isEditing = edit.bar.isEditing
    val form = parts.state.roomsForm
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
        SectionHeader(
            title = stringResource(R.string.home_rooms),
            action = if (isEditing) stringResource(R.string.edit_new_room) else measured(parts.state.rooms),
            onAction = if (isEditing) edit.onNewRoom else parts.actions.onOpenStatus,
            isActionMuted = !isEditing,
            modifier = Modifier.padding(horizontal = Spacing.page),
            end = formChoice(isEditing = isEditing, form = form) { edit.onForm(Section.Rooms, it) },
        )
        RoomCards(
            rooms = byId.values.filter { !it.isHidden },
            byId = byId,
            form = form,
            columns = parts.columns,
            onOpenRoom = parts.actions.onOpenRoom,
            onSend = parts.actions.onSend,
            edit = edit,
            scroll = parts.scroll,
        )
    }
}

// What the shown rooms measure, as one line for the home: "20.6° · 46 %", the temperature and the humidity of the
// typical room; null where no room measures either.
@Composable
private fun measured(rooms: List<RoomSummary>): String? {
    val locale = LocalConfiguration.current.locales[0]
    val temperature = inside(rooms) { it.temperature }?.let { Formats.measuredTemperature(it, locale) }
    val humidity = inside(rooms) { it.humidity?.toDouble() }?.let { Formats.percentage(it.roundToInt(), locale) }
    return listOfNotNull(temperature, humidity).takeIf { it.isNotEmpty() }?.joinToString(Formats.SEPARATOR)
}

private const val FAVOURITES = "favourites"
private const val ROOMS = "rooms"
private const val RESET = "reset"
private const val UPDATE = "update"
private const val WEATHER = "weather"

// The day as the phone's language writes it: its weekday in full, its day of the month and its month in short.
private const val DAY = "EEEEdMMM"
