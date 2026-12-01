package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.palette.Backdrop

/**
 * A room in the All rooms grid (components 4.4): the room card's face, the room-light disc at the top
 * end (its space kept without lights), and at the bottom, across the full width, the name over the
 * [temperature] and the lights as a lead and value. Every tile has the same height at a font scale
 * ([roomTileHeight]), so the grid lines its rows up without measuring them. A sideways drag on it is
 * caught. The rest is as [RoomCard].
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
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    onTextTop: (Float) -> Unit = {},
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
            moves = RoomMoves(onMoveEarlier = onMoveEarlier, onMoveLater = onMoveLater),
            onTextTop = onTextTop,
            interactionSource = interactionSource ?: remember { MutableInteractionSource() },
        )
    }
}

/** A room tile in its room's palette, with the room light's [condition] and the [message] its meta shows. */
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
    moves: RoomMoves = RoomMoves(),
    onTextTop: (Float) -> Unit = {},
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    discInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val meta = roomMeta(temperature = temperature, light = light, isError = condition.isError, message = message.text)
    val isOnImage = backdrop.isImage
    val scrim = rememberTextScrimAnchor(onTextTop)
    RoomSurface(
        backdrop = backdrop,
        radius = Radii.roomTile,
        description = roomDescription(name = name, temperature = temperature, light = light),
        isEditing = isEditing,
        isHidden = isHidden,
        isWarning = meta.isWarning,
        catchSideways = true,
        onOpen = onOpen,
        onEdit = onEdit,
        interactionSource = interactionSource,
        scrim = scrim,
        moves = moves,
        modifier = modifier.fillMaxWidth().height(roomTileHeight()),
    ) {
        Box(Modifier.fillMaxSize().padding(Spacing.s4)) {
            if (light != null) {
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
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .scrimText(scrim)
                    .clearAndSetSemantics {},
            ) {
                AppText(
                    text = name,
                    style = TextStyles.strong,
                    colour = if (isOnImage) FixedColours.onImage else AppTheme.palette.onSurface,
                    maxLines = 2,
                )
                TileMeta(meta = meta, isOnImage = isOnImage)
            }
        }
    }
}

@Composable
private fun TileMeta(meta: RoomMeta, isOnImage: Boolean) {
    val palette = AppTheme.palette
    Crossfade(targetState = meta, animationSpec = Motion.fade(), label = "meta") { shown ->
        val colour =
            when {
                shown.isWarning && isOnImage -> palette.warningOnImage
                shown.isWarning -> palette.warning
                isOnImage -> FixedColours.onImageMuted
                else -> palette.onSurfaceMuted
            }
        val style = if (shown.isWarning) TextStyles.supportStrong else TextStyles.support
        if (shown.lead != null || shown.value != null) {
            LeadAndValue(lead = shown.lead, value = shown.value, style = style, colour = { colour })
        }
    }
}

/**
 * The height of every room tile at the current font scale (components 4.4): the padding, the disc,
 * `Spacing.s2`, two lines of `strong` and two of `support`. 188 dp at font scale 1, 272 at 2.
 */
@Composable
@ReadOnlyComposable
internal fun roomTileHeight(): Dp {
    val lines =
        with(LocalDensity.current) {
            TextStyles.strong.lineHeight.toDp() * 2 + TextStyles.support.lineHeight.toDp() * 2
        }
    return Spacing.s4 * 2 + Sizes.roomLightDisc + Spacing.s2 + lines
}
