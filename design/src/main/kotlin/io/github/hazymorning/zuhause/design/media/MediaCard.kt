package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.card.ErrorHaptic
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.SliderRow
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.edit.GripOr
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Enclosed
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A speaker or TV across the full width: its cover, as tall as the two lines beside it, [title] in bold over the quiet
 * [source] and [detail] ("Speaker · Erik Satie"), and play or pause on a disc exactly as tall as the cover, so that the
 * card's two ends weigh the same and its top line stands level, with next after it, which has no disc, as only play has
 * one; under them a protected [volume] slider that moves only after a short hold. A short touch on it says how. While
 * it plays the card is raised, its pause and volume in the accent; while it is idle or off it lies flat and grey, its
 * play raised off it and its volume grey. A tap elsewhere opens the player. An [error] takes the source line, in the
 * warning red, on the flat face. In edit mode ([isEditing]) the grip stands where the transport was, and the volume
 * rests grey, as edit mode does not move it.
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
    isEditing: Boolean = false,
) {
    ErrorHaptic(error)
    val face = playerFace(isPlaying = isPlaying, isFailing = error != null)
    val radius = concentric(Radii.card)
    Enclosed(radius = radius, inset = Spacing.inset) {
        BoxWithConstraints(
            modifier =
            modifier
                .fillMaxWidth()
                .tappable(onTap = onTap)
                .raisedBy(raise = face.raise, face = face.colour, shape = RoundedCornerShape(radius))
                .padding(Spacing.inset),
        ) {
            // At a large font scale the transport leaves the title too little room, so it moves down beside the volume.
            val buttons = if (onNext == null) Sizes.action else Sizes.action * 2
            val textWidth = maxWidth - Sizes.coverLines - buttons - Spacing.item * 2
            val isStacked = textWidth / LocalDensity.current.fontScale < Sizes.tileColumn
            val transport = @Composable {
                OnSurface(isOn = isPlaying && error == null) {
                    Transport(
                        isPlaying = isPlaying,
                        isOn = isPlaying && error == null,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        isPending = isPending,
                        isEditing = isEditing,
                    )
                }
            }
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.item),
                ) {
                    Artwork(cover = cover, size = Sizes.coverLines, radius = concentric(Radii.chip))
                    NowPlaying(
                        source = source,
                        title = title,
                        detail = detail,
                        error = error,
                        isPlaying = isPlaying,
                        modifier = Modifier.weight(1f),
                    )
                    if (!isStacked) transport()
                }
                when {
                    volume != null -> {
                        SliderRow(
                            level = volume,
                            description = stringResource(R.string.control_volume),
                            leadingGlyph = Glyph.Volume.takeIf { !isStacked },
                            modifier = Modifier.padding(top = Spacing.item),
                            face = face.colour,
                            isActive = isPlaying && !isEditing,
                            content = transport.takeIf { isStacked },
                        )
                    }

                    isStacked -> {
                        Box(modifier = Modifier.padding(top = Spacing.item)) { transport() }
                    }
                }
            }
        }
    }
}

/** How a player's card looks: its [colour], and how far it is raised, from flat (0) to raised (1). */
@Immutable
public data class PlayerFace(public val colour: Color, public val raise: Float)

/**
 * The face of a player's card, which changes softly: the face that is on, raised, while it plays ([isPlaying]), flat
 * on a sheet ([Zuhause.onFace]); the face that is off, flat, while it is idle, off or fails ([isFailing]), which its
 * state line says in the warning red.
 */
@Composable
public fun playerFace(isPlaying: Boolean, isFailing: Boolean): PlayerFace {
    val colours = Zuhause.colours
    val isOn = isPlaying && !isFailing
    val colour by animateColorAsState(if (isOn) Zuhause.onFace else colours.surfaceOff, Motion.state(), label = "face")
    val lifts = isOn && !Zuhause.isOnSurface
    val raise by animateFloatAsState(if (lifts) 1f else 0f, Motion.state(), label = "raise")
    return PlayerFace(colour = colour, raise = raise)
}

// Two lines, whatever the player does, so that its card keeps its height and its transport stands beside them as beside
// the cover: while it plays, what plays in bold over the player's name and the artist; while it is idle or off, its
// name in bold over its state ("Off", its source). An error takes the thin line.
@Composable
private fun NowPlaying(
    source: String,
    title: String,
    detail: String?,
    error: String?,
    isPlaying: Boolean,
    modifier: Modifier,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val thin = if (isPlaying) listOfNotNull(source, detail) else listOfNotNull(title, detail)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
        Text(text = if (isPlaying) title else source, style = type.heading, colour = colours.textPrimary, maxLines = 1)
        Text(
            text = error ?: thin.joinToString(Formats.SEPARATOR),
            style = type.label,
            colour = if (error != null) colours.warning else colours.textSecondary,
            maxLines = if (error != null) 2 else 1,
        )
    }
}

// Play or pause, and next after it, raised off the card while its face is off ([isOn]); in edit mode the grip stands in
// their place.
@Composable
private fun Transport(
    isPlaying: Boolean,
    isOn: Boolean,
    onPlayPause: () -> Unit,
    onNext: (() -> Unit)?,
    isPending: Boolean,
    isEditing: Boolean,
) {
    GripOr(isEditing = isEditing, grip = { EditGrip(tone = if (isOn) RoundTone.OnFace else RoundTone.Raised) }) {
        PlayAndNext(
            isPlaying = isPlaying,
            onPlayPause = onPlayPause,
            onNext = onNext,
            isPending = isPending,
            isRaised = !isOn,
        )
    }
}

/**
 * The media card's and the docked player's transport: play or pause on a card's round action, in the accent while it
 * plays, raised off a card that is idle ([isRaised]), and as tall as the cover it stands across from, and after it
 * next, where [onNext] is given, without a disc, its glyph in the middle of a touch as large as the disc. So next stands
 * as close to play as play to the words before it, and the margin past it is the container's.
 */
@Composable
internal fun PlayAndNext(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onNext: (() -> Unit)?,
    isPending: Boolean = false,
    isRaised: Boolean = false,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        PlayPause(
            isPlaying = isPlaying,
            onPlayPause = onPlayPause,
            size = Sizes.action,
            isPending = isPending,
            isRaised = isRaised,
        )
        if (onNext != null) {
            RoundButton(
                glyph = Glyph.Next,
                description = stringResource(R.string.control_next),
                onTap = onNext,
                tone = RoundTone.Clear,
            )
        }
    }
}

/**
 * Play or pause as the button of the media card, the player bar and a player's sheet, a sheet's button unless a [size]
 * is given: pause in the accent while it plays, play in the primary ink while it does not, on a control's disc, or
 * raised off a card that is idle ([isRaised]).
 */
@Composable
public fun PlayPause(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.button,
    isPending: Boolean = false,
    isRaised: Boolean = false,
) {
    RoundButton(
        glyph = if (isPlaying) Glyph.Pause else Glyph.Play,
        description = stringResource(if (isPlaying) R.string.control_pause else R.string.control_play),
        onTap = onPlayPause,
        tone =
        when {
            isPlaying -> RoundTone.On
            isRaised -> RoundTone.Raised
            else -> RoundTone.Quiet
        },
        size = size,
        isPending = isPending,
        modifier = modifier,
    )
}
