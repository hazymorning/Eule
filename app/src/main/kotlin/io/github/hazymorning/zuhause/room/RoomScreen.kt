package io.github.hazymorning.zuhause.room

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.AllOff
import io.github.hazymorning.zuhause.card.AllOffNote
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.rememberAllOff
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.card.fractionOf
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.control.rememberSliderValue
import io.github.hazymorning.zuhause.design.edit.EditHeader
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.RoomBar
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.room.RoomHero
import io.github.hazymorning.zuhause.design.room.RoomLightCard
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.RemovedGrid
import io.github.hazymorning.zuhause.edit.RemovedPart
import io.github.hazymorning.zuhause.edit.RemovedSection
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.edit.RoomEdit
import io.github.hazymorning.zuhause.edit.dragScrollArea
import io.github.hazymorning.zuhause.edit.longPressToEdit
import io.github.hazymorning.zuhause.edit.rememberDragScroll
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * A room: its head (its picture fading into the page, or its name alone), then its media, the light card of all its
 * lights, and its cards in sections. One back button stays at the top left all the while, so a tap on it always
 * leads back; once the head has scrolled away, an opaque bar comes in behind it with the room's name and light switch.
 * While the picture lies under the status bar, the clock and icons turn white. [contentPadding] keeps the last cards
 * clear of what is docked at the bottom; [swipe] is what a sideways swipe on the head does, such as moving to the next
 * room. A long press opens edit mode ([edit]): the bar holds Undo and Done, the cards move within their sections and
 * their badges hide them, a tap changes a card or the room, and the hidden cards show faintly under Removed at the end.
 */
@Composable
fun RoomScreen(
    state: RoomUiState,
    onBack: () -> Unit,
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
    val picture = rememberRoomPicture(room)
    val isRevealed by remember {
        derivedStateOf {
            val head = list.layoutInfo.visibleItemsInfo.firstOrNull()
            head == null || head.key != HERO || head.offset + head.size <= bar.intValue
        }
    }
    StatusBarOnPicture(isOnPicture = picture != null && !isRevealed && !edit.bar.isEditing)
    val isEditing = edit.bar.isEditing
    val allOff = rememberAllOff()
    val padding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + Spacing.section)
    val sections = state.sections.filter { section -> section.cards.any { !it.isHidden } }
    val media = sections.find { it.kind == SectionKind.Media }
    val byKey = state.sections.flatMap { it.cards }.associateBy { it.key }
    val sheets = LocalSheets.current
    val groupAndSource = stringResource(R.string.room_group_and_source)
    Box(
        modifier
            .fillMaxSize()
            .background(Zuhause.colours.canvas)
            .semantics { paneTitle = name }
            .longPressToEdit(isEditing, edit.bar.onEdit),
    ) {
        LazyColumn(
            state = list,
            // A card being moved scrolls the list once it nears the bar, which covers the list's top.
            modifier = Modifier.fillMaxSize().dragScrollArea(scroll, padding) { bar.intValue },
            contentPadding = padding,
        ) {
            item(key = HERO) {
                Hero(room = room, name = name, picture = picture, edit = edit, modifier = swipe)
            }
            if (media != null) {
                val first = media.cards.firstOrNull { !it.isHidden }
                section(
                    section = media,
                    byKey = byKey,
                    onSend = onSend,
                    edit = edit,
                    scroll = scroll,
                    action = groupAndSource.takeIf { first != null && !isEditing },
                    onAction = { first?.let { sheets.open(SheetKey.Player(it.main)) } },
                )
            }
            if (room.dimmableLights.isNotEmpty()) {
                item(key = LIGHT) { LightCard(room = room, onSend = onSend, allOff = allOff, isEditing = isEditing) }
            }
            if (sections.isEmpty()) item(key = EMPTY) { Empty() }
            sections.filter { it != media }.forEach {
                section(section = it, byKey = byKey, onSend = onSend, edit = edit, scroll = scroll)
            }
            if (isEditing) {
                removed(byKey = byKey, onSend = onSend, onRestore = edit.onRestore)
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
                    onBack = onBack,
                )
            } else {
                RoomBar(
                    name = name,
                    onBack = onBack,
                    isRevealed = isRevealed,
                    isOnPicture = picture != null,
                    light = roomLight(room, onSend),
                    modifier = Modifier.onSizeChanged { bar.intValue = it.height },
                )
            }
        }
    }
}

