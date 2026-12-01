package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.LayoutDirection
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Steps
import io.github.hazymorning.zuhause.design.TextStyles
import kotlin.math.roundToInt

/**
 * The card of a light (components 3.5). A tap toggles; when the light can set its [brightness] (a
 * whole percent; null when it cannot), a sideways drag sets it (components 0.3.4). [isOn] is null
 * while Home Assistant has no value. [hasDetails] shows the details handle: the light can set its
 * brightness, colour or colour temperature. [room] comes before the state on Home. While pending,
 * [isOn] and [brightness] are the command's expectation; in an error, the reported state.
 */
@Composable
public fun LightCard(
    name: String,
    @DrawableRes icon: Int,
    size: CardSize,
    isOn: Boolean?,
    brightness: Int?,
    hasDetails: Boolean,
    onToggle: () -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onBrightnessChangeFinished: (Int) -> Unit,
    onOpenDetails: () -> Unit,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    room: String? = null,
    image: ImageBitmap? = null,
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
    val message = rememberCardMessage()
    val reported = if (isOn == true) (brightness ?: FULL) / FULL.toFloat() else 0f
    val drag =
        rememberValueDragState(
            value = { reported },
            enabled = !isDisabled,
            onChange = onBrightnessChange,
            onChangeFinished = onBrightnessChangeFinished,
            onRefused = { message.refuse(view) },
        )
    LightCardContent(
        name = name,
        icon = icon,
        size = size,
        isOn = isOn,
        brightness = brightness,
        hasDetails = hasDetails,
        condition =
        CardCondition(
            isUnavailable = isUnavailable,
            isDisabled = isDisabled,
            isError = isError,
            isPending = isPending,
        ),
        drag = drag,
        message = message,
        onToggle = onToggle,
        onBrightnessChangeFinished = onBrightnessChangeFinished,
        onOpenDetails = onOpenDetails,
        onOpenUnavailable = onOpenUnavailable,
        onEdit = onEdit,
        edit = edit,
        modifier = modifier,
        room = room,
        image = image,
        interactionSource = interactionSource ?: remember { MutableInteractionSource() },
    )
}

@Composable
internal fun LightCardContent(
    name: String,
    @DrawableRes icon: Int,
    size: CardSize,
    isOn: Boolean?,
    brightness: Int?,
    hasDetails: Boolean,
    condition: CardCondition,
    drag: ValueDragState,
    message: CardMessage,
    onToggle: () -> Unit,
    onBrightnessChangeFinished: (Int) -> Unit,
    onOpenDetails: () -> Unit,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    edit: CardEdit = CardEdit.resting(name = name, size = size),
    room: String? = null,
    image: ImageBitmap? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val drawn = drawnSize(size)
    val draggedPercent by remember(drag) { derivedStateOf { drag.dragged?.let { (it * FULL).roundToInt() } } }
    // From off, a drag lights the card from the first whole percent.
    val isLit = draggedPercent?.let { it > 0 } ?: (isOn == true)
    val percent = lightPercent(percent = draggedPercent ?: brightness, isLit = isLit)
    val isPercentInLine = isPercentInLine(drawn)
    val aside = percent.takeUnless { condition.isUnavailable || isPercentInLine }
    val line =
        lightLine(
            isOn = isOn,
            isLit = isLit,
            condition = condition,
            percent = percent.takeIf { isPercentInLine },
        )
    val fill by animateBrightnessAsState(isOn = isOn, brightness = brightness)
    val colours = rememberCardColours(fill = if (isLit) CardFill.Lit else CardFill.Unlit, condition = condition)
    ErrorHaptic(condition.isError)
    ControlCard(
        name = name,
        icon = icon,
        size = drawn,
        colours = colours,
        condition = condition,
        line = line.shown(message = message, room = room, hasAside = aside != null),
        interactionSource = interactionSource,
        semantics =
        cardSemantics(
            name = name,
            room = room,
            state = message.text ?: lightSpokenState(line = line, percent = percent),
            role = Role.Switch,
            condition = condition,
            isAnnounced = message.text != null,
            actions =
            lightActions(
                isOn = isOn,
                brightness = brightness,
                hasDetails = hasDetails,
                onBrightnessChangeFinished = onBrightnessChangeFinished,
                onOpenDetails = onOpenDetails,
            ),
        ),
        onEdit = onEdit,
        edit = edit,
        modifier =
        modifier.toggleInput(
            isOn = isOn,
            condition = condition,
            message = message,
            onToggle = onToggle,
            onOpenUnavailable = onOpenUnavailable,
            onEdit = onEdit,
            edit = edit,
            interactionSource = interactionSource,
            valueDrag = drag.takeUnless { brightness == null || condition.isUnavailable },
        ),
        image = image,
        aside = aside,
        onOpenDetails = onOpenDetails.takeIf { hasDetails },
        drawAmount = {
            if (brightness != null && isLit && !condition.isUnavailable) {
                drawBrightness(amount = drag.dragged ?: fill, colours = colours, isRtl = isRtl)
            }
        },
    )
}

