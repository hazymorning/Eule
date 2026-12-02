package io.github.hazymorning.zuhause.design.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.card.ErrorHaptic
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.SliderRow
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raised
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A speaker or TV across the full width: cover, [source] line in the accent, [title] and [detail],
 * play or pause and next as 36 dp buttons, and a protected [volume] slider that moves only after a
 * short hold. A short touch on it says how. A tap elsewhere opens the player's sheet. An [error] takes
 * the source line and tints the card terracotta.
 */
@Composable
public fun MediaCard(
    source: String,
    title: String,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    cover: ImageBitmap? = null,
    onNext: (() -> Unit)? = null,
    volume: CardLevel? = null,
    isPending: Boolean = false,
    error: String? = null,
) {
    ErrorHaptic(error)
    val shape = RoundedCornerShape(Radii.card)
    val face = if (error == null) Modifier.raised(shape) else Modifier.background(Zuhause.colours.warningSurface, shape)
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .tappable(onTap = onTap)
            .then(face)
            .padding(horizontal = Spacing.card, vertical = Spacing.cardCompact),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.mediaGap),
        ) {
            Artwork(cover = cover, size = Sizes.artwork, radius = Radii.artwork)
            NowPlaying(source = source, title = title, detail = detail, error = error, modifier = Modifier.weight(1f))
            Transport(isPlaying = isPlaying, onPlayPause = onPlayPause, onNext = onNext, isPending = isPending)
        }
        if (volume != null) {
            SliderRow(
                level = volume,
                description = stringResource(R.string.control_volume),
                isProtected = true,
                leadingGlyph = Glyph.Volume,
                modifier = Modifier.padding(top = Spacing.cardSlider),
            )
        }
    }
}

@Composable
private fun NowPlaying(source: String, title: String, detail: String?, error: String?, modifier: Modifier) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    Column(modifier = modifier) {
        Text(
            text = error ?: source,
            style = type.overline,
            colour = if (error == null) colours.accent else colours.warning,
            maxLines = if (error == null) 1 else 2,
        )
        Text(
            text = title,
            style = type.nameLarge,
            colour = colours.ink,
            maxLines = 2,
            modifier = Modifier.padding(top = Spacing.status),
        )
        if (detail != null) Text(text = detail, style = type.status, colour = colours.inkMuted, maxLines = 1)
    }
}

@Composable
private fun Transport(isPlaying: Boolean, onPlayPause: () -> Unit, onNext: (() -> Unit)?, isPending: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.buttons)) {
        PlayPause(isPlaying = isPlaying, onPlayPause = onPlayPause, isPending = isPending)
        if (onNext != null) {
            RoundButton(
                glyph = Glyph.Next,
                description = stringResource(R.string.control_next),
                onTap = onNext,
                tone = RoundTone.Clear,
                size = Sizes.transport,
            )
        }
    }
}

/** Play or pause as the 36 dp accent button of the media card, the player bar and the remote. */
@Composable
public fun PlayPause(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    modifier: Modifier = Modifier,
    isPending: Boolean = false,
) {
    RoundButton(
        glyph = if (isPlaying) Glyph.Pause else Glyph.Play,
        description = stringResource(if (isPlaying) R.string.control_pause else R.string.control_play),
        onTap = onPlayPause,
        tone = RoundTone.On,
        size = Sizes.transport,
        isPending = isPending,
        modifier = modifier,
    )
}
