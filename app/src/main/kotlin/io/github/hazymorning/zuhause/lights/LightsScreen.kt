package io.github.hazymorning.zuhause.lights

import androidx.compose.foundation.clickable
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
import io.github.hazymorning.zuhause.card.switchAll
import io.github.hazymorning.zuhause.design.control.TextLink
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.TabHeader
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.LightsEdit
import io.github.hazymorning.zuhause.edit.MovingPart
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.edit.rememberDragScroll
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.room.roomName

/**
 * Lights: every light by room, each room with its switch, and "All off" in the header while any light is on; a note at
 * the foot offers to undo "All off" for a moment. In edit mode ([edit]) it stays as it is: the rooms wear a grip for
 * their switch and move by it into an order of Lights' own, the lights wear theirs and move within their room; a tap
 * on a room's heading opens what changes the room there, a tap on a light the light's sheet, and a light set down on
 * the edit bar leaves Lights alone.
 */
@Composable
fun LightsScreen(
    state: LightsUiState,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    edit: LightsEdit = LightsEdit(),
) {
    val allOff = rememberAllOff()
    Box(modifier.fillMaxSize()) {
        Lights(
            state = state,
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
                .padding(bottom = contentPadding.calculateBottomPadding() + Spacing.s),
        )
    }
}

// The list under its header: the rooms.
@Composable
private fun Lights(
    state: LightsUiState,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    edit: LightsEdit,
    allOff: AllOff,
) {
    val scroll = rememberDragScroll(rememberLazyListState())
    val rooms = state.rooms
    val cards = state.lights.associateBy { it.key }
    HeaderList(
        header = { Header(state = state, onSend = onSend, allOff = allOff, isEditing = edit.isEditing) },
        contentPadding = contentPadding,
        scroll = scroll,
    ) {
        if (rooms.isEmpty()) {
            item(key = EMPTY) {
                MessageState(
                    glyph = Glyph.Lights,
                    title = stringResource(R.string.lights_empty_title),
                    message = stringResource(R.string.lights_empty_message),
                    modifier = Modifier.padding(vertical = Spacing.xxxl),
                )
            }
        } else {
            item(key = ROOMS) {
                MovingPart {
                    Rooms(rooms = rooms, cards = cards, onSend = onSend, edit = edit, scroll = scroll, allOff = allOff)
                }
            }
        }
    }
}

@Composable
private fun Header(state: LightsUiState, onSend: SendCommand, allOff: AllOff, isEditing: Boolean) {
    val on = state.lightsOn
    TabHeader(
        title = stringResource(R.string.lights_title),
        subtitle = pluralStringResource(id = R.plurals.lights_count, count = state.lights.size, on.size, state.lights.size),
        // In edit mode nothing switches, so the header keeps its switch to itself.
        action =
        if (on.isEmpty() || isEditing) {
            null
        } else {
            {
                TextLink(
                    text = stringResource(R.string.lights_all_off),
                    onTap = { allOff.turnOff(litLights(on), on.flatMap { it.subjects }, onSend) },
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
            isEditing = edit.isEditing,
            actions = edit.rooms,
            label = { byId[it]?.run { summary.name } ?: more },
            scroll = scroll,
        ),
        shape = RoundedCornerShape(Radii.card),
        modifier = Modifier.padding(horizontal = Spacing.page),
        holdsCards = true,
    ) { id ->
        byId[id]?.let { Room(room = it, cards = cards, onSend = onSend, edit = edit, scroll = scroll, allOff = allOff) }
    }
}

// A room with the switch of all its lights, then its lights. In edit mode the grip that moves the room stands at the
// end of its heading for the switch, a tap on the heading opens what changes the room on Lights, and each light wears
// its own grip and moves within the room. The rooms lie a section apart.
@Composable
private fun Room(
    room: LightsRoom,
    cards: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    edit: LightsEdit,
    scroll: DragScroll,
    allOff: AllOff,
) {
    val isEditing = edit.isEditing
    val id = room.summary.id
    val change = stringResource(R.string.edit_change_action)
    Column(
        modifier = Modifier.padding(bottom = Spacing.section - Spacing.grid),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle),
    ) {
        Box(
            if (isEditing) {
                Modifier.clickable(onClickLabel = change, interactionSource = null, indication = null) {
                    edit.onRoom(id)
                }
            } else {
                Modifier
            },
        ) {
            SectionHeader(
                title = roomName(room.summary),
                action =
                stringResource(if (room.isAnyOn) R.string.lights_all_off else R.string.lights_all_on)
                    .takeIf { !isEditing },
                onAction = { allOff.switchAll(room.cards, room.summary.subjects, onSend) },
            )
            // The grip stands out over the heading's line rather than making it taller.
            if (isEditing) {
                Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
                    EditGrip(modifier = Modifier.wrapContentSize(unbounded = true))
                }
            }
        }
        val lights = edit.lights.copy(onMove = { light, before, after -> edit.onMoveLight(id, light, before, after) })
        ReorderGrid(
            items = room.cards.map { it.key },
            isWide = { false },
            edit =
            GridEdit(
                isEditing = isEditing,
                actions = lights,
                label = { cards[it]?.name.orEmpty() },
                scroll = scroll,
            ),
            shape = RoundedCornerShape(Radii.card),
        ) { key -> cards[key]?.let { Light(card = it, onSend = onSend, isEditing = isEditing) } }
    }
}

@Composable
private fun Light(card: CardUiState, onSend: SendCommand, isEditing: Boolean) {
    Card(card = card, onSend = { command, isUse -> onSend(command, card.subjects, isUse) }, isEditing = isEditing)
}

private const val EMPTY = "empty"
private const val ROOMS = "rooms"
