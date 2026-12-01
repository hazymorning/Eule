package io.github.hazymorning.zuhause.proposal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.component.AppText
import io.github.hazymorning.zuhause.design.component.GeneratedBackdrop
import io.github.hazymorning.zuhause.design.component.MainButton
import io.github.hazymorning.zuhause.design.component.ProposedRoomRow
import io.github.hazymorning.zuhause.design.component.QuietButton
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.Seed
import io.github.hazymorning.zuhause.layout.ProposalRoom

/** After the first sign-in of a home without rooms (screens 8): the rooms self-setup proposes, to use or skip. */
@Composable
fun RoomProposalScreen(
    state: RoomProposalUiState,
    onUse: (List<ProposalRoom>) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppTheme(backdrop = Backdrop.Generated(Seed.Connect)) {
        val palette = AppTheme.palette
        GeneratedBackdrop()
        Column(modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars),
                verticalArrangement = Arrangement.spacedBy(Spacing.cardGap),
            ) {
                item {
                    Column(
                        Modifier
                            .padding(horizontal = Spacing.screenMargin)
                            .padding(top = Spacing.s8, bottom = Spacing.s2),
                    ) {
                        AppText(
                            text = stringResource(R.string.proposal_heading, state.homeName),
                            style = TextStyles.headingL,
                            colour = palette.onSurface,
                        )
                        Spacer(Modifier.height(Spacing.s2))
                        AppText(
                            text = stringResource(R.string.proposal_body),
                            style = TextStyles.body,
                            colour = palette.onSurfaceMuted,
                        )
                    }
                }
                items(state.rooms) { room ->
                    ProposedRoomRow(
                        name = room.name ?: stringResource(R.string.room_more_name),
                        devices = devicesLine(room),
                        modifier = Modifier.padding(horizontal = Spacing.screenMargin),
                    )
                }
                item { Spacer(Modifier.height(Spacing.s4)) }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(palette.backdropBottom)
                    .topHairline(palette.hairline)
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.screenMargin)
                    .padding(top = Spacing.s4, bottom = Spacing.s4),
            ) {
                MainButton(
                    text = stringResource(R.string.proposal_use),
                    onTap = { onUse(state.proposal) },
                    isLarge = true,
                    modifier = Modifier.testTag(TestTags.PROPOSAL_USE).fillMaxWidth(),
                )
                QuietButton(
                    text = stringResource(R.string.proposal_skip),
                    onTap = onSkip,
                    fill = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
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

private fun Modifier.topHairline(colour: Color): Modifier =
    drawBehind {
        drawLine(
            color = colour,
            start = Offset.Zero,
            end = Offset(x = size.width, y = 0f),
            strokeWidth = Strokes.hairline.toPx(),
        )
    }
