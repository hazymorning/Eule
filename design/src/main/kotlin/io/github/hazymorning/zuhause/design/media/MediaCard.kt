package io.github.hazymorning.zuhause.design.media

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.card.CardForm
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.card.DeviceCard
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Sizes

/**
 * A speaker or TV as a device card ([DeviceCard]), in one line across the row unless another [form] is given. It tells
 * what the player does: while it plays, what plays ([title]) in bold over the player's name ([source]) and the artist
 * ([detail]); while it is idle or off, its name in bold over its state, with the [cover] of what plays in the icon's
 * place where there is one, and else the player's [glyph] in the accent while it plays. At its end stand a player's
 * three keys ([MediaKeys]): a step back ([onPrevious]), play or pause ([onPlayPause]) and a step on ([onNext]), through
 * what [steps] says; on a tile play or pause alone, and on a compact card none. A tap elsewhere opens the player
 * ([onTap]), where the volume is as well. An [error] takes the status line, in the warning red. In edit mode
 * ([isEditing]) the grip stands in the keys' place.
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
    glyph: Glyph = Glyph.Speaker,
    isPending: Boolean = false,
    error: String? = null,
    isEditing: Boolean = false,
    form: CardForm = CardForm.Line,
    steps: PlayerSteps = PlayerSteps.Tracks,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
) {
    val keys: (@Composable () -> Unit)? =
        when (form) {
            CardForm.Line -> {
                {
                    MediaKeys(
                        isPlaying = isPlaying,
                        onPlayPause = onPlayPause,
                        steps = steps,
                        onPrevious = onPrevious,
                        onNext = onNext,
                    )
                }
            }

            CardForm.Tile -> {
                { MediaKeys(isPlaying = isPlaying, onPlayPause = onPlayPause, isTile = true) }
            }

            CardForm.Compact -> {
                null
            }
        }
    DeviceCard(
        glyph = glyph,
        name = if (isPlaying) listOfNotNull(source, detail).joinToString(Formats.SEPARATOR) else source,
        status = if (isPlaying) title else listOfNotNull(title, detail).joinToString(Formats.SEPARATOR),
        look = if (isPlaying) CardLook.Active else CardLook.Inactive,
        action =
        CardAction.Tap(
            glyph = if (isPlaying) Glyph.Pause else Glyph.Play,
            description = stringResource(if (isPlaying) R.string.control_pause else R.string.control_play),
            onTap = onPlayPause,
        ),
        onOpen = onTap,
        modifier = modifier,
        isPending = isPending,
        error = error,
        cover = cover,
        leadsWithStatus = isPlaying,
        isEditing = isEditing,
        form = form,
        end = keys,
    )
}

/**
 * The keys at the end of a player's card, where another card has nothing: a step back ([onPrevious]), play or pause
 * ([onPlayPause]) and a step on ([onNext]), the classic three of a player, through the tracks or a TV's arrows as
 * [steps] says; or on a tile, which has room for one beside its icon ([isTile]), play or pause alone. They stand
 * without a face, as the card's icon does, each glyph in the middle of a touch as large as the icon's box
 * ([Sizes.iconBox]), so that the three keep one even rhythm. A step that cannot be taken now, as with nothing loaded,
 * keeps its place, dimmed, so that play never moves.
 */
@Composable
public fun MediaKeys(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    modifier: Modifier = Modifier,
    steps: PlayerSteps = PlayerSteps.Tracks,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    isTile: Boolean = false,
) {
    val isArrows = steps == PlayerSteps.Arrows
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (!isTile) {
            Key(
                glyph = if (isArrows) Glyph.ChevronLeft else Glyph.Previous,
                description = stringResource(if (isArrows) R.string.dpad_left else R.string.control_previous),
                onTap = onPrevious,
            )
        }
        Key(
            glyph = if (isPlaying) Glyph.Pause else Glyph.Play,
            description = stringResource(if (isPlaying) R.string.control_pause else R.string.control_play),
            onTap = onPlayPause,
        )
        if (!isTile) {
            Key(
                glyph = if (isArrows) Glyph.ChevronRight else Glyph.Next,
                description = stringResource(if (isArrows) R.string.dpad_right else R.string.control_next),
                onTap = onNext,
            )
        }
    }
}

// A key of a player's card, without a face: its glyph in the primary ink, a row's icon large ([Sizes.icon]), dimmed and
// taking no tap where [onTap] is null.
@Composable
private fun Key(glyph: Glyph, description: String, onTap: (() -> Unit)?) {
    RoundButton(
        glyph = glyph,
        description = description,
        onTap = onTap,
        tone = RoundTone.Clear,
        size = Sizes.iconBox,
        isEnabled = onTap != null,
        glyphSize = Sizes.icon,
    )
}

/**
 * What a player's buttons beside play step through: the [Tracks] of what plays, back and on; or, on a TV, what its
 * screen shows, with the [Arrows] left and right of its remote, as an app there takes them.
 */
public enum class PlayerSteps {
    Tracks,
    Arrows,
}

/**
 * The buttons beside a player's play as [steps] says, a step back ([onPrevious]) and on ([onNext]), each where it is
 * given: a track back and on, or a TV's arrows left and right.
 */
@Composable
public fun stepActions(
    steps: PlayerSteps,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
): Pair<CardAction.Tap?, CardAction.Tap?> {
    val isArrows = steps == PlayerSteps.Arrows
    val back = stringResource(if (isArrows) R.string.dpad_left else R.string.control_previous)
    val on = stringResource(if (isArrows) R.string.dpad_right else R.string.control_next)
    val previous = onPrevious?.let { CardAction.Tap(if (isArrows) Glyph.ChevronLeft else Glyph.Previous, back, it) }
    val next = onNext?.let { CardAction.Tap(if (isArrows) Glyph.ChevronRight else Glyph.Next, on, it) }
    return previous to next
}

/**
 * Play or pause as the button of the player bar and of a speaker's row, a sheet's button unless a [size] is given:
 * pause in the accent while it plays, play in the primary ink on a control's face while it does not.
 */
@Composable
public fun PlayPause(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.button,
    isPending: Boolean = false,
) {
    RoundButton(
        glyph = if (isPlaying) Glyph.Pause else Glyph.Play,
        description = stringResource(if (isPlaying) R.string.control_pause else R.string.control_play),
        onTap = onPlayPause,
        tone = if (isPlaying) RoundTone.On else RoundTone.Quiet,
        size = size,
        isPending = isPending,
        modifier = modifier,
    )
}
