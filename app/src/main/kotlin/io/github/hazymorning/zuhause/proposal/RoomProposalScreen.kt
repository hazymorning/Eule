package io.github.hazymorning.zuhause.proposal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.control.WideTone
import io.github.hazymorning.zuhause.design.navigation.BarOverlay
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.layout.ProposalRoom

/**
 * After the first sign-in of a home without rooms: the rooms self-setup proposes, each with the devices it would hold,
 * to use or skip from the bar at the bottom.
 */
@Composable
fun RoomProposalScreen(
    state: RoomProposalUiState,
    onUse: (List<ProposalRoom>) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colours = Zuhause.colours
    BarOverlay(
        bar = { Answers(onUse = { onUse(state.proposal) }, onSkip = onSkip) },
        modifier = modifier.fillMaxSize().background(colours.bg),
        isTop = false,
    ) { padding ->
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding =
            PaddingValues(
                start = Spacing.page,
                end = Spacing.page,
                top = top + Spacing.section,
                bottom = padding.calculateBottomPadding() + Spacing.section,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.related)) {
                    Text(
                        text = stringResource(R.string.proposal_heading, state.homeName),
                        style = Zuhause.type.display,
                        colour = colours.textPrimary,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.proposal_body),
                        style = Zuhause.type.body,
                        colour = colours.textSecondary,
                    )
                }
            }
            item {
                SettingsGroup(
                    rows =
                    state.rooms.map { room ->
                        @Composable {
                            ListRow(
                                title = room.name ?: stringResource(R.string.room_more_name),
                                detail = devicesLine(room),
                            )
                        }
                    },
                )
            }
        }
    }
}

// The bar at the bottom: use the rooms, or skip them.
@Composable
private fun Answers(onUse: () -> Unit, onSkip: () -> Unit) {
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .background(Zuhause.colours.bg)
            .navigationBarsPadding()
            .padding(horizontal = Spacing.page, vertical = Spacing.item),
        verticalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        WideButton(
            text = stringResource(R.string.proposal_use),
            onTap = onUse,
            modifier = Modifier.testTag(TestTags.PROPOSAL_USE),
        )
        WideButton(text = stringResource(R.string.proposal_skip), onTap = onSkip, tone = WideTone.Quiet)
    }
}

// "6 devices: Deckenlampe, Stehlampe and 4 more"; More says only how many fit no room.
@Composable
private fun devicesLine(room: ProposalRoomCards): String {
    if (room.name == null) {
        return pluralStringResource(id = R.plurals.proposal_more_room, count = room.count, room.count)
    }
    val rest = room.count - room.names.size
    val names =
        when {
            room.names.size == 1 -> {
                room.names.single()
            }

            rest == 0 -> {
                stringResource(R.string.proposal_names_two, room.names.first(), room.names.last())
            }

            else -> {
                pluralStringResource(id = R.plurals.proposal_names_more, count = rest, room.names.joinToString(), rest)
            }
        }
    return pluralStringResource(id = R.plurals.proposal_devices, count = room.count, room.count, names)
}
