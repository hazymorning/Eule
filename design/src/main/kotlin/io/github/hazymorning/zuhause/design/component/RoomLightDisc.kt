package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes

/**
 * The room-light switch on a room card or tile (components 4.2): a tap turns every light of the
 * room off when any is on, else on. On an image face it sits on `FixedColours.imageControl`. While
 * disabled a tap says "Not connected" through [message], which the card's meta line shows; while
 * every light is unavailable a tap opens the room. In edit mode it is shown and takes no input. It
 * is a TalkBack node of its own: "Lights in Living Room, 1 of 3 on".
 */
@Suppress("LongParameterList") // The disc takes the states of components 4.2 one by one.
@Composable
internal fun RoomLightDisc(
    light: RoomLight,
    room: String,
    isOnImage: Boolean,
    condition: CardCondition,
    isEditing: Boolean,
    message: CardMessage,
    onToggle: () -> Unit,
    onOpenRoom: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val colours = rememberDiscColours(isLit = light.isOn, condition = condition, isOnImage = isOnImage)
    val description = stringResource(R.string.room_light_description, room, roomLightState(light))
    val tap =
        discTap(
            light = light,
            condition = condition,
            message = message,
            onToggle = onToggle,
            onOpenRoom = onOpenRoom,
        )
    val input =
        if (isEditing) {
            Modifier
        } else {
            Modifier.cardInput(
                isEditing = false,
                onTap = tap,
                onTapLabel = null,
                onEdit = onEdit,
                valueDrag = null,
                catchSideways = false,
                isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl,
                interactionSource = interactionSource,
            )
        }
    Box(
        modifier
            .then(input)
            .size(Sizes.roomLightDisc)
            .touchTargetOutline()
            .semantics(mergeDescendants = true, properties = discSemantics(description, condition))
            .discSurface(
                colours = colours,
                condition = condition,
                isOnImage = isOnImage,
                pressed = rememberPressFraction(interactionSource),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon = R.drawable.icon_light_ceiling,
            size = scaledIconSize(IconSizes.wide),
            colour = colours.icon,
            description = null,
        )
    }
}

private fun discSemantics(description: String, condition: CardCondition): SemanticsPropertyReceiver.() -> Unit =
    {
        contentDescription = description
        role = Role.Switch
        if (condition.isPending || condition.isError) liveRegion = LiveRegionMode.Polite
    }

// Unavailable: the room opens. Disabled: "Not connected". Else the room light toggles.
@Composable
private fun discTap(
    light: RoomLight,
    condition: CardCondition,
    message: CardMessage,
    onToggle: () -> Unit,
    onOpenRoom: () -> Unit,
): () -> Unit {
    val view = LocalView.current
    return {
        when {
            condition.isUnavailable -> {
                onOpenRoom()
            }

            condition.isDisabled -> {
                message.refuse(view)
            }

            else -> {
                (if (light.isOn) Haptics.toggleOff else Haptics.toggleOn).play(view)
                onToggle()
            }
        }
    }
}

// The disc's fill and press, its unavailable or error outline, and the pending ring around it.
@Composable
private fun Modifier.discSurface(
    colours: CardColours,
    condition: CardCondition,
    isOnImage: Boolean,
    pressed: () -> Float,
): Modifier {
    val palette = AppTheme.palette
    val errorAlpha by animateFloatAsState(
        targetValue = if (condition.isError) 1f else 0f,
        animationSpec = Motion.stateChange(),
        label = "error",
    )
    val outline = if (isOnImage) FixedColours.onImageMuted else palette.outline
    val turn = if (condition.isPending) pendingTurn() else { -> 0f }
    val radius = Sizes.roomLightDisc / 2
    return drawBehind {
        drawCircle(lerp(start = colours.fill, stop = colours.pressedFill, fraction = pressed()))
    }.drawWithContent {
        drawContent()
        if (condition.isUnavailable) drawOutline(colour = outline, stroke = Strokes.unavailable, radius = radius)
        if (errorAlpha > 0f) {
            drawOutline(colour = colours.warning.copy(alpha = errorAlpha), width = Strokes.error, radius = radius)
        }
        if (condition.isPending) drawPendingRing(colour = colours.icon, turn = turn())
    }
}

