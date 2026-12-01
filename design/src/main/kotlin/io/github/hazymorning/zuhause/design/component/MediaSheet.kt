package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptic
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The details sheet of a media player (components 7.7): [art] (or its icon) with [title] and
 * [artist], Previous, Play or Pause and Next, the [volume] slab (percent; null when it cannot be set)
 * and "Turn off" while it is on and can be turned off. [isError] puts the error line under the
 * transport, [isVolumeError] under the volume slab. Unavailable, it says so in place of the controls.
 */
@Composable
public fun MediaSheet(
    name: String,
    room: String?,
    @DrawableRes icon: Int,
    playback: Playback,
    title: String?,
    artist: String?,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier,
    art: ImageBitmap? = null,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    volume: Int? = null,
    onVolumeChange: (Int) -> Unit = {},
    onVolumeChangeFinished: (Int) -> Unit = {},
    onTurnOff: (() -> Unit)? = null,
    isError: Boolean = false,
    isVolumeError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    hasBattery: Boolean = false,
) {
    Column(modifier.fillMaxWidth()) {
        DetailsSheetContent(
            isDisabled = isDisabled && !isUnavailable,
            head = { message ->
                SheetHead(icon = icon, name = name, subLine = message ?: room, isSubLineName = message == null)
            },
        ) {
            if (isUnavailable) {
                UnavailableText(hasBattery = hasBattery)
            } else {
                NowPlaying(icon = icon, art = art, title = title, artist = artist)
                Transport(
                    playback = playback,
                    onPlay = onPlay,
                    onPause = onPause,
                    onPrevious = onPrevious,
                    onNext = onNext,
                )
                // The error line stands under the control that failed (components 7.7).
                if (isError) ErrorLine(text = stringResource(R.string.sheet_error, name))
                volume?.let { percent ->
                    Volume(
                        name = name,
                        volume = percent,
                        isOn = playback != Playback.Off,
                        onChange = onVolumeChange,
                        onChangeFinished = onVolumeChangeFinished,
                        condition = CardCondition(isDisabled = isDisabled, isError = isVolumeError),
                    )
                }
                onTurnOff?.takeIf { playback != Playback.Off }?.let { TurnOff(onTurnOff = it) }
            }
        }
    }
}

@Suppress("LongParameterList") // The volume slab's value, its two callbacks and its states.
@Composable
private fun Volume(
    name: String,
    volume: Int,
    isOn: Boolean,
    onChange: (Int) -> Unit,
    onChangeFinished: (Int) -> Unit,
    condition: CardCondition,
) {
    SheetSection(text = stringResource(R.string.sheet_media_volume))
    Slab(
        icon = R.drawable.icon_volume,
        name = null,
        percent = volume,
        isOn = isOn,
        height = Sizes.volumeSlabHeight,
        valueStyle = TextStyles.headingS,
        description = R.string.sheet_volume_description,
        onChange = onChange,
        onChangeFinished = onChangeFinished,
        condition = condition,
        errorText = stringResource(R.string.sheet_error, name),
    )
}

@Composable
private fun TurnOff(onTurnOff: () -> Unit) {
    QuietButton(
        text = stringResource(R.string.sheet_media_turn_off),
        onTap = onTurnOff,
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.s6),
        haptic = Haptics.run,
    )
}

@Composable
private fun NowPlaying(@DrawableRes icon: Int, art: ImageBitmap?, title: String?, artist: String?) {
    val palette = AppTheme.palette
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s4), verticalAlignment = Alignment.CenterVertically) {
        if (art == null) {
            Box(
                Modifier
                    .size(Sizes.artLarge)
                    .drawBehind { drawCircle(palette.surfaceField) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon = icon,
                    size = scaledIconSize(IconSizes.large),
                    colour = palette.onSurface,
                    description = null,
                )
            }
        } else {
            Image(
                bitmap = art,
                contentDescription = null,
                modifier = Modifier.size(Sizes.artLarge).clip(RoundedCornerShape(Radii.artSheet)),
                contentScale = ContentScale.Crop,
            )
        }
        Column(Modifier.weight(1f)) {
            if (title != null) {
                AppText(
                    text = title,
                    style = TextStyles.headingS,
                    colour = palette.onSurface,
                    maxLines = 2,
                )
            }
            if (artist != null) {
                AppText(
                    text = artist,
                    style = TextStyles.body,
                    colour = palette.onSurfaceMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun Transport(
    playback: Playback,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
) {
    val palette = AppTheme.palette
    val isPlaying = playback == Playback.Playing
    Row(
        Modifier.fillMaxWidth().padding(top = Spacing.s6),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s6, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        onPrevious?.let { previous ->
            TransportDisc(
                icon = R.drawable.icon_previous,
                description = stringResource(R.string.sheet_media_previous),
                onTap = previous,
                haptic = Haptics.run,
                disc = palette.surfaceField,
                content = palette.onSurface,
                isMain = false,
            )
        }
        TransportDisc(
            icon = if (isPlaying) R.drawable.icon_pause else R.drawable.icon_play,
            description = stringResource(if (isPlaying) R.string.sheet_media_pause else R.string.sheet_media_play),
            onTap = if (isPlaying) onPause else onPlay,
            haptic = if (isPlaying) Haptics.toggleOff else Haptics.toggleOn,
            disc = palette.action,
            content = palette.onAction,
            isMain = true,
        )
        onNext?.let { next ->
            TransportDisc(
                icon = R.drawable.icon_next,
                description = stringResource(R.string.sheet_media_next),
                onTap = next,
                haptic = Haptics.run,
                disc = palette.surfaceField,
                content = palette.onSurface,
                isMain = false,
            )
        }
    }
}

// Previous and Next are 56 dp discs with a 24 dp icon; Play or Pause is the 80 dp main action.
@Composable
private fun TransportDisc(
    @DrawableRes icon: Int,
    description: String,
    onTap: () -> Unit,
    haptic: Haptic,
    disc: Color,
    content: Color,
    isMain: Boolean,
) {
    val view = LocalView.current
    val refusal = LocalNotConnected.current
    val palette = AppTheme.palette
    // Not connected, every disc takes the disabled roles and a tap is refused (components 8.4).
    val shownDisc = if (refusal != null) palette.surfaceDisabled else disc
    val shownContent = if (refusal != null) palette.onSurface else content
    val interactionSource = rememberInteractionSource()
    val pressed = rememberPressFraction(interactionSource)
    val pressedDisc =
        if (refusal != null) {
            shownDisc
        } else if (isMain) {
            content.copy(alpha = Alphas.pressedOverlay).compositeOver(disc)
        } else {
            AppTheme.palette.surfacePressed
        }
    val tap =
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            role = Role.Button,
            onClick = {
                if (refusal != null) {
                    refusal.refuse(view)
                } else {
                    haptic.play(view)
                    onTap()
                }
            },
        )
    Box(
        Modifier
            .size(if (isMain) Sizes.transportMain else Sizes.transportSmall)
            .touchTargetOutline()
            .drawBehind { drawCircle(lerp(start = shownDisc, stop = pressedDisc, fraction = pressed())) }
            .semantics { contentDescription = description }
            .then(tap),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon = icon,
            size = scaledIconSize(if (isMain) IconSizes.large else IconSizes.card),
            colour = shownContent,
            description = null,
        )
    }
}
