package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The card of a speaker, TV or receiver (components 3.9). A tap pauses what plays, plays what is
 * paused, turns an off player on ([canTurnOn]) and opens the sheet of an idle one. [track],
 * [artist] and [art] describe what plays; [source] what an idle player shows ("Live TV"). While
 * pending, [playback] is the command's expectation.
 */
@Composable
public fun MediaCard(
    name: String,
    @DrawableRes icon: Int,
    size: CardSize,
    playback: Playback,
    track: String?,
    artist: String?,
    source: String?,
    art: ImageBitmap?,
    canTurnOn: Boolean,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onTurnOn: () -> Unit,
    onOpenDetails: () -> Unit,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    room: String? = null,
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    isPickedUp: Boolean = false,
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    onResize: ((CardSize) -> Unit)? = null,
    onHide: (() -> Unit)? = null,
    onShow: (() -> Unit)? = null,
    onPin: (() -> Unit)? = null,
    onUnpin: (() -> Unit)? = null,
) {
    val edit =
        CardEdit(
            name = name,
            isEditing = isEditing,
            isHidden = isHidden,
            isPickedUp = isPickedUp,
            size = size,
            sizes = CardSize.entries,
            onEdit = onEdit,
            onMoveEarlier = onMoveEarlier,
            onMoveLater = onMoveLater,
            onResize = onResize,
            onHide = onHide,
            onShow = onShow,
            onPin = onPin,
            onUnpin = onUnpin,
        )
    val view = LocalView.current
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val message = rememberCardMessage()
    val condition =
        CardCondition(
            isUnavailable = isUnavailable,
            isDisabled = isDisabled,
            isError = isError,
            isPending = isPending,
        )
    val drawn = drawnSize(size)
    val isPlaying = playback == Playback.Playing
    val shownArt = art.takeIf { drawn != CardSize.Small && playback != Playback.Off }
    // With art, a wide or large card names the track and says who plays it on which player.
    val title = track.takeIf { isPlaying && shownArt != null } ?: name
    val line = mediaLine(playback = playback, track = track, source = source, condition = condition)
    val shownLine =
        (
            artistLine(
                artist = artist,
                player = name,
                line = line,
            ).takeIf { title != name } ?: line
            ).shown(message = message, room = room)
    val colours = rememberCardColours(fill = if (isPlaying) CardFill.Lit else CardFill.Unlit, condition = condition)
    val input =
        Modifier.tapInput(
            condition = condition,
            message = message,
            onOpenUnavailable = onOpenUnavailable,
            onEdit = onEdit,
            edit = edit,
            interactionSource = interactions,
        ) {
            val command =
                mediaTap(
                    playback = playback,
                    canTurnOn = canTurnOn,
                    play = onPlay,
                    pause = onPause,
                    turnOn = onTurnOn,
                )
            if (command == null) {
                onOpenDetails()
            } else {
                command.first.play(view)
                command.second()
            }
        }
    val semantics =
        cardSemantics(
            name = name,
            room = room,
            state =
            message.text ?: mediaSpokenState(
                isPlaying = isPlaying,
                track = track,
                artist = artist,
                line = line,
            ),
            role = Role.Button,
            condition = condition,
            isAnnounced = message.text != null,
            actions =
            mediaActions(
                isPlaying = isPlaying,
                onPlay = onPlay,
                onPause = onPause,
                onOpenDetails = onOpenDetails,
            ),
        )
    ErrorHaptic(condition.isError)
    // From scaleOneColumn the art moves into the top row and the text takes the full width (components 0.7).
    val artBeside = TextStyles.fontScale < TextStyles.scaleOneColumn
    if (drawn == CardSize.Wide && shownArt != null && artBeside) {
        WideMediaCard(
            title = title,
            art = shownArt,
            line = shownLine,
            colours = colours,
            condition = condition,
            interactionSource = interactions,
            semantics = semantics,
            onOpenDetails = onOpenDetails,
            onEdit = onEdit,
            edit = edit,
            modifier = modifier.then(input),
        )
    } else {
        ControlCard(
            name = title,
            icon = icon,
            size = drawn,
            colours = colours,
            condition = condition,
            line = shownLine,
            interactionSource = interactions,
            semantics = semantics,
            onEdit = onEdit,
            edit = edit,
            modifier = modifier.then(input),
            onOpenDetails = onOpenDetails,
            art = shownArt,
        )
    }
}

