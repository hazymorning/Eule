package io.github.hazymorning.zuhause.lights

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.AllOff
import io.github.hazymorning.zuhause.card.AllOffNote
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.litLights
import io.github.hazymorning.zuhause.card.rememberAllOff
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.ChipTone
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.GridActions
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.LightsEdit
import io.github.hazymorning.zuhause.edit.RemovedGrid
import io.github.hazymorning.zuhause.edit.RemovedPart
import io.github.hazymorning.zuhause.edit.RemovedSection
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.edit.TabHeader
import io.github.hazymorning.zuhause.edit.longPressToEdit
import io.github.hazymorning.zuhause.edit.rememberDragScroll
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.room.roomName

/**
 * Lights: every light by room, each room with its switch, and "All off" in the header while any light is on; a note at
 * the foot offers to undo "All off" for a moment. A long press opens edit mode ([edit]): the header holds Undo and
 * Done, the rooms move by their grips into an order of Lights' own, a light's badge takes it out of Lights alone, and
 * the view ends with the lights taken out.
 */
@Composable
fun LightsScreen(
    state: LightsUiState,
    onBack: () -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    edit: LightsEdit = LightsEdit(),
) {
    val allOff = rememberAllOff()
    BackHandler(enabled = edit.bar.isEditing, onBack = edit.bar.onDone)
    Box(modifier.fillMaxSize()) {
        Lights(
            state = state,
            onBack = onBack,
            onSend = onSend,
            contentPadding = contentPadding,
            edit = edit,
            allOff = allOff,
        )
        AllOffNote(
            allOff = allOff,
            onSend = onSend,
            modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding() + Spacing.floatingGap),
        )
    }
}

// The list under its header: the rooms, and in edit mode the lights taken out.
@Composable
private fun Lights(
    state: LightsUiState,
    onBack: () -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    edit: LightsEdit,
    allOff: AllOff,
) {
    val bar = edit.bar
    val scroll = rememberDragScroll(rememberLazyListState())
    // In edit mode a room stays while its lights leave, so that its last one fades out.
    val rooms = if (bar.isEditing) state.rooms else state.shownRooms
    val cards = state.rooms.flatMap { it.cards + it.removed }.associateBy { it.key }
    HeaderList(
        header = {
            TabHeader(bar = bar, onBack = onBack) {
                Header(state = state, onBack = onBack, onSend = onSend, allOff = allOff)
            }
        },
        contentPadding = contentPadding,
        modifier = Modifier.longPressToEdit(bar.isEditing, bar.onEdit),
        scroll = scroll,
    ) {
        if (rooms.isEmpty()) {
            item(key = EMPTY) {
                MessageState(
                    glyph = Glyph.Lights,
                    title = stringResource(R.string.lights_empty_title),
                    message = stringResource(R.string.lights_empty_message),
                )
            }
        }
        if (rooms.isNotEmpty()) {
            item(key = ROOMS) {
                Rooms(rooms = rooms, cards = cards, onSend = onSend, edit = edit, scroll = scroll, allOff = allOff)
            }
        }
        val removed = state.removed
        if (bar.isEditing && removed.isNotEmpty()) {
            item(key = REMOVED) {
                Removed(
                    removed = removed,
                    cards = cards,
                    onSend = onSend,
                    onRestore = edit.onRestore,
                    modifier = Modifier.animateItem(fadeInSpec = Motion.fade(), fadeOutSpec = Motion.fade()),
                )
            }
        }
    }
}

@Composable
private fun Header(state: LightsUiState, onBack: () -> Unit, onSend: SendCommand, allOff: AllOff) {
    val on = state.lightsOn
    ScreenHeader(
        title = stringResource(R.string.lights_title),
        onBack = onBack,
        subtitle =
        pluralStringResource(
            id = R.plurals.lights_count,
            count = state.lights.size,
            on.size,
            state.lights.size,
        ),
        content =
        if (on.isEmpty()) {
            null
        } else {
            {
                Chip(
                    text = stringResource(R.string.lights_all_off),
                    onTap = { allOff.turnOff(litLights(on), on.flatMap { it.subjects }, onSend) },
                    tone = ChipTone.Solid,
                )
            }
        },
    )
}

