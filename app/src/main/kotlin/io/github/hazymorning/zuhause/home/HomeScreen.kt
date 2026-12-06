package io.github.hazymorning.zuhause.home

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.isWide
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.card.pageColumns
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.titleInset
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.edit.CardTransfer
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.GridActions
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.HeldSectionScroll
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.edit.LocalCardTransfer
import io.github.hazymorning.zuhause.edit.SectionDrag
import io.github.hazymorning.zuhause.edit.arrangedHeading
import io.github.hazymorning.zuhause.edit.automaticName
import io.github.hazymorning.zuhause.edit.foldedBy
import io.github.hazymorning.zuhause.edit.rememberDragScroll
import io.github.hazymorning.zuhause.edit.rememberSectionDrag
import io.github.hazymorning.zuhause.edit.sectionGrip
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.room.RoomSummary
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * Home, the owner's calm head of the house, a tab like the others: the home's name in bold, under it the time and the
 * day, and at the end of the head the weather now, small, which opens the weather ([onOpenWeather]). Then its sections
 * in their order, each in its form: the rooms, each on a card a tile and a half wide, the favourites, whose "Show all"
 * opens all of them ([onOpenFavourites]), the days ahead, each on a tile half as wide, turned on its side, and the
 * sections of the user's own. The rooms' heading tells what they measure, as one reading for the home, and a tap on it
 * shows the house's status ([onOpenStatus]). The head goes up with them as they scroll, as the top of the page does. A
 * pull down past the top moves the whole page and loads the home afresh ([onRefresh]). In edit mode ([edit]), which
 * Settings opens for the whole app, Home stays as it is, its empty sections shown to be filled: the cards and the rooms
 * wear grips and move, the cards also from one section into another, a tap on a card opens its sheet and a tap on a
 * room the room as always; a heading wears a grip by which its section is moved, the forecast's too, which has one in
 * edit mode alone, and a tap on it opens what changes the section; all favourites show, and Reset stands last.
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
    val actions =
        HomeActions(
            onOpenRoom = onOpenRoom,
            onOpenStatus = onOpenStatus,
            onOpenWeather = onOpenWeather,
            onOpenUpdate = onOpenUpdate,
            onOpenFavourites = onOpenFavourites,
            onSend = onSend,
        )
    val isEditing = edit.isEditing
    val days = state.weather?.let { weatherDays(it, today = LocalDate.now(), zone = ZoneId.systemDefault()) }.orEmpty()
    val hasForecast = state.weather != null && isForecast(days)
    // Edit mode shows every section Home has, to be filled or moved; outside it only those that hold something.
    val blocks = state.sections.filter { isEditing || it.holdsAnything(state, hasForecast) }
    val drag = rememberSectionDrag<Section>(scroll)
    val order = drag.shown(blocks.map { it.section })
    val currentEdit by rememberUpdatedState(edit)
    // The header's room leads the list, and the note of an update after it.
    val first = if (updateVersion == null) 1 else 2
    SideEffect {
        drag.itemKey = ::blockKey
        drag.indexOf = { section -> first + order.indexOf(section) }
        drag.onMove = { section, before, _ -> currentEdit.onMoveSection(section, before) }
    }
    val transfer = remember {
        CardTransfer { card, from, to, before, _ ->
            currentEdit.onMoveCard(card as CardKey, from as Section, to as Section, before as CardKey?)
        }
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val columns = pageColumns(maxWidth)
        HeldSectionScroll(drag)
        CompositionLocalProvider(LocalCardTransfer provides transfer) {
            HeaderList(
                header = { Head(state = state, actions = actions) },
                contentPadding = contentPadding,
                scroll = scroll,
                isHeaderFixed = false,
                // A pull would take a card being moved along with the page.
                onRefresh = onRefresh.takeIf { !isEditing },
            ) {
                val parts =
                    HomeParts(
                        state = state,
                        columns = columns,
                        actions = actions,
                        edit = edit,
                        scroll = scroll,
                        drag = drag,
                        days = days.takeIf { hasForecast },
                    )
                homeContent(parts = parts, blocks = blocks, order = order, updateVersion = updateVersion)
            }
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

// What every part of Home is drawn from: the home, the columns its rows share, where its parts lead, edit mode with
// the way sections are moved, and the days of the forecast, where there is one to show.
private class HomeParts(
    val state: HomeUiState,
    val columns: Columns,
    val actions: HomeActions,
    val edit: HomeEdit,
    val scroll: DragScroll,
    val drag: SectionDrag<Section>,
    val days: List<WeatherDay>?,
)

private fun LazyListScope.homeContent(
    parts: HomeParts,
    blocks: List<HomeBlock>,
    order: List<Section>,
    updateVersion: String?,
) {
    val state = parts.state
    val edit = parts.edit
    if (state.isLoading) {
        homeSkeleton(parts.columns)
        return
    }
    if (updateVersion != null) {
        item(key = UPDATE) {
            Chip(
                text = stringResource(R.string.home_update, updateVersion),
                onTap = parts.actions.onOpenUpdate,
                modifier = Modifier.padding(horizontal = Spacing.page),
            )
        }
    }
    val bySection = blocks.associateBy { it.section }
    order.forEach { section ->
        bySection[section]?.let { block ->
            item(key = blockKey(section), contentType = section::class) { Block(block = block, parts = parts) }
        }
    }
    if (edit.isEditing) {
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

// One of Home's sections: its heading, which moves the section in edit mode, then what it holds, which folds away
// while a section is held. The forecast has no heading outside edit mode.
@Composable
private fun LazyItemScope.Block(block: HomeBlock, parts: HomeParts) {
    val section = block.section
    val drag = parts.drag
    val edit = parts.edit
    val isEditing = edit.isEditing
    val hasHeading = isEditing || section != Section.Weather
    Column(
        Modifier
            .animateItem(
                fadeInSpec = Motion.fade(),
                placementSpec = Motion.reorder<IntOffset>().takeIf { !drag.isLifted(section) },
                fadeOutSpec = Motion.fade(),
            ).zIndex(if (drag.isLifted(section)) 1f else 0f),
    ) {
        if (hasHeading) {
            val action = headingAction(section, parts).takeIf { !isEditing }
            SectionHeader(
                title = block.name ?: stringResource(automaticName(section, topic = null)),
                action = action?.text,
                onAction = action?.onAction ?: {},
                isActionMuted = true,
                modifier =
                Modifier
                    .padding(horizontal = Spacing.page)
                    .then(
                        if (section == Section.Favourites) Modifier.testTag(TestTags.HOME_ALL_FAVOURITES) else Modifier,
                    )
                    .arrangedHeading(drag = drag, key = section, isEditing = isEditing) { edit.onSection(section) },
                end = sectionGrip(isEditing = isEditing),
            )
        }
        Box(Modifier.foldedBy(drag).padding(top = if (hasHeading) Spacing.sectionTitle else 0.dp)) {
            BlockContent(block = block, parts = parts)
        }
    }
}

// What a section of Home holds, in its form.
@Composable
private fun BlockContent(block: HomeBlock, parts: HomeParts) {
    val state = parts.state
    val edit = parts.edit
    val isEditing = edit.isEditing
    when (val section = block.section) {
        Section.Rooms -> {
            RoomCards(
                rooms = state.rooms,
                byId = state.rooms.associateBy { it.id },
                form = block.form,
                columns = parts.columns,
                onOpenRoom = parts.actions.onOpenRoom,
                onSend = parts.actions.onSend,
                edit = edit,
                scroll = parts.scroll,
            )
        }

        Section.Favourites -> {
            HomeCards(
                // Outside edit mode Home shows the first of them, all of them a tap away.
                cards = if (isEditing) state.favourites else firstFavourites(state.favourites, block.form),
                form = block.form,
                columns = parts.columns,
                onSend = parts.actions.onSend,
                edit = cardsEdit(actions = edit.favourites, section = section, parts = parts),
            )
        }

        Section.Weather -> {
            val weather = state.weather
            val days = parts.days
            if (weather != null && days != null) {
                HomeWeather(
                    weather = weather,
                    days = days,
                    columns = parts.columns,
                    onOpen = parts.actions.onOpenWeather,
                )
            }
        }

        is Section.Own -> {
            val actions = remember(edit, section) { edit.own(section.id) }
            HomeCards(
                cards = block.cards,
                form = block.form,
                columns = parts.columns,
                onSend = parts.actions.onSend,
                edit = cardsEdit(actions = actions, section = section, parts = parts),
            )
        }

        is Section.Group, is Section.InRoom -> Unit
    }
}

// How the cards of a section of Home move in edit mode: as [actions] say, and from one such section into another.
private fun cardsEdit(actions: GridActions<CardKey>, section: Section, parts: HomeParts): GridEdit<CardKey> {
    val byKey = (parts.state.favourites + parts.state.sections.flatMap { it.cards }).associateBy { it.key }
    return GridEdit(
        isEditing = parts.edit.isEditing,
        actions = actions,
        label = { byKey[it]?.name.orEmpty() },
        scroll = parts.scroll,
        zone = section,
    )
}

// What a section's heading offers outside edit mode: the rooms' what they measure, a tap on which shows the house's
// status, the favourites' all of them; both lead to another view.
@Composable
private fun headingAction(section: Section, parts: HomeParts): HeadingAction? =
    when (section) {
        Section.Rooms -> {
            measured(parts.state.rooms)?.let { HeadingAction(text = it, onAction = parts.actions.onOpenStatus) }
        }

        Section.Favourites -> {
            HeadingAction(text = stringResource(R.string.home_all), onAction = parts.actions.onOpenFavourites)
        }

        else -> {
            null
        }
    }

// A heading's action: its words and what it does.
private class HeadingAction(val text: String, val onAction: () -> Unit)

// Whether a section of Home holds anything to show outside edit mode.
private fun HomeBlock.holdsAnything(state: HomeUiState, hasForecast: Boolean): Boolean =
    when (section) {
        Section.Rooms -> state.rooms.isNotEmpty()
        Section.Favourites -> state.favourites.isNotEmpty()
        Section.Weather -> hasForecast
        else -> cards.isNotEmpty()
    }

// The favourites Home shows outside edit mode: as many as fill its places, a larger card taking a row of the grid.
private fun firstFavourites(cards: List<CardUiState>, form: SectionForm): List<CardUiState> {
    if (form == SectionForm.Row) return cards.take(Counts.favouriteRowSlots)
    var taken = 0
    val shown = mutableListOf<CardUiState>()
    for (card in cards) {
        val places = if (card.isWide) TILES_PER_ROW + taken % TILES_PER_ROW else 1
        if (taken + places > Counts.favouriteSlots) break
        taken += places
        shown += card
    }
    return shown
}

// The key of a section of Home among the list's items.
private fun blockKey(section: Section): String =
    when (section) {
        Section.Rooms -> ROOMS
        Section.Favourites -> FAVOURITES
        Section.Weather -> WEATHER
        is Section.Own -> "$OWN/${section.id.value}"
        is Section.Group -> "$OWN/${section.group.value}"
        is Section.InRoom -> "$OWN/${section.room.value}/${section.kind}"
    }

// The head, laid out as every tab's: the home's name over the time and the day, and at their end the weather now. A
// name too long for its line takes a second one.
@Composable
private fun Head(state: HomeUiState, actions: HomeActions) {
    val colours = Zuhause.colours
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .background(colours.bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = Spacing.page, end = Spacing.page, top = Spacing.m, bottom = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.name,
                style = Zuhause.type.display,
                colour = colours.textPrimary,
                maxLines = 2,
                modifier = Modifier.padding(top = titleInset()).semantics { heading() },
            )
            Today()
        }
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
private const val OWN = "own"
private const val RESET = "reset"
private const val UPDATE = "update"
private const val WEATHER = "weather"

// Tiles to a row of Home's grid: what a larger card takes, with what it leaves empty of the row before it.
private const val TILES_PER_ROW = 2

// The day as the phone's language writes it: its weekday in full, its day of the month and its month in short.
private const val DAY = "EEEEdMMM"