@Composable
private fun lightPercent(percent: Int?, isLit: Boolean): String? =
    percent?.takeIf { isLit }?.let { Formats.percentage(value = it, locale = LocalConfiguration.current.locales[0]) }

// At one column a wide card drops its aside numeral and shows the percentage in the state line; a large
// one keeps it.
@Composable
private fun isPercentInLine(drawn: CardSize): Boolean =
    when (drawn) {
        CardSize.Small -> true
        CardSize.Wide -> TextStyles.fontScale >= TextStyles.scaleOneColumn
        CardSize.Large -> false
    }

// "On, 75%" for a lit light that can set its brightness; else the state line.
@Composable
private fun lightSpokenState(line: StateLine, percent: String?): String =
    if (percent != null && line.isPlain) {
        stringResource(R.string.card_description, stringResource(R.string.card_on), percent)
    } else {
        line.text
    }

// The state line: the percentage where the card has no aside for it, else "On".
@Composable
private fun lightLine(isOn: Boolean?, isLit: Boolean, condition: CardCondition, percent: String?): StateLine =
    when {
        condition.isUnavailable -> {
            StateLine(text = stringResource(R.string.card_unavailable))
        }

        condition.isError -> {
            StateLine(text = stringResource(R.string.card_error_light), isError = true)
        }

        condition.isPending -> {
            StateLine(text = switchingText(isOn = isOn == true), isPending = true)
        }

        !isLit && isOn == null -> {
            StateLine(text = stringResource(R.string.card_unknown))
        }

        !isLit -> {
            StateLine(text = stringResource(R.string.card_off))
        }

        else -> {
            StateLine(text = percent ?: stringResource(R.string.card_on))
        }
    }

// Brighter and Dimmer by Steps.brightness (Brighter turns an off light on at that step), and Details.
@Composable
private fun lightActions(
    isOn: Boolean?,
    brightness: Int?,
    hasDetails: Boolean,
    onBrightnessChangeFinished: (Int) -> Unit,
    onOpenDetails: () -> Unit,
): List<CustomAccessibilityAction> {
    val brighter = stringResource(R.string.card_brighter_action)
    val dimmer = stringResource(R.string.card_dimmer_action)
    val details = detailsAction(onOpenDetails)
    val current = if (isOn == true) brightness else 0
    return buildList {
        if (brightness != null && current != null) {
            add(
                CustomAccessibilityAction(brighter) {
                    onBrightnessChangeFinished((current + STEP).coerceIn(minimumValue = STEP, maximumValue = FULL))
                    true
                },
            )
            add(
                CustomAccessibilityAction(dimmer) {
                    onBrightnessChangeFinished((current - STEP).coerceIn(minimumValue = 1, maximumValue = FULL))
                    true
                },
            )
        }
        if (hasDetails) add(details)
    }
}

// A reported brightness that differs moves the fill over Motion.stateChange.
@Composable
private fun animateBrightnessAsState(isOn: Boolean?, brightness: Int?): State<Float> =
    animateFloatAsState(
        targetValue = if (isOn == true) (brightness ?: 0) / FULL.toFloat() else 0f,
        animationSpec = Motion.stateChange(),
        label = "brightness",
    )

private fun DrawScope.drawBrightness(amount: Float, colours: CardColours, isRtl: Boolean) {
    val width = size.width * maxOf(a = amount, b = MIN_FILL)
    drawRect(
        color = colours.amount,
        topLeft = Offset(x = if (isRtl) size.width - width else 0f, y = 0f),
        size = Size(width = width, height = size.height),
    )
}

private const val FULL = 100
private val STEP = (Steps.brightness * FULL).roundToInt()

// The brightness fill never draws narrower than this share of the card, so 1 % still shows.
private const val MIN_FILL = 0.03f
