package io.github.hazymorning.zuhause.room

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.AllOffNote
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.canTurnOff
import io.github.hazymorning.zuhause.card.litLights
import io.github.hazymorning.zuhause.card.rememberAllOff
import io.github.hazymorning.zuhause.card.roomOff
import io.github.hazymorning.zuhause.card.switchAll
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.card.pageColumns
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.RoomBar
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.room.RoomChange
import io.github.hazymorning.zuhause.design.room.RoomHero
import io.github.hazymorning.zuhause.design.room.RoomPower
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.fadingEdges
import io.github.hazymorning.zuhause.design.theme.seeThroughHeight
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.RoomEdit
import io.github.hazymorning.zuhause.edit.SectionCards
import io.github.hazymorning.zuhause.edit.dragScrollArea
import io.github.hazymorning.zuhause.edit.rememberDragScroll
import io.github.hazymorning.zuhause.edit.sectionPencil
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.media.LocalPlayerOpener

/**
 * A room: its head (its picture fading into the page, or its name alone), then its media and its cards in sections; the
 * heading of its media opens its first speaker in Music, and the heading of its lights switches them all off, or all
 * on, as Lights does for each room. The room has no back button, as Back is the phone's own: at its top stands only,
 * while anything in the room is on, a power button at the end, which turns it all off and whose note can undo that;
 * once the head has scrolled away, an opaque bar comes in behind it with the room's name at its start. While the picture
 * lies under the status bar, the clock and icons turn white. [contentPadding] keeps the last cards clear of what is
 * docked at the bottom; [swipe] is what a sideways swipe on the head does, such as moving to the next room. In edit
 * mode ([edit]) the room stays as it is: a pencil stands for the power button and opens what changes the room itself,
 * its name and picture, as a tap on the head does; a pencil stands in each heading for its action and opens what
 * changes the section; the cards wear grips and move within their sections, a tap opens a card's sheet, and Reset
 * stands last.
 */
@Composable
fun RoomScreen(
    state: RoomUiState,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    swipe: Modifier = Modifier,
    edit: RoomEdit = RoomEdit(),
) {
    val room = state.summary
    val name = roomName(room)
    val list = rememberLazyListState()
    val scroll = rememberDragScroll(list)
    val bar = remember { mutableIntStateOf(0) }
    val picture = rememberRoomPicture(room, isLarge = true)
    // Before the list's first layout its head is where the list stands: at its top for a room just opened, so that the
    // bar does not show for a moment and fade away.
    val isRevealed by remember {
        derivedStateOf {
            val head = list.layoutInfo.visibleItemsInfo.firstOrNull()
            if (head == null) {
                list.firstVisibleItemIndex > 0
            } else {
                head.key != HERO || head.offset + head.size <= bar.intValue
            }
        }
    }
    StatusBarOnPicture(isOnPicture = picture != null && !isRevealed)
    val isEditing = edit.isEditing
    val allOff = rememberAllOff()
    val padding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + Spacing.pageEnd)
    val sections = state.sections
    val media = sections.find { it.kind == SectionKind.Media }
    val byKey = sections.flatMap { it.cards }.associateBy { it.key }
    val opener = LocalPlayerOpener.current
    val openMusic = stringResource(R.string.room_open_music)
    val lights = sections.find { it.kind == SectionKind.Lighting }?.cards.orEmpty()
    val shownCards = state.cards
    val off = roomOff(shownCards)
    val turnOff = stringResource(R.string.room_turn_off, name)
    val allLights = stringResource(if (litLights(lights).isEmpty()) R.string.lights_all_on else R.string.lights_all_off)
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(Zuhause.colours.bg)
            .semantics { paneTitle = name },
    ) {
        val density = LocalDensity.current
        val parts =
            RoomParts(
                id = room.id,
                byKey = byKey,
                columns = pageColumns(maxWidth),
                onSend = onSend,
                edit = edit,
                scroll = scroll,
            )
        val reveal by animateFloatAsState(if (isRevealed) 1f else 0f, Motion.state(), label = "reveal")
        LazyColumn(
            state = list,
            // A card being moved scrolls the list once it nears the bar, which covers the list's top. What scrolls
            // fades out under the bar once it is opaque, and above the dock, under whose docked player it stays in
            // sight, blurred.
            modifier =
            Modifier
                .fillMaxSize()
                .dragScrollArea(scroll, contentPadding) { bar.intValue }
                .fadingEdges(
                    top = with(density) { bar.intValue.toDp() },
                    bottom = (contentPadding.calculateBottomPadding() - seeThroughHeight()).coerceAtLeast(0.dp),
                    topShown = { reveal },
                ),
            contentPadding = padding,
        ) {
            item(key = HERO) {
                Hero(
                    room = room,
                    name = name,
                    picture = picture,
                    edit = edit,
                    hasButton = isEditing || canTurnOff(shownCards),
                    modifier = swipe,
                )
            }
            if (media != null) {
                // The room's first speaker; a room with TVs alone has nothing to open in Music.
                val speaker = media.cards.firstOrNull { opener.opensMusic(it.main) }
                section(
                    section = media,
                    room = parts,
                    action = openMusic.takeIf { speaker != null && !isEditing },
                    onAction = { speaker?.let { opener.openMusic(it.main) } },
                    // It leads to another view, as Home's actions do, where the lights' one switches them.
                    isActionMuted = true,
                )
            }
            if (sections.isEmpty()) item(key = EMPTY) { Empty() }
            sections.filter { it != media }.forEach { shown ->
                section(
                    section = shown,
                    room = parts,
                    action = allLights.takeIf { shown.kind == SectionKind.Lighting && !isEditing },
                    onAction = { allOff.switchAll(lights, room.subjects, onSend) },
                )
            }
            if (isEditing) item(key = RESET) { Reset(edit) }
        }
        AllOffNote(
            allOff = allOff,
            onSend = onSend,
            modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding() + Spacing.s),
        )
        RoomBar(
            name = name,
            isRevealed = isRevealed,
            line = roomMeasures(room),
            isOnPicture = picture != null,
            power =
            RoomPower(
                description = turnOff,
                state = stringResource(if (off?.isActive == true) R.string.card_on else R.string.card_off),
                onTurnOff = off?.let { shown -> { allOff.turnOffRoom(name, shown, room.subjects, onSend) } },
                isActive = off?.isActive == true,
                isPending = off?.isPending == true,
            ).takeIf { canTurnOff(shownCards) },
            change =
            RoomChange(description = stringResource(R.string.edit_change_action), onChange = edit.onRoom)
                .takeIf { isEditing },
            modifier = Modifier.onSizeChanged { bar.intValue = it.height },
        )
    }
}

