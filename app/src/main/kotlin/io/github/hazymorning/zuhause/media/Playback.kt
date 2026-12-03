package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
 * What [player] plays, in full: its cover beside the [source] that names it, where given, the title, and the artist or
 * why the player fails; previous, play or pause and next; and its protected [volume], the group's where
 * [isGroupVolume], where it can be set, grey while nothing plays. [face] is the surface it lies on. Its parts lie
 * 20 dp apart, as a sheet's blocks do. It shows no slider for the track's position, which would look like the
 * volume's and take a touch meant for it.
 */
@Composable
internal fun Playback(
    player: PlayerUiState,
    onSend: SendCommand,
    volume: CardLevel?,
    modifier: Modifier = Modifier,
    isGroupVolume: Boolean = false,
    source: String? = null,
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
            NowPlaying(player = player, source = source, modifier = Modifier.weight(1f))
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

// While it plays, the quiet source line over the title in bold; while it is idle or off, the source in bold over its
// state thin, as a player card has them. Then the artist, or in its place why the player fails.
@Composable
private fun NowPlaying(player: PlayerUiState, source: String?, modifier: Modifier) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val isPlaying = player.isPlaying
    Column(modifier = modifier) {
        if (source != null) {
            Text(
                text = source,
                style = if (isPlaying) type.label else type.heading,
                colour = if (isPlaying) colours.inkTertiary else colours.ink,
                maxLines = if (isPlaying) 1 else Counts.nameLines,
            )
        }
        Text(
            text = titleOf(player),
            style = if (isPlaying) type.heading else type.label,
            colour = if (isPlaying) colours.ink else colours.inkSecondary,
            maxLines = Counts.nameLines,
            modifier = if (source != null) Modifier.padding(top = Spacing.xxs) else Modifier,
        )
        val detail = player.error?.let { errorText(it) } ?: player.media?.artist?.takeIf { player.isActive }
        if (detail != null) {
            Text(
                text = detail,
                style = type.label,
                colour = if (player.error != null) colours.warning else colours.inkSecondary,
            )
        }
    }
}

// Previous, play or pause and next in the middle; previous and next take a tap while something is loaded.
@Composable
private fun Transport(player: PlayerUiState, onSend: SendCommand) {
    val capabilities = player.capabilities
    val controls = listOf(player.id)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.grid, Alignment.CenterHorizontally),
    ) {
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
