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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.card.fractionOf
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.control.rememberSliderValue
import io.github.hazymorning.zuhause.design.edit.EditHeader
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.RoomHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.room.RoomHero
import io.github.hazymorning.zuhause.design.room.RoomLightCard
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.edit.RoomEdit
import io.github.hazymorning.zuhause.edit.dragScrollArea
import io.github.hazymorning.zuhause.edit.longPressToEdit
import io.github.hazymorning.zuhause.edit.rememberDragScroll
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.layout.CardSize

/**
 * A room: the hero with its picture or tone, the light card of all its lights, then its cards in sections. Once the
 * hero has scrolled under the header, the header shows the room's name and light switch. [contentPadding] keeps the
 * last cards clear of what floats at the bottom. A long press opens edit mode ([edit]): the header holds Undo and
 * Done, the cards move within their sections, the hidden ones show faintly, and a tap changes a card or the room.
 */
@Composable
fun RoomScreen(
    state: RoomUiState,
    onBack: () -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    edit: RoomEdit = RoomEdit(),
) {
    val room = state.summary
    val name = roomName(room)
    val list = rememberLazyListState()
    val scroll = rememberDragScroll(list)
    val header = remember { mutableIntStateOf(0) }
    val isRevealed by remember {
        derivedStateOf {
            val hero = list.layoutInfo.visibleItemsInfo.firstOrNull()
            hero == null || hero.key != HERO || hero.offset + hero.size <= header.intValue
        }
    }
    val isEditing = edit.bar.isEditing
    val padding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + Spacing.section)
    val sections = state.sections.shownIn(isEditing)
    Box(
        modifier
            .fillMaxSize()
            .background(Zuhause.colours.canvas)
            .semantics { paneTitle = name }
            .longPressToEdit(isEditing, edit.bar.onEdit),
    ) {
        LazyColumn(
            state = list,
            // A card being moved scrolls the list once it nears the header, which covers the list's top.
            modifier = Modifier.fillMaxSize().dragScrollArea(scroll, padding) { header.intValue },
            contentPadding = padding,
        ) {
            item(key = HERO) { Hero(room = room, name = name, onBack = onBack, edit = edit) }
            if (room.dimmableLights.isNotEmpty()) item(key = LIGHT) { LightCard(room, onSend, isEditing) }
            if (sections.isEmpty()) item(key = EMPTY) { Empty() }
            sections.forEach { section(section = it, onSend = onSend, edit = edit, scroll = scroll) }
            if (isEditing) item(key = EDIT) { EditActions(edit) }
        }
        Crossfade(targetState = isEditing, animationSpec = Motion.fade(), label = "header") { isEditHeader ->
            if (isEditHeader) {
                EditHeader(
                    title = stringResource(R.string.edit_room_heading),
                    canUndo = edit.bar.canUndo,
                    onUndo = edit.bar.onUndo,
                    onDone = edit.bar.onDone,
                    modifier = Modifier.onSizeChanged { header.intValue = it.height },
                    onBack = onBack,
                )
            } else {
                RoomHeader(
                    name = name,
                    onBack = onBack,
                    isRevealed = isRevealed,
                    light = roomLight(room, onSend),
                    modifier = Modifier.onSizeChanged { header.intValue = it.height },
                )
            }
        }
    }
}

// The room's head; in edit mode a tap on it opens the room's sheet: its name, picture and more.
@Composable
private fun Hero(room: RoomSummary, name: String, onBack: () -> Unit, edit: RoomEdit) {
    Box {
        RoomHero(
            name = name,
            tone = room.tone,
            onBack = onBack,
            picture = rememberRoomPicture(room),
            floor = room.floor,
            climate = roomLine(room, withHumidity = true).ifEmpty { null },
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

// The light card of all the room's lights; in edit mode nothing in the room is switched while it is arranged.
@Composable
private fun LightCard(room: RoomSummary, onSend: SendCommand, isEditing: Boolean) {
    Box {
        LightLevel(room, onSend)
        if (isEditing) Box(Modifier.matchParentSize().then(stillInEditMode))
    }
}

// The brightness of the room's lights: they follow the finger at most every `Timing.brightnessInterval`, and the
// value where it lifts is sent once, as the use.
@Composable
private fun LightLevel(room: RoomSummary, onSend: SendCommand) {
    val send = { fraction: Float, isUse: Boolean -> onSend(room.brightness(percentOf(fraction)), room.subjects, isUse) }
    val brightness =
        key(room.id) {
            rememberSliderValue(
                reported = fractionOf(room.brightness ?: 0),
                commit = { send(it, true) },
                preview = { send(it, false) },
            )
        }
    val isEmpty = !room.isLightOn && !brightness.isHeld
    RoomLightCard(
        count = lightsLine(room),
        isAnyOn = room.isLightOn,
        onAllOff = { onSend(Command.TurnOff(room.lights), room.subjects, true) },
        level =
        CardLevel(
            value = brightness.value,
            valueText =
            if (isEmpty) {
                stringResource(R.string.card_off)
            } else {
                Formats.percentage(percentOf(brightness.value), LocalConfiguration.current.locales[0])
            },
            onChange = brightness::change,
            onChangeFinished = brightness::finish,
            isEmpty = isEmpty,
        ),
        modifier = Modifier.padding(start = Spacing.page, end = Spacing.page, top = Spacing.card),
    )
}

// The sections as shown: in edit mode with their hidden cards, else without them, and only those left with a card.
private fun List<RoomSection>.shownIn(isEditing: Boolean): List<RoomSection> =
    map { section -> if (isEditing) section else section.copy(cards = section.cards.filter { !it.isHidden }) }
        .filter { it.cards.isNotEmpty() }

private fun LazyListScope.section(section: RoomSection, onSend: SendCommand, edit: RoomEdit, scroll: DragScroll) {
    item(key = section.kind.name) {
        SectionHeader(
            title = stringResource(section.kind.title),
            modifier =
            Modifier.padding(
                start = Spacing.page,
                end = Spacing.page,
                top = Spacing.section,
                bottom = Spacing.sectionHeader,
            ),
        )
    }
    item(key = "${section.kind.name}/cards") {
        SectionCards(section = section, onSend = onSend, edit = edit, scroll = scroll)
    }
}

// A section's cards: small ones two to a row, wide ones across it; a hidden one, shown in edit mode only, faintly.
@Composable
private fun SectionCards(section: RoomSection, onSend: SendCommand, edit: RoomEdit, scroll: DragScroll) {
    val isEditing = edit.bar.isEditing
    val byKey = section.cards.associateBy { it.key }
    val hidden = stringResource(R.string.edit_hidden)
    ReorderGrid(
        items = section.cards.map { it.key },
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
    ) { key ->
        byKey[key]?.let { card ->
            Card(
                card = card,
                onSend = { command, isUse -> onSend(command, card.subjects, isUse) },
                modifier = if (card.isHidden) Modifier.alpha(Alphas.hidden) else Modifier,
                isWide = card.isWide,
                hasVolume = card.size == CardSize.Large,
                isEditing = isEditing,
                note = hidden.takeIf { card.isHidden },
            )
        }
    }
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
private const val EDIT = "edit"