// The room's head, beside the bar's button where it [hasButton]; in edit mode a tap on it opens the room's sheet, its
// name and picture, as the bar's pencil does.
@Composable
private fun Hero(
    room: RoomSummary,
    name: String,
    picture: ImageBitmap?,
    edit: RoomEdit,
    hasButton: Boolean,
    modifier: Modifier,
) {
    Box(modifier) {
        RoomHero(
            name = name,
            picture = picture,
            line = roomLine(room, withHumidity = true).ifEmpty { null },
            hasButton = hasButton,
        )
        if (edit.isEditing) {
            Box(
                Modifier.matchParentSize().clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = stringResource(R.string.edit_change_action),
                    onClick = edit.onRoom,
                ),
            )
        }
    }
}

private fun LazyListScope.section(
    section: RoomSection,
    room: RoomParts,
    action: String? = null,
    onAction: () -> Unit = {},
    isActionMuted: Boolean = false,
) {
    val edit = room.edit
    val isEditing = edit.isEditing
    item(key = section.kind.name) {
        SectionHeader(
            title = stringResource(section.kind.title),
            // In edit mode the pencil stands for the heading's action.
            action = action.takeIf { !isEditing },
            onAction = onAction,
            isActionMuted = isActionMuted,
            modifier =
            Modifier.padding(
                start = Spacing.page,
                end = Spacing.page,
                top = Spacing.section,
                bottom = Spacing.sectionTitle,
            ),
            end = sectionPencil(isEditing = isEditing) { edit.onSection(section.kind.sectionOf(room.id)) },
        )
    }
    item(key = "${section.kind.name}/cards") { Cards(section = section, room = room) }
}

// What a room's sections are drawn from: the room, every card of it by its key, so that one on its way out still
// shows as it fades, the columns its rows share, and edit mode.
private class RoomParts(
    val id: RoomId,
    val byKey: Map<CardKey, CardUiState>,
    val columns: Columns,
    val onSend: SendCommand,
    val edit: RoomEdit,
    val scroll: DragScroll,
)

// A section's cards in its form: as a grid small ones two to a row and wide ones across it, as a row every one a
// tile.
@Composable
private fun Cards(section: RoomSection, room: RoomParts) {
    val byKey = room.byKey
    val edit = room.edit
    SectionCards(
        form = section.form,
        items = section.cards.map { it.key },
        rowWidth = room.columns.column,
        edit =
        GridEdit(
            isEditing = edit.isEditing,
            actions = edit.cards,
            label = { byKey[it]?.name.orEmpty() },
            scroll = room.scroll,
        ),
        isWide = { byKey[it]?.isWide == true },
    ) { key, form ->
        byKey[key]?.let { card ->
            RoomCard(card = card, onSend = room.onSend, isEditing = edit.isEditing, isTile = form == SectionForm.Row)
        }
    }
}

// A card of the room in its own size, or, in a row ([isTile]), as the tile every card of a row is.
@Composable
private fun RoomCard(card: CardUiState, onSend: SendCommand, isEditing: Boolean, isTile: Boolean = false) {
    Card(
        card = card,
        onSend = { command, isUse -> onSend(command, card.subjects, isUse) },
        isWide = card.isWide && !isTile,
        hasVolume = card.size == CardSize.Large && !isTile,
        isEditing = isEditing,
    )
}

private val CardUiState.isWide: Boolean get() = size != CardSize.Small

// Last in edit mode: back to what the room shows by itself.
@Composable
private fun Reset(edit: RoomEdit) {
    WideButton(
        text = stringResource(R.string.edit_reset_room),
        onTap = edit.onReset,
        isQuiet = true,
        modifier = Modifier.padding(start = Spacing.page, end = Spacing.page, top = Spacing.section),
    )
}

@Composable
private fun Empty() {
    MessageState(
        glyph = Glyph.Home,
        title = stringResource(R.string.room_empty_title),
        message = stringResource(R.string.room_empty_message),
        modifier = Modifier.padding(vertical = Spacing.xxxl),
    )
}

private const val HERO = "hero"
private const val EMPTY = "empty"
private const val RESET = "reset"