// The rooms one under the other, in edit mode in an order to set by their grips; [cards] finds each light.
@Composable
private fun Rooms(
    rooms: List<LightsRoom>,
    cards: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    edit: LightsEdit,
    scroll: DragScroll,
    allOff: AllOff,
) {
    val byId = rooms.associateBy { it.summary.id }
    val more = stringResource(R.string.room_more_name)
    ReorderGrid(
        items = rooms.map { it.summary.id },
        isWide = { true },
        edit =
        GridEdit(
            bar = edit.bar,
            actions = if (edit.bar.isEditing) edit.rooms else GridActions<RoomId>(),
            label = { byId[it]?.run { summary.name } ?: more },
            scroll = scroll,
        ),
        shape = RoundedCornerShape(Radii.card),
        modifier = Modifier.padding(horizontal = Spacing.page),
        holdsCards = true,
    ) { id -> byId[id]?.let { Room(room = it, cards = cards, onSend = onSend, edit = edit, allOff = allOff) } }
}

// A room with the switch of all its lights, or in edit mode the grip that moves it, then its lights, each wearing in
// edit mode the badge that takes it out of Lights. The rooms lie a section apart.
@Composable
private fun Room(
    room: LightsRoom,
    cards: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    edit: LightsEdit,
    allOff: AllOff,
) {
    val isEditing = edit.bar.isEditing
    Column(
        modifier = Modifier.padding(bottom = Spacing.section - Spacing.grid),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionHeader),
    ) {
        Box {
            SectionHeader(
                title = roomName(room.summary),
                action =
                stringResource(if (room.isAnyOn) R.string.lights_all_off else R.string.lights_all_on)
                    .takeIf { !isEditing },
                onAction = {
                    if (room.isAnyOn) {
                        allOff.turnOff(litLights(room.cards), room.summary.subjects, onSend)
                    } else {
                        onSend(Command.TurnOn(room.controls), room.summary.subjects, true)
                    }
                },
                isActionMuted = !room.isAnyOn,
            )
            // The grip stands out over the heading's line rather than making it taller.
            if (isEditing) {
                Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
                    EditGrip(modifier = Modifier.wrapContentSize(unbounded = true))
                }
            }
        }
        ReorderGrid(
            items = room.cards.map { it.key },
            isWide = { false },
            edit = GridEdit(bar = edit.bar, actions = edit.lights, label = { cards[it]?.name.orEmpty() }),
            shape = RoundedCornerShape(Radii.card),
        ) { key -> cards[key]?.let { Light(card = it, onSend = onSend) } }
    }
}

// The lights taken out of Lights, faint, each naming its room; a plus brings one back.
@Composable
private fun Removed(
    removed: List<CardUiState>,
    cards: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    onRestore: (CardKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val more = stringResource(R.string.room_more_name)
    RemovedSection(modifier = modifier.padding(horizontal = Spacing.page)) {
        RemovedPart(isShown = true) {
            RemovedGrid(
                items = removed.map { it.key },
                isWide = { false },
                label = { cards[it]?.name.orEmpty() },
                onRestore = onRestore,
                shape = RoundedCornerShape(Radii.card),
            ) { key -> cards[key]?.let { Light(card = it, onSend = onSend, note = it.roomName ?: more) } }
        }
    }
}

@Composable
private fun Light(card: CardUiState, onSend: SendCommand, note: String? = null) {
    Card(card = card, onSend = { command, isUse -> onSend(command, card.subjects, isUse) }, note = note)
}

private const val EMPTY = "empty"
private const val ROOMS = "rooms"
private const val REMOVED = "removed"
