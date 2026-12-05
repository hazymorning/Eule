package io.github.hazymorning.zuhause.room

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import io.github.hazymorning.zuhause.design.edit.EditHeader
import io.github.hazymorning.zuhause.design.edit.EditHint
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.RoomBar
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.room.RoomHero
import io.github.hazymorning.zuhause.design.room.RoomPower
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.fadingEdges
import io.github.hazymorning.zuhause.design.theme.seeThroughHeight
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.HiddenGrid
import io.github.hazymorning.zuhause.edit.HiddenPart
import io.github.hazymorning.zuhause.edit.HiddenSection
import io.github.hazymorning.zuhause.edit.RoomEdit
import io.github.hazymorning.zuhause.edit.SectionCards
import io.github.hazymorning.zuhause.edit.dragScrollArea
import io.github.hazymorning.zuhause.edit.formChoice
import io.github.hazymorning.zuhause.edit.rememberDragScroll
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
 * mode ([edit]), opened on Home and from there into the room by its sheet, the bar holds Undo and Done, under the head
 * stand what to do and the way to the room's name and picture, the cards move within their sections, a tap opens a
 * card's sheet, which can hide it, and the hidden cards show faintly under Hidden at the end, each opening its sheet as
 * well.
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
    val isRevealed by remember {
        derivedStateOf {
            val head = list.layoutInfo.visibleItemsInfo.firstOrNull()
            head == null || head.key != HERO || head.offset + head.size <= bar.intValue
        }
    }
    StatusBarOnPicture(isOnPicture = picture != null && !isRevealed && !edit.bar.isEditing)
    val isEditing = edit.bar.isEditing
    val allOff = rememberAllOff()
    val padding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + Spacing.pageEnd)
    val sections = state.sections.filter { section -> section.cards.any { !it.isHidden } }
    val media = sections.find { it.kind == SectionKind.Media }
    val byKey = state.sections.flatMap { it.cards }.associateBy { it.key }
    val opener = LocalPlayerOpener.current
    val openMusic = stringResource(R.string.room_open_music)
    val lights = sections.find { it.kind == SectionKind.Lighting }?.cards?.filter { !it.isHidden }.orEmpty()
    val shownCards = state.sections.flatMap { it.cards }.filter { !it.isHidden }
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
                    hasPower = canTurnOff(shownCards),
                    modifier = swipe,
                )
            }
            if (isEditing) item(key = EDIT_HINT) { EditHead(edit) }
            if (media != null) {
                // The room's first speaker; a room with TVs alone has nothing to open in Music.
                val speaker = media.cards.firstOrNull { !it.isHidden && opener.opensMusic(it.main) }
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
            if (isEditing) {
                hidden(byKey = byKey, onSend = onSend, onTap = edit.cards.onTap)
                item(key = EDIT) { EditActions(edit) }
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
        Crossfade(targetState = isEditing, animationSpec = Motion.fade(), label = "bar") { isEditBar ->
            if (isEditBar) {
                EditHeader(
                    title = stringResource(R.string.edit_heading),
                    canUndo = edit.bar.canUndo,
                    onUndo = edit.bar.onUndo,
                    onDone = edit.bar.onDone,
                    modifier = Modifier.onSizeChanged { bar.intValue = it.height },
                )
            } else {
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
                    modifier = Modifier.onSizeChanged { bar.intValue = it.height },
                )
            }
        }
    }
}

