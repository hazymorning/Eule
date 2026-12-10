package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.nameInRoom
import io.github.hazymorning.zuhause.card.roomBesides
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.Labelled
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.PlayerTransport
import io.github.hazymorning.zuhause.design.media.SpeakerRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.sheet.ControlGap
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.sheet.SheetGap
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.Command

/**
 * A player's sheet, one surface without tabs. Its head tells where the player is and what it plays, or that it plays
 * nothing; under it, as every sheet leads with what it is for, play between its steps, round as on the player bar
 * ([PlayerTransport]); then its protected volume; for
 * a speaker, the music of others it could group with to play along ([streams]); then the sources to choose from. A
 * speaker opens here while it plays nothing, else in Music; a TV opens here only where it is not on the remote's page.
 */
@Composable
fun PlayerSheet(
    player: PlayerUiState,
    onSend: SendCommand,
    onClose: () -> Unit,
    streams: List<SpeakerGroupUiState> = emptyList(),
) {
    Sheet(
        title = playerTitle(player),
        subtitle = playerSubtitle(player),
        glyph = if (player.isTv) Glyph.Tv else Glyph.Speaker,
        isActive = !player.isOff,
        onDismiss = onClose,
    ) {
        PlayerDetails(player = player, onSend = onSend, streams = streams)
    }
}

/** A player's name on its sheet, without its room's at its start ([nameInRoom]), as the room stands under it. */
@Composable
internal fun playerTitle(player: PlayerUiState): String =
    nameInRoom(player.name, player.room, LocalConfiguration.current.locales[0])

/**
 * The line under a player's name on its sheet: its room, unless the name is the room's ([roomBesides]), then what it
 * plays and who by, the source a TV shows, or that it plays nothing, as a device's sheet tells its room and its state;
 * but not the input its Source row says already ([Sources]), as a TV's is while nothing of its own plays, so that
 * nothing is said twice.
 */
@Composable
internal fun playerSubtitle(player: PlayerUiState): String {
    val plays = whatPlays(player).takeUnless { player.hasSources && it == player.media?.source }
    return listOfNotNull(roomBesides(player.name, player.room), plays).joinToString(Formats.SEPARATOR)
}

/**
 * What [PlayerSheet] holds under its head: play between its steps, each key as tall as every control of a sheet, then
 * its volume, named in its slider with its value at the end, as every slider, the two a control's gap apart as one
 * group; while the player is off, the volume recedes as every control that sets what is off does. While it
 * shows, the phone's volume keys turn the player's volume. Where words end it, it ends on their baseline.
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
    Column(modifier = Modifier.endingOnWords(), verticalArrangement = Arrangement.spacedBy(SheetGap)) {
        Column(verticalArrangement = Arrangement.spacedBy(ControlGap)) {
            PlayerTransport(
                isPlaying = player.isPlaying,
                onPlayPause = { onSend(playPause(player), player.subjects, true) },
                onPrevious = previousOf(player, onSend),
                onNext = nextOf(player, onSend),
                steps = stepsOf(player),
                isPending = player.isPending,
                size = Sizes.control,
                stepSize = Sizes.control,
                gap = ControlGap,
            )
            if (volume != null) {
                Slider(level = volume, description = stringResource(R.string.player_volume), isActive = !player.isOff)
            }
        }
        if (streams.isNotEmpty()) PlayAlong(player = player, streams = streams, onSend = onSend)
        Sources(player = player, onSend = onSend)
    }
}

// The music of others the speaker could group with, under their name as every group on a sheet, each where it plays
// over what it plays, with the mark of a speaker row: a tap joins it, or leaves the one it plays along with, at once.
@Composable
private fun PlayAlong(player: PlayerUiState, streams: List<SpeakerGroupUiState>, onSend: SendCommand) {
    Labelled(label = stringResource(R.string.music_play_along)) {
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