/** "1 of 3 on", or "Lights off" ("Light off" for one light). */
@Composable
internal fun roomLightState(light: RoomLight): String =
    when {
        light.isOn -> stringResource(R.string.room_lights_of_on, light.on, light.count)
        light.count == 1 -> stringResource(R.string.room_light_off)
        else -> stringResource(R.string.room_lights_off)
    }

/** "1 light on", or as [roomLightState] when none is on; "Lights not reachable" when every one is unavailable. */
@Composable
internal fun roomLightsText(light: RoomLight): String =
    when {
        light.isUnavailable -> stringResource(R.string.room_lights_not_reachable)
        light.isOn -> pluralStringResource(id = R.plurals.room_lights_on, count = light.on, light.on)
        else -> roomLightState(light)
    }

@Composable
private fun pendingTurn(): () -> Float {
    val turn by rememberInfiniteTransition(label = "pending").animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = Motion.pendingSpin(),
        label = "turn",
    )
    return { turn }
}

// A PendingRing-style track and arc on a circle 4 dp inside the disc's edge, on its own fill, in the
// disc's icon colour (components 4.2).
private fun DrawScope.drawPendingRing(colour: Color, turn: Float) {
    val width = Strokes.ring.toPx()
    val radius = size.minDimension / 2 - Spacing.s1.toPx()
    val topLeft = Offset(x = center.x - radius, y = center.y - radius)
    drawCircle(color = colour.copy(alpha = Alphas.ringTrack), radius = radius, style = Stroke(width))
    rotate(turn) {
        drawArc(
            color = colour,
            startAngle = TWELVE_O_CLOCK,
            sweepAngle = FULL_TURN * ARC,
            useCenter = false,
            topLeft = topLeft,
            size = Size(width = radius * 2, height = radius * 2),
            style = Stroke(width = width, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun rememberDiscColours(isLit: Boolean, condition: CardCondition, isOnImage: Boolean): CardColours {
    val palette = AppTheme.palette
    val roles = palette.cardRoles(fill = if (isLit) CardFill.Lit else CardFill.Unlit, condition = condition)
    val target =
        if (isOnImage) {
            roles.onImage(isLit = isLit, condition = condition, warning = palette.warningOnImage)
        } else {
            roles.copy(warning = if (isLit) palette.warningOnLit else palette.warning)
        }
    val colours = remember { CardColours(target) }
    LaunchedEffect(target) { colours.animateTo(target) }
    return colours
}

// On an image face an unlit disc sits on imageControl in onImage (muted while unavailable), and an
// off disc's error shows in warningOnImage; a lit disc keeps warningOnLit.
private fun CardColours.Roles.onImage(isLit: Boolean, condition: CardCondition, warning: Color): CardColours.Roles {
    val canPress = condition.isOperable && !condition.isPending && !condition.isError
    val roles =
        when {
            isLit -> this
            condition.isUnavailable -> copy(fill = FixedColours.imageControl, icon = FixedColours.onImageMuted)
            condition.isDisabled -> copy(fill = FixedColours.imageControl, icon = FixedColours.onImageMuted)
            else -> copy(fill = FixedColours.imageControl, icon = FixedColours.onImage)
        }
    val pressedFill =
        when {
            isLit -> roles.pressedFill
            canPress -> imageControlPressed
            else -> roles.fill
        }
    return roles.copy(pressedFill = pressedFill, warning = if (isLit) roles.warning else warning)
}

private val imageControlPressed =
    FixedColours.onImage.copy(alpha = Alphas.pressedOverlay).compositeOver(FixedColours.imageControl)

private const val FULL_TURN = 360f
private const val TWELVE_O_CLOCK = -90f

// The arc's share of the circle, as on the pending ring.
private const val ARC = 0.35f
