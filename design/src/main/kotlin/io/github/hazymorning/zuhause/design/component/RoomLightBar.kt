package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Steps
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.TextStyles
import kotlin.math.roundToInt

/**
 * The room light at the top of a room (components 4.6): a tap turns every light off when any is on,
 * else on; a sideways drag sets the brightness of the lights that are on, or turns on those that can
 * set it (components 0.3.4). The `litFill` shows the mean brightness of the lights that are on. In
 * edit mode it is shown and takes no input. For the room transition, [containerColour] replaces
 * the fill's role and [detailAlpha] fades the name, the state line and the brightness fill; both are
 * read only in the draw phase.
 */
@Suppress("LongParameterList") // The bar takes the states of components 4.6 one by one.
@Composable
public fun RoomLightBar(
    light: RoomLight,
    onToggle: () -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onBrightnessChangeFinished: (Int) -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isPending: Boolean = false,
    isError: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    containerColour: ColorProducer? = null,
    detailAlpha: () -> Float = { 1f },
    interactionSource: MutableInteractionSource? = null,
) {
    val view = LocalView.current
    val message = rememberCardMessage()
    val reported = reportedBrightness(light)
    val drag =
        rememberValueDragState(
            value = { reported },
            enabled = !isDisabled,
            onChange = onBrightnessChange,
            onChangeFinished = onBrightnessChangeFinished,
            onRefused = { message.refuse(view) },
        )
    val condition = roomLightCondition(light = light, isPending = isPending, isError = isError, isDisabled = isDisabled)
    RoomLightBarContent(
        light = light,
        condition = condition,
        drag = drag,
        message = message,
        onToggle = onToggle,
        onBrightnessChangeFinished = onBrightnessChangeFinished,
        onEdit = onEdit,
        modifier = modifier,
        isEditing = isEditing,
        containerColour = containerColour,
        detailAlpha = detailAlpha,
        interactionSource = interactionSource ?: remember { MutableInteractionSource() },
    )
}

/** The room-light bar with its [drag] and the [message] its state line shows. */
@Suppress("LongParameterList") // As RoomLightBar.
@Composable
internal fun RoomLightBarContent(
    light: RoomLight,
    condition: CardCondition,
    drag: ValueDragState,
    message: CardMessage,
    onToggle: () -> Unit,
    onBrightnessChangeFinished: (Int) -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isEditing: Boolean = false,
    containerColour: ColorProducer? = null,
    detailAlpha: () -> Float = { 1f },
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val draggedPercent by remember(drag) { derivedStateOf { drag.dragged?.let { (it * FULL).roundToInt() } } }
    // From off, a drag lights the bar from the first whole percent.
    val isLit = draggedPercent?.let { it > 0 } ?: light.isOn
    val colours = rememberCardColours(fill = if (isLit) CardFill.Lit else CardFill.Unlit, condition = condition)
    val line = barLine(light = light, condition = condition, percent = draggedPercent)
    val shown = message.text?.let { StateLine(text = it) } ?: line
    val hasFill = light.canSetBrightness && !condition.isUnavailable
    val semantics =
        cardSemantics(
            name = stringResource(R.string.room_light_name),
            room = null,
            state = message.text ?: barSpokenState(light = light, line = line),
            role = Role.Switch,
            condition = condition,
            isAnnounced = message.text != null,
            actions = barActions(light = light, onChangeFinished = onBrightnessChangeFinished),
        )
    val input =
        if (isEditing) {
            Modifier
        } else {
            Modifier.toggleInput(
                isOn = light.isOn,
                condition = condition,
                message = message,
                onToggle = onToggle,
                onOpenUnavailable = {},
                onEdit = onEdit,
                interactionSource = interactionSource,
                valueDrag = drag.takeIf { hasFill },
            )
        }
    val surface =
        Modifier.barSurface(
            colours = colours,
            condition = condition,
            showsFill = hasFill && isLit,
            dragged = { drag.dragged },
            reported = reportedBrightness(light),
            containerColour = containerColour,
            detailAlpha = detailAlpha,
            pressed = rememberPressFraction(interactionSource),
        )
    Row(
        modifier
            .then(input)
            .fillMaxWidth()
            .heightIn(min = Sizes.roomLightBarHeight)
            .touchTargetOutline()
            .clip(RoundedCornerShape(Radii.card))
            .semantics(mergeDescendants = true, properties = semantics)
            .then(surface)
            .padding(horizontal = Spacing.s5),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon = R.drawable.icon_light_ceiling,
            size = scaledIconSize(IconSizes.wide),
            colour = colours.icon,
            description = null,
        )
        Column(
            Modifier
                .weight(1f)
                .padding(vertical = Spacing.s4)
                .graphicsLayer { alpha = detailAlpha() }
                .clearAndSetSemantics {},
        ) {
            AppText(
                text = stringResource(R.string.room_light_name),
                style = TextStyles.strong,
                colour = { colours.name },
                maxLines = 2,
            )
            CardStateLine(line = shown, colours = colours)
        }
    }
}

