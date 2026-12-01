package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.drawTextScrim
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.design.palette.Palette
import kotlin.math.roundToInt

/**
 * The surface a room card and a room tile share (components 4.1, 4.4): the room's face with [radius],
 * its press, a tap that opens the room with `Haptics.roomOpen` (in edit mode, its edit sheet without
 * one), and a long press into edit mode. In edit mode it is drawn at `Sizes.editScale`; hidden, as a
 * ghost in a dashed outline. It is one TalkBack node, a Button described by [description]; the
 * room-light disc inside stays a node of its own. The face warns while [isWarning], so that
 * `warningOnImage` holds over an image.
 */
@Suppress("LongParameterList") // A room's surface takes the states of components 4.1 one by one.
@Composable
internal fun RoomSurface(
    backdrop: Backdrop,
    radius: Dp,
    description: String,
    isEditing: Boolean,
    isHidden: Boolean,
    isWarning: Boolean,
    catchSideways: Boolean,
    onOpen: () -> Unit,
    onEdit: (() -> Unit)?,
    interactionSource: MutableInteractionSource,
    scrim: TextScrimAnchor,
    modifier: Modifier = Modifier,
    moves: RoomMoves = RoomMoves(),
    content: @Composable BoxScope.() -> Unit,
) {
    val view = LocalView.current
    val palette = AppTheme.palette
    val outline = palette.outline
    val pressed = rememberPressFraction(interactionSource)
    val scale by animateFloatAsState(
        targetValue = if (isEditing) Sizes.editScale else 1f,
        animationSpec = Motion.editEnter(),
        label = "edit",
    )
    val ghost by animateFloatAsState(
        targetValue = if (isHidden) Alphas.ghost else 1f,
        animationSpec = Motion.stateChange(),
        label = "ghost",
    )
    val shape = RoundedCornerShape(radius)
    val input =
        Modifier.cardInput(
            isEditing = isEditing,
            onTap = {
                if (!isEditing) Haptics.roomOpen.play(view)
                onOpen()
            },
            onTapLabel = null,
            onEdit = onEdit,
            valueDrag = null,
            catchSideways = catchSideways,
            isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl,
            interactionSource = interactionSource,
        )
    val hiddenOutline =
        Modifier.drawWithContent {
            drawContent()
            if (ghost < 1f) {
                val alpha = (1f - ghost) / (1f - Alphas.ghost)
                drawOutline(colour = outline.copy(alpha = alpha), stroke = Strokes.hidden, radius = radius)
            }
        }
    Box(
        modifier
            .scale(scale)
            .then(input)
            .touchTargetOutline()
            .semantics(properties = buttonSemantics(description, if (isEditing) moves.actions() else emptyList()))
            .then(hiddenOutline),
        propagateMinConstraints = true,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .scrimImage(scrim)
                .graphicsLayer { alpha = ghost }
                .clip(shape)
                .drawBehind {
                    drawRoomFace(
                        backdrop = backdrop,
                        palette = palette,
                        isWarning = isWarning,
                        pressed = pressed(),
                        textTop = scrim.textTop,
                    )
                },
        )
        Box(Modifier.graphicsLayer { alpha = ghost }, propagateMinConstraints = true, content = content)
    }
}

private fun buttonSemantics(
    description: String,
    actions: List<CustomAccessibilityAction>,
): SemanticsPropertyReceiver.() -> Unit =
    {
        contentDescription = description
        role = Role.Button
        if (actions.isNotEmpty()) customActions = actions
    }

/**
 * The edit mode's non-drag path for a room card or room tile (components 0.3.7): one position
 * earlier or later, each null where it does not apply.
 */
@Immutable
internal class RoomMoves(val onMoveEarlier: (() -> Unit)? = null, val onMoveLater: (() -> Unit)? = null) {
    @Composable
    fun actions(): List<CustomAccessibilityAction> {
        val earlier = stringResource(R.string.edit_move_earlier_action)
        val later = stringResource(R.string.edit_move_later_action)
        return listOfNotNull(
            onMoveEarlier?.let { move -> moveAction(earlier, move) },
            onMoveLater?.let { move -> moveAction(later, move) },
        )
    }
}

internal fun moveAction(label: String, move: () -> Unit): CustomAccessibilityAction =
    CustomAccessibilityAction(label) {
        move()
        true
    }

/** A text scrim anchor that also hands each new text top to [onTextTop]. */
@Composable
internal fun rememberTextScrimAnchor(onTextTop: (Float) -> Unit): TextScrimAnchor {
    val anchor = remember { TextScrimAnchor() }
    val report by rememberUpdatedState(onTextTop)
    LaunchedEffect(anchor) { snapshotFlow { anchor.textTop }.collect { report(it) } }
    return anchor
}

/** Whether the room's face is its backdrop image, which its text and disc then sit on. */
internal val Backdrop.isImage: Boolean get() = this is BackdropImage

// The face: the image centre-cropped under the room card scrim anchored at [textTop], or the room
// palette's ramp at 160°, darkened while pressed.
private fun DrawScope.drawRoomFace(
    backdrop: Backdrop,
    palette: Palette,
    isWarning: Boolean,
    pressed: Float,
    textTop: Float,
) {
    if (backdrop is BackdropImage) {
        drawCentreCrop(backdrop.sharp)
        drawTextScrim(scrim = if (isWarning) Scrims.roomCardImageWarning else Scrims.roomCardImage, textTop = textTop)
        drawRect(Color.Black.copy(alpha = Alphas.roomCardPressedImage * pressed))
    } else {
        drawRect(roomFaceBrush(palette, size))
        drawRect(palette.onSurface.copy(alpha = Alphas.roomCardPressed * pressed))
    }
}

/** [image] scaled to cover the draw area and centred, as the stored crop covers the window. */
internal fun DrawScope.drawCentreCrop(image: ImageBitmap) {
    val scale = maxOf(a = size.width / image.width, b = size.height / image.height)
    val source = IntSize(width = (size.width / scale).roundToInt(), height = (size.height / scale).roundToInt())
    drawImage(
        image = image,
        srcOffset = IntOffset(x = (image.width - source.width) / 2, y = (image.height - source.height) / 2),
        srcSize = source,
        dstSize = IntSize(width = size.width.roundToInt(), height = size.height.roundToInt()),
    )
}
