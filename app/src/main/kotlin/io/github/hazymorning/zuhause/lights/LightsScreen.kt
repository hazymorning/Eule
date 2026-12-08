package io.github.hazymorning.zuhause.lights

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeadingAction
import io.github.hazymorning.zuhause.PageSection
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SectionHeading
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.AllOff
import io.github.hazymorning.zuhause.card.AllOffNote
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.litLights
import io.github.hazymorning.zuhause.card.rememberAllOff
import io.github.hazymorning.zuhause.card.switchAll
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.card.pageColumns
import io.github.hazymorning.zuhause.design.edit.DragScroll
import io.github.hazymorning.zuhause.design.edit.rememberDragScroll
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.HeadPower
import io.github.hazymorning.zuhause.design.navigation.HeadPowerButton
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.HeldSectionScroll
import io.github.hazymorning.zuhause.edit.LightsEdit
import io.github.hazymorning.zuhause.edit.LocalArranging
import io.github.hazymorning.zuhause.edit.SectionCards
import io.github.hazymorning.zuhause.edit.SectionDrag
import io.github.hazymorning.zuhause.edit.rememberArranging
import io.github.hazymorning.zuhause.edit.rememberSectionDrag
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.room.roomName

/**
 * Lights: every light by room, each room a section of the page with the switch of its lights, and "All off" in the
 * header while any light is on; a note at the foot offers to undo "All off" for a moment. A room shows its first lights
 * alone at first, as every section does, the rest a tap away. In edit mode ([edit]) it stays as it is: the rooms move
 * by their headings into an order of Lights' own, as the sections of every page do, the lights within their room; a
 * tap on a room's heading opens what changes the room there, a tap on a light the light's sheet, and a light set down
 * on the edit bar leaves Lights alone.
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
                .padding(bottom = contentPadding.calculateBottomPadding() + Spacing.related),
        )
    }
}

// The list under its header: the rooms, each a section of the page, in edit mode moved by their headings.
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
    val byId = rooms.associateBy { it.summary.id }
    val drag = rememberSectionDrag<RoomId>(scroll)
    val order = drag.shown(rooms.map { it.summary.id })
    val isArranging = rememberArranging(keys = order, isEditing = edit.isEditing)
    val currentEdit by rememberUpdatedState(edit)
    SideEffect {
        drag.itemKey = ::roomKey
        // The header's room leads the list.
        drag.indexOf = { room -> 1 + order.indexOf(room) }
        drag.onMove = { room, before, _ -> currentEdit.onMoveRoom(room, before) }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val parts =
            LightsParts(
                cards = state.lights.associateBy { it.key },
                columns = pageColumns(maxWidth),
                onSend = onSend,
                edit = edit,
                scroll = scroll,
                drag = drag,
                allOff = allOff,
            )
        HeldSectionScroll(drag)
        CompositionLocalProvider(LocalArranging provides isArranging) {
            TitledList(
                title = stringResource(R.string.lights_title),
                subtitle =
                pluralStringResource(
                    id = R.plurals.lights_count,
                    count = state.lights.size,
                    state.lightsOn.size,
                    state.lights.size,
                ),
                // In edit mode nothing switches, so the head keeps its switch to itself.
                action = AllOffButton(state, onSend, allOff).takeIf { state.lights.isNotEmpty() && !edit.isEditing },
                contentPadding = contentPadding,
                scroll = scroll,
            ) {
                if (rooms.isEmpty()) {
                    item(key = EMPTY) {
                        MessageState(
                            glyph = Glyph.Lights,
                            title = stringResource(R.string.lights_empty_title),
                            message = stringResource(R.string.lights_empty_message),
                            modifier = Modifier.padding(vertical = Spacing.section),
                        )
                    }
                }
                order.forEach { id ->
                    byId[id]?.let { room -> item(key = roomKey(id)) { Room(room = room, parts = parts) } }
                }
            }
        }
    }
}

// The head's switch of every light: on while any is, a tap turns all off.
private fun AllOffButton(state: LightsUiState, onSend: SendCommand, allOff: AllOff): @Composable () -> Unit =
    {
        val on = state.lightsOn
        HeadPowerButton(
            power =
            HeadPower(
                description = stringResource(R.string.lights_turn_all_off),
                state = stringResource(if (on.isEmpty()) R.string.card_off else R.string.card_on),
                onTurnOff =
                { allOff.turnOff(litLights(on), on.flatMap { it.subjects }, onSend) }.takeIf { on.isNotEmpty() },
                isActive = on.isNotEmpty(),
                isPending = state.lights.any { it.isPending },
            ),
        )
    }

// What Lights' rooms are drawn from: every light by its key, the columns their rows share, edit mode with the way the
// rooms are moved, and what the rooms' switches reach.
private class LightsParts(
    val cards: Map<CardKey, CardUiState>,
    val columns: Columns,
    val onSend: SendCommand,
    val edit: LightsEdit,
    val scroll: DragScroll,
    val drag: SectionDrag<RoomId>,
    val allOff: AllOff,
)

// A room as a section: its heading with the switch of all its lights, by which edit mode moves the room and opens what
// changes it on Lights, over its lights, which move within the room. Like every section's cards, they show their
// first alone at first, the rest a tap away.
@Composable
private fun LazyItemScope.Room(room: LightsRoom, parts: LightsParts) {
    val id = room.summary.id
    val edit = parts.edit
    val cards = parts.cards
    val switch = if (room.isAnyOn) R.string.lights_all_off else R.string.lights_all_on
    PageSection(
        key = id,
        heading =
        SectionHeading(
            title = roomName(room.summary),
            action =
            HeadingAction(text = stringResource(switch)) {
                parts.allOff.switchAll(room.cards, room.summary.subjects, parts.onSend)
            },
        ),
        drag = parts.drag,
        isEditing = edit.isEditing,
        onChange = { edit.onRoom(id) },
    ) {
        val lights = edit.lights.copy(onMove = { light, before, after -> edit.onMoveLight(id, light, before, after) })
        SectionCards(
            form = SectionForm.Grid,
            items = room.cards.map { it.key },
            columns = parts.columns,
            rowWidth = parts.columns.column,
            edit =
            GridEdit(
                isEditing = edit.isEditing,
                actions = lights,
                label = { cards[it]?.name.orEmpty() },
                scroll = parts.scroll,
            ),
        ) { key, _ ->
            cards[key]?.let { Light(card = it, onSend = parts.onSend, isEditing = edit.isEditing) }
        }
    }
}

@Composable
private fun Light(card: CardUiState, onSend: SendCommand, isEditing: Boolean) {
    Card(card = card, onSend = { command, isUse -> onSend(command, card.subjects, isUse) }, isEditing = isEditing)
}

private fun roomKey(room: RoomId): String = ROOM + room.value

private const val EMPTY = "empty"
private const val ROOM = "room:"
