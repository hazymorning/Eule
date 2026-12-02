package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.card.SourceCard
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.SegmentedChoice
import io.github.hazymorning.zuhause.design.control.SliderRow
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.Artwork
import io.github.hazymorning.zuhause.design.media.PlayPause
import io.github.hazymorning.zuhause.design.sheet.Pin
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.Command

/**
 * A player's sheet: what it plays with previous, play or pause and next, its protected volume and its sources; for a
 * speaker that can group, a switch to the group it plays in, with the group's volume and each speaker's.
 */
@Composable
fun PlayerSheet(
    player: PlayerUiState,
    group: SpeakerGroupUiState?,
    onSend: SendCommand,
    onClose: () -> Unit,
    pin: Pin? = null,
) {
    var showsGroup by rememberSaveable { mutableStateOf(false) }
    Sheet(title = player.name, subtitle = player.room, onDismiss = onClose, pin = pin) {
        PlayerDetails(
            player = player,
            group = group,
            showsGroup = showsGroup,
            onShowGroup = { showsGroup = it },
            onSend = onSend,
        )
    }
}

/**
 * What [PlayerSheet] holds: playback, or the [group] while [showsGroup]. The phone's volume keys turn the volume shown:
 * the group's, else the player's.
 */
@Composable
internal fun PlayerDetails(
    player: PlayerUiState,
    group: SpeakerGroupUiState?,
    showsGroup: Boolean,
    onShowGroup: (Boolean) -> Unit,
    onSend: SendCommand,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.controlGroup)) {
        if (group != null) {
            SegmentedChoice(
                options = listOf(stringResource(R.string.player_playback), stringResource(R.string.player_group)),
                selected = if (showsGroup) 1 else 0,
                onSelect = { onShowGroup(it == 1) },
            )
        }
        if (group != null && showsGroup) {
            val volume = rememberGroupVolume(group, onSend)?.takeIf { group.isGroup }
            VolumeKeysTo(volume?.let { level -> volumeKeysOf(level) } ?: volumeKeysOf(player, onSend))
            SpeakerGroup(group = group, onSend = onSend, volume = volume)
        } else {
            VolumeKeysTo(volumeKeysOf(player, onSend))
            Playback(player = player, onSend = onSend)
        }
    }
}

@Composable
private fun Playback(player: PlayerUiState, onSend: SendCommand) {
    val colours = Zuhause.colours
    val capabilities = player.capabilities
    val media = player.media
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.mediaGap),
    ) {
        Artwork(
            cover = rememberCover(media?.picture?.takeIf { player.isActive }),
            size = Sizes.artwork,
            radius = Radii.artwork,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleOf(player),
                style = Zuhause.type.nameLarge,
                colour = colours.ink,
                maxLines = Counts.nameLines,
            )
            val detail = player.error?.let { errorText(it) } ?: media?.artist?.takeIf { player.isActive }
            if (detail != null) {
                Text(
                    text = detail,
                    style = Zuhause.type.status,
                    colour = if (player.error != null) colours.warning else colours.inkMuted,
                )
            }
        }
    }
    TrackPosition(player = player, onSend = onSend)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.grid, Alignment.CenterHorizontally),
    ) {
        val controls = listOf(player.id)
        if (capabilities.canSkipPrevious) {
            RoundButton(
                glyph = Glyph.Previous,
                description = stringResource(R.string.player_previous),
                onTap = { onSend(Command.SkipPrevious(controls), player.subjects, true) },
                tone = RoundTone.Clear,
                size = Sizes.transport,
                isEnabled = player.isActive,
            )
        }
        PlayPause(
            isPlaying = player.isPlaying,
            onPlayPause = { onSend(playPause(player), player.subjects, true) },
            isPending = player.isPending,
        )
        if (capabilities.canSkipNext) {
            RoundButton(
                glyph = Glyph.Next,
                description = stringResource(R.string.player_next),
                onTap = { onSend(Command.SkipNext(controls), player.subjects, true) },
                tone = RoundTone.Clear,
                size = Sizes.transport,
                isEnabled = player.isActive,
            )
        }
    }
    if (capabilities.canSetVolume && media?.volume != null) {
        SliderRow(
            level = rememberVolume(player, onSend),
            description = stringResource(R.string.player_volume),
            leadingGlyph = Glyph.Volume,
            isProtected = true,
        )
    }
    Sources(player = player, onSend = onSend)
}

/** The inputs of a TV or receiver, two to a row, the current one checked. */
@Composable
internal fun Sources(player: PlayerUiState, onSend: SendCommand) {
    val media = player.media
    if (media == null || !player.capabilities.canSelectSource || media.sources.isEmpty()) return
    CardGrid(count = media.sources.size) { index, modifier ->
        val source = media.sources[index]
        SourceCard(
            name = source,
            isSelected = source == media.source,
            onTap = { onSend(Command.SelectSource(listOf(player.id), source), player.subjects, true) },
            modifier = modifier,
        )
    }
}