// The room's head; in edit mode a tap on it opens the room's sheet: its name, picture and more.
@Composable
private fun Hero(room: RoomSummary, name: String, picture: ImageBitmap?, edit: RoomEdit, modifier: Modifier) {
    Box(modifier) {
        RoomHero(name = name, picture = picture, line = roomLine(room, withHumidity = true).ifEmpty { null })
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

// The light card of all the room's lights; in edit mode nothing in the room is switched while it is arranged.
@Composable
private fun LightCard(room: RoomSummary, onSend: SendCommand, allOff: AllOff, isEditing: Boolean) {
    Box {
        LightLevel(room, onSend, allOff)
        if (isEditing) Box(Modifier.matchParentSize().then(stillInEditMode))
    }
}

// The brightness of the room's lights: they follow the finger at most every `Timing.brightnessInterval`, and the
// value where it lifts is sent once, as the use.
@Composable
private fun LightLevel(room: RoomSummary, onSend: SendCommand, allOff: AllOff) {
    val send = { fraction: Float, isUse: Boolean -> onSend(room.brightness(percentOf(fraction)), room.subjects, isUse) }
    val brightness =
        key(room.id) {
            rememberSliderValue(
                reported = fractionOf(room.brightness ?: 0),
                commit = { send(it, true) },
                preview = { send(it, false) },
            )
        }
    RoomLightCard(
        count = lightCount(room, percentOf(brightness.value)),
        isAnyOn = room.isLightOn,
        onAll = { on ->
            if (on) onSend(Command.TurnOn(room.lights), room.subjects, true) else allOff.turnOff(room.lit, room.subjects, onSend)
        },
        level =
        CardLevel(
            value = brightness.value,
            valueText = Formats.percentage(percentOf(brightness.value), LocalConfiguration.current.locales[0]),
            onChange = brightness::change,
            onChangeFinished = brightness::finish,
        ),
        modifier = Modifier.padding(start = Spacing.page, end = Spacing.page, top = Spacing.section),
    )
}

private fun LazyListScope.section(
    section: RoomSection,
    byKey: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    edit: RoomEdit,
    scroll: DragScroll,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    item(key = section.kind.name) {
        SectionHeader(
            title = stringResource(section.kind.title),
            action = action,
            onAction = onAction,
            modifier =
            Modifier.padding(
                start = Spacing.page,
                end = Spacing.page,
                top = Spacing.section,
                bottom = Spacing.sectionTitle,
            ),
        )
    }
    item(key = "${section.kind.name}/cards") {
        SectionCards(section = section, byKey = byKey, onSend = onSend, edit = edit, scroll = scroll)
    }
}

// A section's cards that are not hidden: small ones two to a row, wide ones across it. [byKey] holds every card of
// the room, so that one on its way out still shows as it fades.
@Composable
private fun SectionCards(
    section: RoomSection,
    byKey: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    edit: RoomEdit,
    scroll: DragScroll,
) {
    ReorderGrid(
        items = section.cards.filter { !it.isHidden }.map { it.key },
        isWide = { byKey[it]?.isWide == true },
        edit =
        GridEdit(
            bar = edit.bar,
            actions = edit.cards,
            label = { byKey[it]?.name.orEmpty() },
            scroll = scroll,
        ),
        shape = RoundedCornerShape(Radii.card),
        modifier = Modifier.padding(horizontal = Spacing.page),
    ) { key -> byKey[key]?.let { RoomCard(card = it, onSend = onSend, isEditing = edit.bar.isEditing) } }
}

// The hidden cards, last in edit mode while there is any: faint, each with a plus that shows it again. [byKey] holds
// every card of the room.
private fun LazyListScope.removed(
    byKey: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    onRestore: (CardKey) -> Unit,
) {
    val cards = byKey.values.filter { it.isHidden }.map { it.key }
    if (cards.isEmpty()) return
    item(key = REMOVED) {
        RoomRemoved(
            cards = cards,
            byKey = byKey,
            onSend = onSend,
            onRestore = onRestore,
            modifier = Modifier.animateItem(fadeInSpec = Motion.fade(), fadeOutSpec = Motion.fade()),
        )
    }
}

@Composable
private fun RoomRemoved(
    cards: List<CardKey>,
    byKey: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    onRestore: (CardKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    RemovedSection(modifier = modifier.padding(start = Spacing.page, end = Spacing.page, top = Spacing.section)) {
        RemovedPart(isShown = cards.isNotEmpty()) {
            RemovedGrid(
                items = cards,
                isWide = { byKey[it]?.isWide == true },
                label = { byKey[it]?.name.orEmpty() },
                onRestore = onRestore,
                shape = RoundedCornerShape(Radii.card),
            ) { key -> byKey[key]?.let { RoomCard(card = it, onSend = onSend, isEditing = false) } }
        }
    }
}

@Composable
private fun RoomCard(card: CardUiState, onSend: SendCommand, isEditing: Boolean) {
    Card(
        card = card,
        onSend = { command, isUse -> onSend(command, card.subjects, isUse) },
        isWide = card.isWide,
        hasVolume = card.size == CardSize.Large,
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

// In edit mode the room's light card takes no touch.
private val stillInEditMode =
    Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent()
        }
    }

private const val HERO = "hero"
private const val LIGHT = "light"
private const val EMPTY = "empty"
private const val REMOVED = "removed"
private const val EDIT = "edit"