// The bar's fill (or the room transition's container colour) and press, the brightness fill (the
// dragged value while a drag runs), and the unavailable or error outline.
@Suppress("LongParameterList") // The parts of the surface, as the bar passes them on.
@Composable
private fun Modifier.barSurface(
    colours: CardColours,
    condition: CardCondition,
    showsFill: Boolean,
    dragged: () -> Float?,
    reported: Float,
    containerColour: ColorProducer?,
    detailAlpha: () -> Float,
    pressed: () -> Float,
): Modifier {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val outline = AppTheme.palette.outline
    val brightness by animateFloatAsState(reported, Motion.stateChange(), label = "fill")
    val errorAlpha by animateFloatAsState(
        targetValue = if (condition.isError) 1f else 0f,
        animationSpec = Motion.stateChange(),
        label = "error",
    )
    return drawBehind {
        val pressedFill = lerp(start = colours.fill, stop = colours.pressedFill, fraction = pressed())
        drawRect(containerColour?.invoke() ?: pressedFill)
        if (showsFill) {
            val width = size.width * maxOf(a = dragged() ?: brightness, b = MIN_FILL)
            drawRect(
                color = colours.amount.copy(alpha = detailAlpha()),
                topLeft = Offset(x = if (isRtl) size.width - width else 0f, y = 0f),
                size = Size(width = width, height = size.height),
            )
        }
    }.drawWithContent {
        drawContent()
        if (condition.isUnavailable) drawOutline(colour = outline, stroke = Strokes.unavailable, radius = Radii.card)
        if (errorAlpha > 0f) {
            drawOutline(colour = colours.warning.copy(alpha = errorAlpha), width = Strokes.error, radius = Radii.card)
        }
    }
}

// "1 of 3 on · 75%", "Lights off", or the pending, error or unavailable line.
@Composable
private fun barLine(light: RoomLight, condition: CardCondition, percent: Int?): StateLine {
    val locale = LocalConfiguration.current.locales[0]
    return when {
        condition.isUnavailable -> {
            StateLine(text = stringResource(R.string.card_unavailable))
        }

        condition.isError -> {
            StateLine(text = stringResource(R.string.room_lights_error), isError = true)
        }

        condition.isPending -> {
            StateLine(text = switchingText(isOn = light.isOn), isPending = true)
        }

        percent != null -> {
            // While a drag runs: the lights it sets (those on, else every dimmable one) and its value.
            val set = if (light.isOn) light.on else light.dimmable
            val parts =
                listOf(
                    stringResource(R.string.room_lights_of_on, set, light.count),
                    Formats.percentage(value = percent, locale = locale),
                )
            StateLine(text = parts.joinToString(Formats.SEPARATOR))
        }

        else -> {
            val parts =
                listOfNotNull(
                    roomLightState(light),
                    light.brightness?.takeIf { light.isOn }?.let { Formats.percentage(value = it, locale = locale) },
                )
            StateLine(text = parts.joinToString(Formats.SEPARATOR))
        }
    }
}

// "1 of 3 on, 75%": TalkBack reads the parts apart.
@Composable
private fun barSpokenState(light: RoomLight, line: StateLine): String =
    if (line.isPlain && light.isOn && light.brightness != null) {
        stringResource(
            R.string.card_description,
            roomLightState(light),
            Formats.percentage(light.brightness, LocalConfiguration.current.locales[0]),
        )
    } else {
        line.text
    }

// Brighter and Dimmer by Steps.brightness; Brighter on lights that are off turns them on at that step.
@Composable
private fun barActions(light: RoomLight, onChangeFinished: (Int) -> Unit): List<CustomAccessibilityAction> {
    if (!light.canSetBrightness) return emptyList()
    val current = if (light.isOn) light.brightness ?: 0 else 0
    val brighter = stringResource(R.string.card_brighter_action)
    val dimmer = stringResource(R.string.card_dimmer_action)
    return listOf(
        CustomAccessibilityAction(brighter) {
            onChangeFinished((current + STEP).coerceIn(minimumValue = STEP, maximumValue = FULL))
            true
        },
        CustomAccessibilityAction(dimmer) {
            onChangeFinished((current - STEP).coerceAtLeast(0))
            true
        },
    )
}

private fun reportedBrightness(light: RoomLight): Float =
    if (light.isOn) (light.brightness ?: 0) / FULL.toFloat() else 0f

private const val FULL = 100
private val STEP = (Steps.brightness * FULL).roundToInt()

// The fill never draws narrower than this share of the bar, so 1 % still shows.
private const val MIN_FILL = 0.03f
