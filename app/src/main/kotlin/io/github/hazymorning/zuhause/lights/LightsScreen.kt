package io.github.hazymorning.zuhause.lights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.ChipTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.room.roomName

/** Lights: every light by room, each room with its switch, and "All off" in the header while any light is on. */
@Composable
fun LightsScreen(
    state: LightsUiState,
    onBack: () -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val on = state.lightsOn
    HeaderList(
        header = {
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
                            onTap = {
                                onSend(Command.TurnOff(on.flatMap { it.controls }), on.flatMap { it.subjects }, true)
                            },
                            tone = ChipTone.Solid,
                        )
                    }
                },
            )
        },
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        if (state.rooms.isEmpty()) {
            item {
                MessageState(
                    glyph = Glyph.Lights,
                    title = stringResource(R.string.lights_empty_title),
                    message = stringResource(R.string.lights_empty_message),
                )
            }
        }
        items(state.rooms, key = { it.summary.id.value }) { room -> Room(room, onSend) }
    }
}

@Composable
private fun Room(room: LightsRoom, onSend: SendCommand) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionHeader),
    ) {
        SectionHeader(
            title = roomName(room.summary),
            action = stringResource(if (room.isAnyOn) R.string.lights_all_off else R.string.lights_all_on),
            onAction = {
                val command = if (room.isAnyOn) Command.TurnOff(room.controls) else Command.TurnOn(room.controls)
                onSend(command, room.summary.subjects, true)
            },
            isActionMuted = !room.isAnyOn,
        )
        CardGrid(count = room.cards.size) { index, modifier ->
            val card = room.cards[index]
            Card(card = card, onSend = { command, isUse -> onSend(command, card.subjects, isUse) }, modifier = modifier)
        }
    }
}
