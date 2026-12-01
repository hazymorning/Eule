package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.palette.Backdrop

/**
 * A room in the All rooms grid (components 4.4): the room card's face and parts, smaller. The name
 * and the [temperature] at the top, the lights and the room-light disc at the bottom. It is at least
 * `Sizes.roomTileHeight` high; the grid gives the tiles of one row the taller height. A sideways drag
 * on it is caught. The rest is as [RoomCard].
 */
@Suppress("LongParameterList") // A room tile takes the states of components 4.4 one by one.
@Composable
public fun RoomTile(
    name: String,
    backdrop: Backdrop,
    temperature: Double?,
    light: RoomLight?,
    onOpen: () -> Unit,
    onToggleLight: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isLightPending: Boolean = false,
    isLightError: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    AppTheme(backdrop = backdrop) {
        RoomTileContent(
            name = name,
            backdrop = backdrop,
            temperature = temperature,
            light = light,
            condition =
            roomLightCondition(
                light = light,
                isPending = isLightPending,
                isError = isLightError,
                isDisabled = isDisabled,
            ),
            message = rememberCardMessage(),
            onOpen = onOpen,
            onToggleLight = onToggleLight,
            onEdit = onEdit,
            modifier = modifier,
            isEditing = isEditing,
            isHidden = isHidden,
            interactionSource = interactionSource ?: remember { MutableInteractionSource() },
        )
    }
}

/** A room tile in its room's palette, with the room light's [condition] and the [message] its lights line shows. */
@Suppress("LongParameterList") // As RoomTile.
@Composable
internal fun RoomTileContent(
    name: String,
    backdrop: Backdrop,
    temperature: Double?,
    light: RoomLight?,
    condition: CardCondition,
    message: CardMessage,
    onOpen: () -> Unit,
    onToggleLight: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    discInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val lights = light?.let { lightsLine(light = it, isError = condition.isError, message = message.text) }
    val isOnImage = backdrop.isImage
    val scrim = remember { TextScrimAnchor() }
    RoomSurface(
        backdrop = backdrop,
        radius = Radii.roomTile,
        description = roomDescription(name = name, temperature = temperature, light = light),
        isEditing = isEditing,
        isHidden = isHidden,
        isWarning = lights?.isWarning == true,
        catchSideways = true,
        onOpen = onOpen,
        onEdit = onEdit,
        interactionSource = interactionSource,
        scrim = scrim,
        modifier = modifier.fillMaxWidth().heightIn(min = Sizes.roomTileHeight),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(Spacing.s4).scrimText(scrim),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            TileTop(name = name, temperature = temperature, isOnImage = isOnImage)
            if (light != null && lights != null) {
                Row(Modifier.fillMaxWidth().padding(top = Spacing.s3), verticalAlignment = Alignment.Bottom) {
                    TileLights(lights = lights, isOnImage = isOnImage, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(Spacing.s3))
                    RoomLightDisc(
                        light = light,
                        room = name,
                        isOnImage = isOnImage,
                        condition = condition,
                        isEditing = isEditing,
                        message = message,
                        onToggle = onToggleLight,
                        onOpenRoom = onOpen,
                        onEdit = onEdit,
                        interactionSource = discInteractionSource,
                    )
                }
            }
        }
    }
}

@Composable
private fun TileTop(name: String, temperature: Double?, isOnImage: Boolean) {
    val palette = AppTheme.palette
    Column(Modifier.clearAndSetSemantics {}) {
        AppText(
            text = name,
            style = TextStyles.strong,
            colour = if (isOnImage) FixedColours.onImage else palette.onSurface,
            maxLines = 2,
        )
        if (temperature != null) {
            AppText(
                text = Formats.measuredTemperature(temperature, LocalConfiguration.current.locales[0]),
                style = TextStyles.support,
                colour = if (isOnImage) FixedColours.onImageMuted else palette.onSurfaceMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TileLights(lights: RoomMeta, isOnImage: Boolean, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    Crossfade(
        targetState = lights,
        modifier = modifier.clearAndSetSemantics {},
        animationSpec = Motion.fade(),
        label = "lights",
    ) { shown ->
        val colour =
            when {
                shown.isWarning && isOnImage -> palette.warningOnImage
                shown.isWarning -> palette.warning
                isOnImage -> FixedColours.onImageMuted
                else -> palette.onSurfaceMuted
            }
        val style = if (shown.isWarning) TextStyles.supportStrong else TextStyles.support
        AppText(text = shown.text, style = style, colour = colour, maxLines = 1)
    }
}

// The lights line of a tile: a short message while it lasts, the error, else "1 light on" or "Lights off".
@Composable
private fun lightsLine(light: RoomLight, isError: Boolean, message: String?): RoomMeta =
    when {
        message != null -> RoomMeta(message)
        isError -> RoomMeta(stringResource(R.string.room_lights_error), isWarning = true)
        else -> RoomMeta(roomLightsText(light))
    }
