package io.github.hazymorning.zuhause.home

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.HeadingAction
import io.github.hazymorning.zuhause.PageSection
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SectionHeading
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.card.pageColumns
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.edit.DragScroll
import io.github.hazymorning.zuhause.design.edit.rememberDragScroll
import io.github.hazymorning.zuhause.design.navigation.HeaderList
import io.github.hazymorning.zuhause.design.navigation.tabHead
import io.github.hazymorning.zuhause.design.navigation.titleInset
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.edit.CardTransfer
import io.github.hazymorning.zuhause.edit.GridActions
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.HeldSectionScroll
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.edit.LocalArranging
import io.github.hazymorning.zuhause.edit.LocalCardTransfer
import io.github.hazymorning.zuhause.edit.NewSectionPlace
import io.github.hazymorning.zuhause.edit.SectionDrag
import io.github.hazymorning.zuhause.edit.automaticName
import io.github.hazymorning.zuhause.edit.rememberArranging
import io.github.hazymorning.zuhause.edit.rememberSectionDrag
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.rememberToday
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Home, the owner's calm head of the house, a tab like the others: how warm it is inside, the rooms' temperature on
 * average, in bold, else the home's name, under it the day, and at the end of the head what the blocks show there
 * ([headEnd]), such as what is going on now or the weather outside. Then its sections in their order, each in its form:
 * the rooms, each on a card a tile and a half wide, the favourites, whose "Show all" opens all of them
 * ([onOpenFavourites]), the days ahead, each on a tile half as wide, turned on its side, and the sections of the user's
 * own; the rooms and the days ahead stand without a heading, as what they hold tells what they are, until the user
 * names them. The head goes up with them as they scroll, as the top of the page does. A pull down past the top moves
 * the whole page and loads the home afresh ([onRefresh]). In edit mode ([edit]), which Settings opens for the whole
 * app, Home stays as it is, its empty sections shown to be filled: the cards and the rooms wear grips and move, the
 * cards also from one section into another, a tap on a card opens its sheet and a tap on a room the room as always; a
 * heading wears a pencil after its words and a grip by which its section is moved, the rooms' and the forecast's too,
 * which have one in edit mode alone while unnamed, and a tap on it opens what changes the section, its name first; all
 * favourites show, and the place of a new section and Reset stand last.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenRoom: (RoomId) -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    headEnd: @Composable () -> Unit = {},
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
    val isArranging = rememberArranging(keys = order, isEditing = isEditing)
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
        CompositionLocalProvider(LocalCardTransfer provides transfer, LocalArranging provides isArranging) {
            // What Home's head shows at its end stands over the last column of the cards, where there are two and the
            // head's words keep their lines beside it; else it stands under them.
            val endWidth = columns.column.takeIf { columns.perRow > 1 }
            HeaderList(
                header = { Head(state = state, endWidth = endWidth, end = headEnd) },
                contentPadding = contentPadding,
                scroll = scroll,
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
        item(key = NEW_SECTION) { NewSectionPlace(onTap = edit.onNewSection) }
        item(key = RESET) {
            WideButton(
                text = stringResource(R.string.edit_reset_everything),
                onTap = edit.onReset,
                modifier = Modifier.padding(horizontal = Spacing.page),
            )
        }
    }
}

