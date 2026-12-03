package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.card.SourceCard
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.SliderRow
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.Artwork
import io.github.hazymorning.zuhause.design.media.PlayPause
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.sheet.Pin
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.Command

/**
 * A player's sheet, one surface without tabs: what it plays with previous, play or pause and next and its protected
 * volume (the group's while it plays in one); then, for a speaker that can group, every speaker of its group and
 * every one that could join, each to add or take out with a tap and each with its own volume while it plays along;
 * then the sources to choose from.
 */
@Composable
fun PlayerSheet(
    player: PlayerUiState,
    group: SpeakerGroupUiState?,
    onSend: SendCommand,
    onClose: () -> Unit,
    pin: Pin? = null,
) {
    Sheet(title = player.name, subtitle = player.room, onDismiss = onClose, pin = pin) {
        PlayerDetails(player = player, group = group, onSend = onSend)
    }
}

/**
 * What [PlayerSheet] holds. The volume of the playback is the group's while more than one speaker plays in it, which
 * the phone's volume keys turn as well; else the player's own.
 */
@Composable
internal fun PlayerDetails(player: PlayerUiState, group: SpeakerGroupUiState?, onSend: SendCommand) {
    val groupVolume = group?.takeIf { it.isGroup }?.let { rememberGroupVolume(it, onSend) }
    VolumeKeysTo(groupVolume?.let { level -> volumeKeysOf(level) } ?: volumeKeysOf(player, onSend))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        Playback(player = player, onSend = onSend, groupVolume = groupVolume)
        if (group != null && group.isEditable) SpeakerGroup(group = group, onSend = onSend)
        Sources(player = player, onSend = onSend)
    }
}

@Composable
private fun Playback(player: PlayerUiState, onSend: SendCommand, groupVolume: CardLevel?) {
    val colours = Zuhause.colours
    val capabilities = player.capabilities
    val media = player.media
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Artwork(
            cover = rememberCover(media?.picture?.takeIf { player.isActive }),
            size = Sizes.coverCard,
            radius = Radii.chip,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleOf(player),
                style = Zuhause.type.nameStrong,
                colour = colours.ink,
                maxLines = Counts.nameLines,
            )
            val detail = player.error?.let { errorText(it) } ?: media?.artist?.takeIf { player.isActive }
            if (detail != null) {
                Text(
                    text = detail,
                    style = Zuhause.type.status,
                    colour = if (player.error != null) colours.warning else colours.inkSecondary,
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
                size = Sizes.button,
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
                size = Sizes.button,
                isEnabled = player.isActive,
            )
        }
    }
    val volume = groupVolume ?: rememberVolume(player, onSend).takeIf { capabilities.canSetVolume && media?.volume != null }
    if (volume != null) {
        SliderRow(
            level = volume,
            description = stringResource(if (groupVolume != null) R.string.player_group_volume else R.string.player_volume),
            leadingGlyph = Glyph.Volume,
            isProtected = true,
        )
    }
}

/** The inputs of a TV or receiver under their title, two to a row, the current one in ink with its check. */
@Composable
internal fun Sources(player: PlayerUiState, onSend: SendCommand, modifier: Modifier = Modifier) {
    val media = player.media
    if (media == null || !player.capabilities.canSelectSource || media.sources.isEmpty()) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
        SectionHeader(title = stringResource(R.string.player_source))
        CardGrid(count = media.sources.size) { index, cardModifier ->
            val source = media.sources[index]
            SourceCard(
                name = source,
                isSelected = source == media.source,
                onTap = { onSend(Command.SelectSource(listOf(player.id), source), player.subjects, true) },
                modifier = cardModifier,
            )
        }
    }
}