// "Marconi Union · Speaker": who plays, on which player, under the track's title.
@Composable
private fun artistLine(artist: String?, player: String, line: StateLine): StateLine? =
    artist?.takeIf { line.isPlain }?.let { who ->
        StateLine(text = stringResource(R.string.card_media_artist_source, who, player), isName = true)
    }

// The command a tap sends, with its haptic; null where the tap opens the sheet instead.
private fun mediaTap(playback: Playback, canTurnOn: Boolean, play: () -> Unit, pause: () -> Unit, turnOn: () -> Unit) =
    when {
        playback == Playback.Playing -> Haptics.toggleOff to pause
        playback == Playback.Paused -> Haptics.toggleOn to play
        playback == Playback.Off && canTurnOn -> Haptics.toggleOn to turnOn
        else -> null
    }

@Composable
private fun mediaLine(playback: Playback, track: String?, source: String?, condition: CardCondition): StateLine =
    when {
        condition.isUnavailable -> StateLine(text = stringResource(R.string.card_unavailable))
        condition.isError -> StateLine(text = stringResource(R.string.card_error), isError = true)
        condition.isPending -> StateLine(text = mediaPendingText(playback), isPending = true)
        playback == Playback.Playing && track != null -> StateLine(text = track, isName = true)
        playback == Playback.Playing -> StateLine(text = stringResource(R.string.card_on))
        playback == Playback.Paused -> StateLine(text = stringResource(R.string.card_media_paused))
        playback == Playback.Idle -> StateLine(text = source ?: stringResource(R.string.card_media_idle))
        else -> StateLine(text = stringResource(R.string.card_off))
    }

@Composable
private fun mediaPendingText(playback: Playback): String =
    stringResource(
        when (playback) {
            Playback.Playing -> R.string.card_media_starting
            Playback.Paused -> R.string.card_media_pausing
            Playback.Idle -> R.string.card_switching_on
            Playback.Off -> R.string.card_switching_off
        },
    )

// "playing Weightless by Marconi Union" (components 3.9).
@Composable
private fun mediaSpokenState(isPlaying: Boolean, track: String?, artist: String?, line: StateLine): String =
    if (isPlaying && line.isPlain && track != null) {
        artist?.let { stringResource(R.string.card_media_playing_description, track, it) } ?: track
    } else {
        line.text
    }

@Composable
private fun mediaActions(
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onOpenDetails: () -> Unit,
): List<CustomAccessibilityAction> {
    val playOrPause =
        CustomAccessibilityAction(
            stringResource(if (isPlaying) R.string.card_pause_action else R.string.card_play_action),
        ) {
            if (isPlaying) onPause() else onPlay()
            true
        }
    return listOf(playOrPause, detailsAction(onOpenDetails))
}

// A wide card with art: the art in place of the icon, the text beside it (components 3.9).
@Composable
private fun WideMediaCard(
    title: String,
    art: ImageBitmap,
    line: StateLine,
    colours: CardColours,
    condition: CardCondition,
    interactionSource: MutableInteractionSource,
    semantics: SemanticsPropertyReceiver.() -> Unit,
    onOpenDetails: () -> Unit,
    onEdit: (() -> Unit)?,
    edit: CardEdit,
    modifier: Modifier,
) {
    CardBody(
        size = CardSize.Wide,
        colours = colours,
        condition = condition,
        interactionSource = interactionSource,
        semantics = semantics,
        edit = edit,
        modifier = modifier,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = cardMinHeight(CardSize.Wide))
                .padding(
                    start = Spacing.cardPadding,
                    top = Spacing.cardPadding,
                    bottom = Spacing.cardPadding,
                    end = Spacing.s12 + Spacing.s1,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CardArt(art = art, size = Sizes.artSmall, isUnavailable = condition.isUnavailable)
            Spacer(Modifier.width(Spacing.s4))
            Column(Modifier.weight(1f)) {
                CardName(name = title, size = CardSize.Wide, colours = colours)
                CardStateLine(line = line, colours = colours)
            }
        }
        CardCorner(
            colours = colours,
            showsHandle = condition.isOperable && !condition.isError && !edit.isEditing,
            showsWarningMark = condition.isError,
            onOpenDetails = onOpenDetails,
            onEdit = onEdit,
        )
    }
}