// One of Home's sections, under its heading; the rooms and the forecast show theirs in edit mode alone, unless the
// user has named them.
@Composable
private fun LazyItemScope.Block(block: HomeBlock, parts: HomeParts) {
    val section = block.section
    val edit = parts.edit
    val isEditing = edit.isEditing
    val heading =
        SectionHeading(
            title = block.name ?: stringResource(automaticName(section, topic = null)),
            action = headingAction(section, parts),
            tag = TestTags.HOME_ALL_FAVOURITES.takeIf { section == Section.Favourites },
            isRenamable = true,
        )
    val isNamedByWhatItHolds = block.name == null && (section == Section.Rooms || section == Section.Weather)
    PageSection(
        key = section,
        heading = heading.takeIf { isEditing || !isNamedByWhatItHolds },
        drag = parts.drag,
        isEditing = isEditing,
        onChange = { edit.onSection(section) },
    ) {
        BlockContent(block = block, parts = parts)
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
                isCompact = true,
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

// What a section's heading offers outside edit mode: the favourites' all of them, on a page of their own.
@Composable
private fun headingAction(section: Section, parts: HomeParts): HeadingAction? =
    if (section == Section.Favourites) {
        HeadingAction(
            text = stringResource(R.string.home_all),
            onAction = parts.actions.onOpenFavourites,
        )
    } else {
        null
    }

// Whether a section of Home holds anything to show outside edit mode.
private fun HomeBlock.holdsAnything(state: HomeUiState, hasForecast: Boolean): Boolean =
    when (section) {
        Section.Rooms -> state.rooms.isNotEmpty()
        Section.Favourites -> state.favourites.isNotEmpty()
        Section.Weather -> hasForecast
        else -> cards.isNotEmpty()
    }

// The favourites Home shows outside edit mode: as many as fill its places, each on one line in half a row.
private fun firstFavourites(cards: List<CardUiState>, form: SectionForm): List<CardUiState> =
    cards.take(if (form == SectionForm.Row) Counts.favouriteRowSlots else Counts.favouriteSlots)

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

// The head, laid out as every tab's ([tabHead]): the rooms' temperature on average over the day over the date, and what
// the blocks show at its [end], beside the words over the last column of the cards ([endWidth]) or under them, as
// [WordsFirst] has room for. Where no room measures a temperature, the home's name stands in its place, and takes a
// second line where it is too long for one; while the home loads, the place stays empty, so that the name does not
// show only to give way.
@Composable
private fun Head(state: HomeUiState, endWidth: Dp?, end: @Composable () -> Unit) {
    val colours = Zuhause.colours
    val locale = LocalConfiguration.current.locales[0]
    val temperature = state.temperature?.let { Formats.measuredTemperature(it, locale) }
    val spoken = temperature?.let { stringResource(R.string.home_temperature, it) }
    WordsFirst(
        modifier = Modifier.tabHead(),
        endWidth = endWidth,
        start = {
            Column {
                Text(
                    text = if (state.isLoading) "" else temperature ?: state.name,
                    style = Zuhause.type.display,
                    colour = colours.textPrimary,
                    maxLines = 2,
                    modifier =
                    Modifier.padding(top = titleInset()).semantics {
                        heading()
                        if (spoken != null) contentDescription = spoken
                    },
                )
                Today()
            }
        },
        end = {
            // As wide as its place, which its own least does not hold back.
            Box(modifier = Modifier.testTag(TestTags.HOME_NOW), propagateMinConstraints = true) { end() }
        },
    )
}

// [start] and, where it shows anything, [end]. [end] stands beside [start] at the end of the row, [endWidth] wide, only
// where [start]'s lines keep their natural width beside it, and centres there on [start]'s words rather than on the
// room over the title's line ([titleInset]). Where they would wrap for it, as at a large font, or where no [endWidth]
// is given, as with one column of cards, [end] stands under [start] instead, across the row and [Spacing.group] apart,
// so that neither is squeezed: no word wraps for [end], and [end] has the room its words ask for.
@Composable
private fun WordsFirst(
    modifier: Modifier,
    endWidth: Dp?,
    start: @Composable () -> Unit,
    end: @Composable () -> Unit,
) {
    val inset = titleInset()
    Layout(contents = listOf(start, end), modifier = modifier) { (starts, ends), constraints ->
        val width = constraints.maxWidth
        val words = starts.single()
        val gap = Spacing.item.roundToPx()
        val shown = ends.singleOrNull()?.takeIf { it.maxIntrinsicWidth(constraints.maxHeight) > 0 }
        val natural = words.maxIntrinsicWidth(constraints.maxHeight)
        val beside = endWidth?.roundToPx()?.takeIf { shown != null && it + gap + natural <= width }
        val last = shown?.measure(Constraints.fixedWidth(beside ?: width))
        val first = words.measure(Constraints(maxWidth = beside?.let { width - it - gap } ?: width))
        when {
            last == null -> layout(width, first.height) { first.placeRelative(x = 0, y = 0) }
            beside != null -> {
                val top = inset.roundToPx()
                val content = maxOf(first.height - top, last.height)
                layout(width, top + content) {
                    first.placeRelative(x = 0, y = (content - (first.height - top)) / 2)
                    last.placeRelative(x = width - last.width, y = top + (content - last.height) / 2)
                }
            }
            else -> {
                val under = first.height + Spacing.group.roundToPx()
                layout(width, under + last.height) {
                    first.placeRelative(x = 0, y = 0)
                    last.placeRelative(x = 0, y = under)
                }
            }
        }
    }
}

// The day under the head's words, as the phone tells it, the month in short so that the line stays short beside the
// weather: "Saturday, 5 Dec".
@Composable
private fun Today() {
    val locale = LocalConfiguration.current.locales[0]
    val day = remember(locale) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY), locale) }
    Text(
        text = day.format(rememberToday(ZoneId.systemDefault())),
        style = Zuhause.type.body,
        colour = Zuhause.colours.textSecondary,
        maxLines = 2,
        modifier = Modifier.padding(top = Spacing.line),
    )
}

private const val FAVOURITES = "favourites"
private const val NEW_SECTION = "new_section"
private const val ROOMS = "rooms"
private const val OWN = "own"
private const val RESET = "reset"
private const val UPDATE = "update"
private const val WEATHER = "weather"

// Tiles to a row of Home's grid: what a larger card takes, with what it leaves empty of the row before it.

// The day as the phone's language writes it: its weekday in full, its day of the month and its month in short.
private const val DAY = "EEEEdMMM"
