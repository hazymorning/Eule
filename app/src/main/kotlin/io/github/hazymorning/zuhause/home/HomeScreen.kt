package io.github.hazymorning.zuhause.home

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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.DeviceCards
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.StatusBarScrim
import io.github.hazymorning.zuhause.design.room.RoomCard
import io.github.hazymorning.zuhause.design.room.RoomTile
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.weather.WeatherCard
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.rememberRoomPicture
import io.github.hazymorning.zuhause.room.roomBounds
import io.github.hazymorning.zuhause.room.roomLight
import io.github.hazymorning.zuhause.room.roomLine
import io.github.hazymorning.zuhause.room.roomName

/**
 * Home: the greeting with the settings button and the briefing, today's weather, the favourites and the rooms, as a
 * carousel or, after "All rooms", as a grid. [updateVersion] names a ready update that needs the user.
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
) {
    var isGrid by rememberSaveable { mutableStateOf(false) }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val list = rememberLazyListState()
    Box(modifier.fillMaxSize().background(Zuhause.colours.canvas)) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            contentPadding =
            PaddingValues(
                top = top + Spacing.section,
                bottom = contentPadding.calculateBottomPadding() + Spacing.section,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
        ) {
            item(key = GREETING) {
                Greeting(
                    briefing = state.briefing,
                    updateVersion = updateVersion,
                    onOpenSettings = onOpenSettings,
                    onOpenStatus = onOpenStatus,
                    onOpenUpdate = onOpenUpdate,
                )
            }
            state.weather?.let { weather -> item(key = WEATHER) { Weather(weather, onOpenWeather) } }
            if (state.favourites.isNotEmpty()) item(key = FAVOURITES) { Favourites(state, onSend) }
            rooms(
                rooms = state.rooms,
                isGrid = isGrid,
                onToggleGrid = { isGrid = !isGrid },
                onOpenRoom = onOpenRoom,
                onSend = onSend,
            )
        }
        StatusBarScrim(isShown = list.canScrollBackward)
    }
}

@Composable
private fun Greeting(
    briefing: Briefing,
    updateVersion: String?,
    onOpenSettings: () -> Unit,
    onOpenStatus: () -> Unit,
    onOpenUpdate: () -> Unit,
) {
    val colours = Zuhause.colours
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.buttons),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.home_greeting),
                style = Zuhause.type.greeting,
                colour = colours.ink,
                modifier = Modifier.weight(1f),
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

@Composable
private fun Weather(weather: WeatherUiState, onOpen: () -> Unit) {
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
        onTap = onOpen,
        modifier = Modifier.padding(horizontal = Spacing.page).testTag(TestTags.HOME_WEATHER),
    )
}

@Composable
private fun Favourites(state: HomeUiState, onSend: SendCommand) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionHeader),
    ) {
        SectionHeader(title = stringResource(R.string.home_favourites))
        DeviceCards(cards = state.favourites, onSend = onSend, isCompact = true)
    }
}

private fun LazyListScope.rooms(
    rooms: List<RoomSummary>,
    isGrid: Boolean,
    onToggleGrid: () -> Unit,
    onOpenRoom: (RoomId) -> Unit,
    onSend: SendCommand,
) {
    if (rooms.isEmpty()) return
    item(key = ROOMS) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sectionHeader)) {
            SectionHeader(
                title = stringResource(R.string.home_rooms),
                action = stringResource(if (isGrid) R.string.home_fewer_rooms else R.string.home_all_rooms),
                onAction = onToggleGrid,
                modifier = Modifier.padding(horizontal = Spacing.page),
            )
            if (isGrid) {
                val grid = Modifier.padding(horizontal = Spacing.page)
                CardGrid(count = rooms.size, modifier = grid) { index, modifier ->
                    val room = rooms[index]
                    RoomTile(
                        name = roomName(room),
                        summary = roomLine(room, withHumidity = false),
                        tone = room.tone,
                        onTap = { onOpenRoom(room.id) },
                        modifier = modifier.roomBounds(room.id),
                        picture = rememberRoomPicture(room),
                        light = roomLight(room, onSend),
                    )
                }
            } else {
                Carousel(rooms, onOpenRoom, onSend)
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
                    .roomBounds(room.id)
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
