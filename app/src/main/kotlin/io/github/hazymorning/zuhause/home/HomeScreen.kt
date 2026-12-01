package io.github.hazymorning.zuhause.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.backdrop.rememberBackdrop
import io.github.hazymorning.zuhause.card.CardRow
import io.github.hazymorning.zuhause.card.isOneColumn
import io.github.hazymorning.zuhause.card.rows
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.GeneratedBackdrop
import io.github.hazymorning.zuhause.design.component.HomeBackdrop
import io.github.hazymorning.zuhause.design.component.HomeEmpty
import io.github.hazymorning.zuhause.design.component.HomeHeader
import io.github.hazymorning.zuhause.design.component.HomeWeather
import io.github.hazymorning.zuhause.design.component.RoomRow
import io.github.hazymorning.zuhause.design.component.SectionHeading
import io.github.hazymorning.zuhause.design.component.TimeOfDay
import io.github.hazymorning.zuhause.design.component.TopBar
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.room.HomeRoomCard
import io.github.hazymorning.zuhause.room.coveredByRoom
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetKey
import java.time.LocalTime

/**
 * Home (screens 1), on Home's palette, as one list: the greeting or a notice and the status line, the favourites, the
 * weather and the room row. Scrolled past the greeting while not connected, the notice stays pinned at the top.
 * [updateVersion] fills the greeting's slot while a ready update needs the user (screens 9.1).
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenRoom: (RoomId) -> Unit,
    onOpenAllRooms: () -> Unit,
    onSend: SendCommand,
    modifier: Modifier = Modifier,
    updateVersion: String? = null,
    onOpenUpdate: () -> Unit = {},
    onOpenSettings: (() -> Unit)? = null,
) {
    val backdrop = rememberBackdrop(state.backdrop)
    AppTheme(backdrop = backdrop) {
        Box(modifier.fillMaxSize().coveredByRoom()) {
            if (backdrop is BackdropImage) HomeBackdrop(backdrop) else GeneratedBackdrop()
            val list = rememberLazyListState()
            val isScrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
            val oneColumn = isOneColumn
            val sheets = LocalSheets.current
            LazyColumn(Modifier.fillMaxSize(), state = list) {
                item(key = HEADER) {
                    HomeHeader(
                        timeOfDay = TimeOfDay.from(LocalTime.now()),
                        statusParts = state.statusParts,
                        onOpenStatus = { parts -> sheets.open(SheetKey.Status(parts.map { it.kind })) },
                        onEdit = null,
                        connection = state.notice,
                        updateVersion = updateVersion,
                        onOpenUpdate = onOpenUpdate,
                        onOpenSettings = onOpenSettings,
                    )
                }
                if (state.isEmpty) item(key = EMPTY) { Empty() }
                favourites(state = state, isOneColumn = oneColumn, onSend = onSend)
                state.weather?.let { weather -> item(key = WEATHER) { Weather(weather) } }
                rooms(state = state, onOpenRoom = onOpenRoom, onOpenAllRooms = onOpenAllRooms, onSend = onSend)
                item(key = END) { End() }
            }
            if (isScrolled && state.notice != null) TopBar(onBack = null, connection = state.notice, isFilled = true)
        }
    }
}

private fun LazyListScope.favourites(state: HomeUiState, isOneColumn: Boolean, onSend: SendCommand) {
    if (state.favourites.isEmpty()) return
    item(key = FAVOURITES) {
        SectionHeading(text = stringResource(R.string.home_favourites), modifier = Modifier.heading())
    }
    state.favourites.rows(isOneColumn).forEachIndexed { index, row ->
        item(key = "$FAVOURITES/$index") {
            CardRow(
                row = row,
                isDisabled = state.isDisabled,
                onSend = { card, command, isUse -> onSend(command, card.subjects, isUse) },
                modifier =
                Modifier
                    .padding(horizontal = Spacing.screenMargin)
                    .then(if (index == 0) Modifier else Modifier.padding(top = Spacing.cardGap)),
            )
        }
    }
}

private fun LazyListScope.rooms(
    state: HomeUiState,
    onOpenRoom: (RoomId) -> Unit,
    onOpenAllRooms: () -> Unit,
    onSend: SendCommand,
) {
    if (state.rooms.isEmpty()) return
    item(key = ROOMS) {
        SectionHeading(
            text = stringResource(R.string.home_rooms),
            modifier = Modifier.heading(),
            link = stringResource(R.string.home_all_rooms).takeIf { state.rooms.size >= Counts.allRoomsFrom },
            onLink = onOpenAllRooms,
        )
    }
    item(key = ROOM_ROW) {
        RoomRow(rooms = state.rooms, key = { it.id.value }) { room ->
            HomeRoomCard(room = room, isDisabled = state.isDisabled, onOpen = onOpenRoom, onSend = onSend)
        }
    }
}

private fun Modifier.heading(): Modifier =
    padding(start = Spacing.screenMargin, end = Spacing.screenMargin, top = Spacing.s3)

@Composable
private fun Weather(weather: WeatherUiState) {
    HomeWeather(
        icon = weatherIcon(weather.condition),
        temperature = weather.temperature,
        condition = weatherText(weather.condition)?.let { stringResource(it) } ?: Formats.UNKNOWN_NUMBER,
        forecast = weather.forecast,
        modifier = Modifier.padding(start = Spacing.screenMargin, end = Spacing.screenMargin, top = Spacing.blockGap),
        isUnavailable = weather.isUnavailable,
    )
}

@Composable
private fun Empty() {
    Box(Modifier.padding(top = Spacing.s24)) { HomeEmpty(onAddCard = null) }
}

@Composable
private fun End() {
    Column {
        Spacer(Modifier.height(Spacing.listBottom))
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

private const val HEADER = "header"
private const val EMPTY = "empty"
private const val FAVOURITES = "favourites"
private const val WEATHER = "weather"
private const val ROOMS = "rooms"
private const val ROOM_ROW = "roomRow"
private const val END = "end"
