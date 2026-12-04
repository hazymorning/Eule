package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.media.SpeakerRow
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.haclient.Command

/**
 * A player's sheet, one surface without tabs: what it plays with previous, play or pause and next and its protected
 * volume; for a speaker, the music of others it could group with to play along ([streams]); then the sources to choose
 * from. A
 * TV opens here; a speaker opens here while it plays nothing, else in Music.
 */
@Composable
fun PlayerSheet(
    player: PlayerUiState,
    onSend: SendCommand,
    onClose: () -> Unit,
    streams: List<SpeakerGroupUiState> = emptyList(),
) {
    Sheet(title = player.name, subtitle = player.room, onDismiss = onClose) {
        PlayerDetails(player = player, onSend = onSend, streams = streams)
    }
}

/**
 * What [PlayerSheet] holds. While it shows, the phone's volume keys turn the player's volume. Where words end it, such
 * as the volume's value at a large font scale, it ends on their baseline.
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
    Column(modifier = Modifier.endingOnWords(), verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        Playback(player = player, onSend = onSend, volume = volume)
        if (streams.isNotEmpty()) PlayAlong(player = player, streams = streams, onSend = onSend)
        Sources(player = player, onSend = onSend)
    }
}

/** The sources of [player] as a sheet of their own, from the key at the foot of its music's card. */
@Composable
fun SourcesSheet(player: PlayerUiState, onSend: SendCommand, onClose: () -> Unit) {
    Sheet(title = stringResource(R.string.player_source), subtitle = player.name, onDismiss = onClose) {
        SourceChoice(player = player, onSend = onSend)
    }
}

/**
 * What [SourcesSheet] holds: the sources one under the other, as a choice is listed, so a long name such as a
 * station's keeps its line, the current one bold with its check. A tap chooses at once.
 */
@Composable
internal fun SourceChoice(player: PlayerUiState, onSend: SendCommand) {
    val media = player.media ?: return
    SettingsGroup(
        rows =
        media.sources.map { source ->
            {
                ListRow(
                    title = source,
                    mark = if (source == media.source) RowMark.Selected else RowMark.Unselected,
                    onTap = { onSend(Command.SelectSource(listOf(player.id), source), player.subjects, true) },
                )
            }
        },
    )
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
