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
import io.github.hazymorning.zuhause.design.R as DesignR
import io.github.hazymorning.zuhause.design.control.Labelled
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.PlayerSteps
import io.github.hazymorning.zuhause.design.media.SpeakerRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.sheet.MainKeys
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.sheet.SheetAction
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.Command

/**
 * A player's sheet, one surface without tabs. Its head tells where the player is and what it plays, or that it plays
 * nothing; under it, as every sheet leads with what it is for, its keys ([playerKeys]); then its protected volume; for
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
        title = player.name,
        subtitle = playerSubtitle(player),
        onDismiss = onClose,
    ) {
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
 * What [PlayerSheet] holds under its head: its keys, then its volume, which its slider tells, unnamed, as a player's
 * slider is its volume. While it shows, the phone's volume keys turn the player's volume. Where words end it, it ends
 * on their baseline.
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
        MainKeys(playerKeys(player = player, onSend = onSend))
        if (volume != null) {
            Slider(level = volume, description = stringResource(R.string.player_volume), isActive = player.isPlaying)
        }
        if (streams.isNotEmpty()) PlayAlong(player = player, streams = streams, onSend = onSend)
        Sources(player = player, onSend = onSend)
    }
}

/**
 * What a player's sheet is for, its keys right under its head: play or pause, which turns on a player that is off where
 * it switches, as its card's play does ([playPause]), in the accent while it plays; beside it a track back and on where
 * the player skips tracks, there while nothing is loaded too, faded, so that no key moves. A TV's steps are its
 * remote's arrows, which its pad has, not tracks; it has play alone, in its words.
 */
@Composable
internal fun playerKeys(player: PlayerUiState, onSend: SendCommand): List<SheetAction> {
    val isTracks = stepsOf(player) == PlayerSteps.Tracks
    val can = player.capabilities
    val turnsOn = !player.isPlaying && player.isOff && can.canSwitch
    val play =
        SheetAction(
            text =
            when {
                player.isPlaying -> stringResource(DesignR.string.control_pause)
                turnsOn -> stringResource(R.string.turn_on)
                else -> stringResource(DesignR.string.control_play)
            },
            onTap = { onSend(playPause(player), player.subjects, true) },
            glyph =
            when {
                player.isPlaying -> Glyph.Pause
                turnsOn -> Glyph.Power
                else -> Glyph.Play
            },
            isOn = player.isPlaying,
            isPending = player.isPending,
        )
    val ids = listOf(player.id)
    val back = skipAction(player, onSend, Command.SkipPrevious(ids), DesignR.string.control_previous, Glyph.Previous)
    val on = skipAction(player, onSend, Command.SkipNext(ids), DesignR.string.control_next, Glyph.Next)
    return listOfNotNull(
        back.takeIf { isTracks && can.canSkipPrevious },
        play,
        on.takeIf { isTracks && can.canSkipNext },
    )
}

// A track back or on beside play, faded while nothing is loaded.
@Composable
private fun skipAction(
    player: PlayerUiState,
    onSend: SendCommand,
    command: Command,
    text: Int,
    glyph: Glyph,
): SheetAction =
    SheetAction(
        text = stringResource(text),
        onTap = { onSend(command, player.subjects, true) },
        glyph = glyph,
        isEnabled = player.isActive,
    )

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
