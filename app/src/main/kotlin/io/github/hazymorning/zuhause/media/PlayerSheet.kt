package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.SliderRow
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.SpeakerRow
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.Command

/**
 * A player's sheet, one surface without tabs. Its head tells where the player is and what it plays, or that it plays
 * nothing; under it previous, play or pause and next, and its protected volume; for a speaker, the music of others it
 * could group with to play along ([streams]); then the sources to choose from. A TV opens here; a speaker opens here
 * while it plays nothing, else in Music.
 */
@Composable
fun PlayerSheet(
    player: PlayerUiState,
    onSend: SendCommand,
    onClose: () -> Unit,
    streams: List<SpeakerGroupUiState> = emptyList(),
) {
    Sheet(title = player.name, subtitle = playerSubtitle(player), onDismiss = onClose) {
        PlayerDetails(player = player, onSend = onSend, streams = streams)
    }
}

/**
 * The line under a player's name on its sheet: its room, then what it plays and who by, the source a TV shows, or that
 * it plays nothing, as a device's sheet tells its room and its state.
 */
@Composable
internal fun playerSubtitle(player: PlayerUiState): String =
    listOfNotNull(player.room, whatPlays(player)).joinToString(Formats.SEPARATOR)

/**
 * What [PlayerSheet] holds under its head. While it shows, the phone's volume keys turn the player's volume. Where
 * words end it, such as the volume's value at a large font scale, it ends on their baseline.
 */
@Composable
internal fun PlayerDetails(
    player: PlayerUiState,
    onSend: SendCommand,
    streams: List<SpeakerGroupUiState> = emptyList(),
) {
    val canSetVolume = player.capabilities.canSetVolume && player.media?.volume != null
    val volume = rememberVolume(player, onSend).takeIf { canSetVolume }
    VolumeKeysTo(volumeKeysOf(player, onSend))
    Column(modifier = Modifier.endingOnWords(), verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
        Transport(player = player, onSend = onSend)
        if (volume != null) {
            SliderRow(
                level = volume,
                description = stringResource(R.string.player_volume),
                leadingGlyph = Glyph.Volume,
                face = Zuhause.colours.nav,
                isActive = player.isPlaying,
            )
        }
        if (streams.isNotEmpty()) PlayAlong(player = player, streams = streams, onSend = onSend)
        Sources(player = player, onSend = onSend)
    }
}

// The music of others the speaker could group with, each where it plays over what it plays, with the mark of a
// speaker row: a tap joins it, or leaves the one it plays along with, at once.
@Composable
private fun PlayAlong(player: PlayerUiState, streams: List<SpeakerGroupUiState>, onSend: SendCommand) {
    Section {
        SectionHeader(title = stringResource(R.string.music_play_along))
        SettingsGroup(
            rows =
            streams.map { group ->
                {
                    key(group.leader.id) {
                        val isAlong = group.members.any { it.id == player.id }
                        val command =
                            if (isAlong) {
                                Command.Unjoin(listOf(player.id))
                            } else {
                                Command.Join(group.leader.id, listOf(player.id))
                            }
                        SpeakerRow(
                            name = placeOf(group),
                            isGrouped = isAlong,
                            onToggle = { onSend(command, player.subjects, true) },
                            volume = null,
                            detail = whatPlays(group.leader),
                            isPending = player.isPending,
                        )
                    }
                }
            },
        )
    }
}