// The room's head, beside its power button where it [hasPower]; in edit mode a tap on it opens the room's sheet: its
// name, picture and more.
@Composable
private fun Hero(
    room: RoomSummary,
    name: String,
    picture: ImageBitmap?,
    edit: RoomEdit,
    hasPower: Boolean,
    modifier: Modifier,
) {
    Box(modifier) {
        RoomHero(
            name = name,
            picture = picture,
            line = roomLine(room, withHumidity = true).ifEmpty { null },
            hasPower = hasPower,
            isUnderBar = edit.bar.isEditing,
        )
        if (edit.bar.isEditing) {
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
    val isEditing = edit.bar.isEditing
    item(key = section.kind.name) {
        SectionHeader(
            title = stringResource(section.kind.title),
            action = action,
            onAction = onAction,
            isActionMuted = isActionMuted,
            modifier =
            Modifier.padding(
                start = Spacing.page,
                end = Spacing.page,
                top = Spacing.section,
                bottom = Spacing.sectionTitle,
            ),
            end =
            formChoice(isEditing = isEditing, form = section.form) { form ->
                edit.onForm(section.kind.sectionOf(room.id), form)
            },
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

// A section's cards that are not hidden, in its form: as a grid small ones two to a row and wide ones across it, as a
// row every one a tile.
@Composable
private fun Cards(section: RoomSection, room: RoomParts) {
    val byKey = room.byKey
    val edit = room.edit
    SectionCards(
        form = section.form,
        items = section.cards.filter { !it.isHidden }.map { it.key },
        rowWidth = room.columns.column,
        edit = GridEdit(bar = edit.bar, actions = edit.cards, label = { byKey[it]?.name.orEmpty() }, scroll = room.scroll),
        isWide = { byKey[it]?.isWide == true },
    ) { key, form ->
        byKey[key]?.let { card ->
            RoomCard(card = card, onSend = room.onSend, isEditing = edit.bar.isEditing, isTile = form == SectionForm.Row)
        }
    }
}

// The hidden cards, last in edit mode while there is any: faint, each opening its sheet ([onTap]), which shows it
// again. [byKey] holds every card of the room.
private fun LazyListScope.hidden(
    byKey: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    onTap: (CardKey) -> Unit,
) {
    val cards = byKey.values.filter { it.isHidden }.map { it.key }
    if (cards.isEmpty()) return
    item(key = HIDDEN) {
        RoomHidden(
            cards = cards,
            byKey = byKey,
            onSend = onSend,
            onTap = onTap,
            modifier = Modifier.animateItem(fadeInSpec = Motion.fade(), fadeOutSpec = Motion.fade()),
        )
    }
}

@Composable
private fun RoomHidden(
    cards: List<CardKey>,
    byKey: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    onTap: (CardKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    HiddenSection(modifier = modifier.padding(start = Spacing.page, end = Spacing.page, top = Spacing.section)) {
        HiddenPart(isShown = cards.isNotEmpty()) {
            HiddenGrid(
                items = cards,
                isWide = { byKey[it]?.isWide == true },
                label = { byKey[it]?.name.orEmpty() },
                onTap = onTap,
                shape = RoundedCornerShape(Radii.card),
            ) { key -> byKey[key]?.let { RoomCard(card = it, onSend = onSend, isEditing = false) } }
        }
    }
}

// Under the head in edit mode: what to do, and the way to the room's own name and picture.
@Composable
private fun EditHead(edit: RoomEdit) {
    Column(
        modifier = Modifier.padding(start = Spacing.page, end = Spacing.page, top = Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        EditHint(text = stringResource(R.string.edit_hint))
        WideButton(text = stringResource(R.string.edit_room_change), onTap = edit.onRoom, isQuiet = true)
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

@Composable
private fun EditActions(edit: RoomEdit) {
    Column(
        modifier = Modifier.padding(start = Spacing.page, end = Spacing.page, top = Spacing.section),
        verticalArrangement = Arrangement.spacedBy(Spacing.grid),
    ) {
        WideButton(text = stringResource(R.string.edit_add_card), onTap = edit.onAddCard)
        WideButton(text = stringResource(R.string.edit_reset_room), onTap = edit.onReset, isQuiet = true)
    }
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

@get:StringRes
private val SectionKind.title: Int
    get() =
        when (this) {
            SectionKind.Lighting -> R.string.room_section_lighting
            SectionKind.Media -> R.string.room_section_media
            SectionKind.ClimateAndShading -> R.string.room_section_climate
            SectionKind.Scenes -> R.string.room_section_scenes
            SectionKind.SecurityAndSensors -> R.string.room_section_security
            SectionKind.Other -> R.string.room_section_other
        }

private const val HERO = "hero"
private const val EMPTY = "empty"
private const val HIDDEN = "hidden"
private const val EDIT = "edit"
private const val EDIT_HINT = "edit_hint"
