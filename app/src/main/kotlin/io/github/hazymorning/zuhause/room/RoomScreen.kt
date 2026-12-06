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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.AllOff
import io.github.hazymorning.zuhause.card.AllOffNote
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.canTurnOff
import io.github.hazymorning.zuhause.card.isWide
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
import io.github.hazymorning.zuhause.edit.CardTransfer
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.HeldSectionScroll
import io.github.hazymorning.zuhause.edit.LocalCardTransfer
import io.github.hazymorning.zuhause.edit.RoomEdit
import io.github.hazymorning.zuhause.edit.SectionCards
import io.github.hazymorning.zuhause.edit.SectionDrag
import io.github.hazymorning.zuhause.edit.arrangedHeading
import io.github.hazymorning.zuhause.edit.dragScrollArea
import io.github.hazymorning.zuhause.edit.foldedBy
import io.github.hazymorning.zuhause.edit.rememberDragScroll
import io.github.hazymorning.zuhause.edit.rememberSectionDrag
import io.github.hazymorning.zuhause.edit.sectionGrip
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.layout.GroupId
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.media.LocalPlayerOpener
import io.github.hazymorning.zuhause.media.PlayerOpener

/**
 * A room: its head (its picture fading into the page, or its name alone), then its sections in their order, each a
 * heading over its cards; the heading of a section of players opens its first speaker in Music, and the heading of a
 * section of lights switches them all off, or all on, as Lights does for each room. The room has no back button, as
 * Back is the phone's own: at its top stands only, while anything in the room is on, a power button at the end, which
 * turns it all off and whose note can undo that; once the head has scrolled away, an opaque bar comes in behind it with
 * the room's name at its start. While the picture lies under the status bar, the clock and icons turn white.
 * [contentPadding] keeps the last cards clear of what is docked at the bottom; [swipe] is what a sideways swipe on the
 * head does, such as moving to the next room. In edit mode ([edit]) the room stays as it is, its empty sections shown
 * to be filled: a pencil stands for the power button and opens what changes the room itself, its name and picture, as
 * a tap on the head does; a heading wears a grip by which its section is moved, and a tap on it opens what changes the
 * section; the cards wear grips and move within their sections and from one into another, a tap opens a card's sheet,
 * and Reset stands last.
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
    // Edit mode shows every section, to be filled or moved; outside it only those that hold something.
    val sections = if (isEditing) state.sections else state.sections.filter { it.cards.isNotEmpty() }
    val byGroup = sections.associateBy { it.group }
    val byKey = state.sections.flatMap { it.cards }.associateBy { it.key }
    val shownCards = state.cards
    val off = roomOff(shownCards)
    val turnOff = stringResource(R.string.room_turn_off, name)
    val drag = rememberSectionDrag<GroupId>(scroll)
    val order = drag.shown(sections.map { it.group })
    val currentEdit by rememberUpdatedState(edit)
    SideEffect {
        drag.itemKey = ::headingKey
        drag.indexOf = { group -> FIRST_SECTION + 2 * order.indexOf(group) }
        drag.onMove = { group, before, _ -> currentEdit.onMoveSection(group, before) }
    }
    val transfer = remember {
        CardTransfer { card, _, section, before, _ ->
            currentEdit.onMoveCard(card as CardKey, section as GroupId, before as CardKey?)
        }
    }
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(Zuhause.colours.bg)
            .semantics { paneTitle = name },
    ) {
        val density = LocalDensity.current
        val parts =
            RoomParts(
                byKey = byKey,
                columns = pageColumns(maxWidth),
                onSend = onSend,
                edit = edit,
                scroll = scroll,
                drag = drag,
                allOff = allOff,
                opener = LocalPlayerOpener.current,
                subjects = room.subjects,
            )
        val reveal by animateFloatAsState(if (isRevealed) 1f else 0f, Motion.state(), label = "reveal")
        HeldSectionScroll(drag)
        CompositionLocalProvider(LocalCardTransfer provides transfer) {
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
                if (sections.isEmpty()) item(key = EMPTY) { Empty() }
                order.forEach { group -> byGroup[group]?.let { section(section = it, room = parts) } }
                if (isEditing) item(key = RESET) { Reset(edit) }
            }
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

// A section: its heading, which moves the section in edit mode, then its cards, which fold away while a section is
// held.
private fun LazyListScope.section(section: RoomSection, room: RoomParts) {
    val group = section.group
    val drag = room.drag
    val edit = room.edit
    item(key = headingKey(group), contentType = HEADING) {
        val action = headingAction(section, room).takeIf { !edit.isEditing }
        SectionHeader(
            title = sectionName(section),
            action = action?.text,
            onAction = action?.onAction ?: {},
            isActionMuted = action?.isMuted == true,
            modifier =
            Modifier
                .animateItem(
                    fadeInSpec = Motion.fade(),
                    placementSpec = Motion.reorder<IntOffset>().takeIf { !drag.isLifted(group) },
                    fadeOutSpec = Motion.fade(),
                ).padding(horizontal = Spacing.page)
                .padding(top = Spacing.section, bottom = Spacing.sectionTitle)
                .arrangedHeading(drag = drag, key = group, isEditing = edit.isEditing) {
                    edit.onSection(Section.Group(group))
                },
            end = sectionGrip(isEditing = edit.isEditing),
        )
    }
    item(key = "${group.value}/cards", contentType = CARDS) {
        Cards(
            section = section,
            room = room,
            modifier =
            Modifier
                .animateItem(
                    fadeInSpec = Motion.fade(),
                    placementSpec = Motion.reorder<IntOffset>().takeIf { !drag.isLifted(group) },
                    fadeOutSpec = Motion.fade(),
                ).foldedBy(drag),
        )
    }
}

// What a section's heading offers outside edit mode: a section of players opens its first speaker in Music, leading to
// another view, as Home's actions do; one of lights switches them all off, or all on.
@Composable
private fun headingAction(section: RoomSection, room: RoomParts): HeadingAction? {
    val cards = section.cards
    val speaker = cards.firstOrNull { room.opener.opensMusic(it.main) }
    return when {
        cards.isEmpty() -> {
            null
        }

        cards.all { it.type == CardType.Media } -> {
            speaker?.let { player ->
                HeadingAction(text = stringResource(R.string.room_open_music), isMuted = true) {
                    room.opener.openMusic(player.main)
                }
            }
        }

        cards.all { it.type == CardType.Light } -> {
            val words = if (litLights(cards).isEmpty()) R.string.lights_all_on else R.string.lights_all_off
            HeadingAction(text = stringResource(words), isMuted = false) {
                room.allOff.switchAll(cards, room.subjects, room.onSend)
            }
        }

        else -> {
            null
        }
    }
}

// A heading's action: its words, whether it leads elsewhere rather than acting ([isMuted]), and what it does.
private class HeadingAction(val text: String, val isMuted: Boolean, val onAction: () -> Unit)

// What a room's sections are drawn from: every card of the room by its key, so that one on its way out still shows as
// it fades, the columns its rows share, edit mode with the way sections are moved, and what the headings' actions
// reach.
private class RoomParts(
    val byKey: Map<CardKey, CardUiState>,
    val columns: Columns,
    val onSend: SendCommand,
    val edit: RoomEdit,
    val scroll: DragScroll,
    val drag: SectionDrag<GroupId>,
    val allOff: AllOff,
    val opener: PlayerOpener,
    val subjects: List<LayoutKey>,
)

// A section's cards in its form: as a grid small ones two to a row and wide ones across it, as a row every one a
// tile. In edit mode a card can be carried into another section, and one of another carried into it.
@Composable
private fun Cards(section: RoomSection, room: RoomParts, modifier: Modifier) {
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
            zone = section.group,
        ),
        modifier = modifier,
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

// The key of a section's heading among the list's items.
private fun headingKey(group: GroupId): String = group.value

private const val HERO = "hero"
private const val EMPTY = "empty"
private const val RESET = "reset"
private const val HEADING = "heading"
private const val CARDS = "cards"

// The index of the first section's heading in the list, after the head.
private const val FIRST_SECTION = 1
