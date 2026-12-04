package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.haclient.Command

/**
 * What [player] plays, in full: its cover beside the title and the artist, or why the player fails, and over them
 * the [name] of the speaker it plays on, where nothing around it names the speaker; previous, play or pause and next;
 * and its protected [volume], the group's where [isGroupVolume], where it can be set, grey while nothing plays. [face]
 * is the surface it lies on. Its parts lie 20 dp apart, as a sheet's blocks do. It shows no slider for the track's
 * position, which would look like the volume's and take a touch meant for it.
 */
@Composable
internal fun Playback(
    player: PlayerUiState,
    onSend: SendCommand,
    volume: CardLevel?,
    modifier: Modifier = Modifier,
    name: String? = null,
    isGroupVolume: Boolean = false,
    face: Color = Zuhause.colours.surfaceElevated,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Artwork(
                cover = rememberCover(player.media?.picture?.takeIf { player.isActive }),
                size = Sizes.coverCard,
                radius = concentric(Radii.chip),
            )
            NowPlaying(player = player, name = name, modifier = Modifier.weight(1f))
        }
        Transport(player = player, onSend = onSend)
        if (volume != null) {
            val name = if (isGroupVolume) R.string.player_group_volume else R.string.player_volume
            SliderRow(
                level = volume,
                description = stringResource(name),
                leadingGlyph = Glyph.Volume,
                face = face,
                isActive = player.isPlaying,
            )
        }
    }
}

// The speaker's name thin over the rest where it is given, as a media card has it; the title in bold while something
// is loaded, else the player's state thin ("Nothing playing"); under it the artist, or in its place why the player
// fails.
@Composable
private fun NowPlaying(player: PlayerUiState, name: String?, modifier: Modifier) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val isActive = player.isActive
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        if (name != null) {
            Text(text = name, style = type.label, colour = colours.inkTertiary, maxLines = Counts.nameLines)
        }
        Text(
            text = titleOf(player),
            style = if (isActive) type.heading else type.label,
            colour = if (isActive) colours.ink else colours.inkSecondary,
            maxLines = Counts.nameLines,
        )
        val detail = player.error?.let { errorText(it) } ?: player.media?.artist?.takeIf { isActive }
        if (detail != null) {
            Text(
                text = detail,
                style = type.label,
                colour = if (player.error != null) colours.warning else colours.inkSecondary,
            )
        }
    }
}

// Previous, play or pause and next in the middle; previous and next only while something is loaded, as nothing else
// has a track to skip.
@Composable
private fun Transport(player: PlayerUiState, onSend: SendCommand) {
    val capabilities = player.capabilities
    val controls = listOf(player.id)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.grid, Alignment.CenterHorizontally),
    ) {
        if (capabilities.canSkipPrevious && player.isActive) {
            RoundButton(
                glyph = Glyph.Previous,
                description = stringResource(R.string.player_previous),
                onTap = { onSend(Command.SkipPrevious(controls), player.subjects, true) },
                tone = RoundTone.Clear,
                size = Sizes.button,
            )
        }
        PlayPause(
            isPlaying = player.isPlaying,
            onPlayPause = { onSend(playPause(player), player.subjects, true) },
            isPending = player.isPending,
        )
        if (capabilities.canSkipNext && player.isActive) {
            RoundButton(
                glyph = Glyph.Next,
                description = stringResource(R.string.player_next),
                onTap = { onSend(Command.SkipNext(controls), player.subjects, true) },
                tone = RoundTone.Clear,
                size = Sizes.button,
            )
        }
    }
}

/** The inputs of a player under their title, two to a row, the current one in ink with its check. */
@Composable
internal fun Sources(player: PlayerUiState, onSend: SendCommand, modifier: Modifier = Modifier) {
    val media = player.media
    if (media == null || !player.hasSources) return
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

/** Whether the player has inputs to choose from, which [Sources] shows. */
internal val PlayerUiState.hasSources: Boolean
    get() = capabilities.canSelectSource && media?.sources.orEmpty().isNotEmpty()
