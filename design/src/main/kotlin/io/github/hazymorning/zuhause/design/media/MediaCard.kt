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
import io.github.hazymorning.zuhause.design.card.CardControl
import io.github.hazymorning.zuhause.design.card.CardForm
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.card.DeviceCard
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Sizes

/**
 * A speaker or TV as a device card ([DeviceCard]), in one line across the row unless another [form] is given. Its
 * front tells what it does: while it plays, what plays ([title]) in bold over the player's name ([source]) and the
 * artist ([detail]); while it is idle or off, its name in bold over its state, with the [cover] of what plays in the
 * icon's place where there is one, and else the player's [glyph] in the accent while it plays. Its back holds play or
 * pause between the steps back and on ([onPrevious], [onNext]) as [steps] says, a TV's arrows or a speaker's tracks,
 * and its protected [volume] beside them where there is room, which moves only after a short hold; the button at its
 * top opens the player ([onTap]). An [error] takes the status line, in the warning red. In edit mode ([isEditing]) the
 * card shows its front, with the grip where its chevron stands.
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
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    steps: PlayerSteps = PlayerSteps.Tracks,
    volume: CardLevel? = null,
    isPending: Boolean = false,
    error: String? = null,
    isEditing: Boolean = false,
    form: CardForm = CardForm.Line,
) {
    val (previous, next) = stepActions(steps = steps, onPrevious = onPrevious, onNext = onNext)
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
        control = volume?.let { CardControl.Volume(level = it, isShown = true) },
        cover = cover,
        leadsWithStatus = isPlaying,
        previous = previous,
        next = next,
        isEditing = isEditing,
        form = form,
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
