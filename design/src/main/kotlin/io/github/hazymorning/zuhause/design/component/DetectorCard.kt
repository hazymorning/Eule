package io.github.hazymorning.zuhause.design.component

import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.R

/**
 * The card of a door, window, motion, water, smoke, gas or carbon monoxide detector (components
 * 3.12): it shows whether something is open or detected, and a tap opens its sheet. [isDetected]
 * is null while Home Assistant has no value. Water, smoke, gas and carbon monoxide detected turn
 * the whole card into a warning surface, announced when it appears.
 */
@Composable
public fun DetectorCard(
    name: String,
    size: CardSize,
    kind: DetectorKind,
    isDetected: Boolean?,
    onOpenDetails: () -> Unit,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    room: String? = null,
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
            sizes = smallAndWide,
            onEdit = onEdit,
            onMoveEarlier = onMoveEarlier,
            onMoveLater = onMoveLater,
            onResize = onResize,
            onHide = onHide,
            onShow = onShow,
            onPin = onPin,
            onUnpin = onUnpin,
        )
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val message = rememberCardMessage()
    val condition = CardCondition(isUnavailable = isUnavailable, isDisabled = isDisabled)
    val text =
        when {
            condition.isUnavailable -> stringResource(R.string.card_unavailable)
            isDetected == null -> stringResource(R.string.card_unknown)
            else -> stringResource(detectorText(kind = kind, isDetected = isDetected))
        }
    val isWarning = isDetected == true && kind.warns
    val fill =
        when {
            isWarning -> CardFill.Warning
            isDetected == true -> CardFill.Lit
            else -> CardFill.Unlit
        }
    ControlCard(
        name = name,
        icon = detectorIcon(kind = kind, isDetected = isDetected == true),
        size = drawnSize(size.atMost(CardSize.Wide)),
        colours = rememberCardColours(fill = fill, condition = condition),
        condition = condition,
        line = StateLine(text = text).shown(message = message, room = room),
        interactionSource = source,
        semantics =
        cardSemantics(
            name = name,
            room = room,
            state = message.text ?: text,
            role = Role.Button,
            condition = condition,
            isAnnounced = isWarning || message.text != null,
        ),
        onEdit = onEdit,
        edit = edit,
        modifier =
        modifier.tapInput(
            condition = condition,
            message = message,
            onOpenUnavailable = onOpenUnavailable,
            onEdit = onEdit,
            edit = edit,
            interactionSource = source,
            operation = onOpenDetails,
        ),
    )
}

// What each kind says when clear and when detected.
private val detectorTexts =
    mapOf(
        DetectorKind.Door to (R.string.card_detector_closed to R.string.card_detector_open),
        DetectorKind.GarageDoor to (R.string.card_detector_closed to R.string.card_detector_open),
        DetectorKind.Window to (R.string.card_detector_closed to R.string.card_detector_open),
        DetectorKind.Motion to (R.string.card_detector_no_motion to R.string.card_detector_motion),
        DetectorKind.Moisture to (R.string.card_detector_dry to R.string.card_detector_water),
        DetectorKind.Smoke to (R.string.card_detector_no_smoke to R.string.card_detector_smoke),
        DetectorKind.Gas to (R.string.card_detector_no_gas to R.string.card_detector_gas),
        DetectorKind.CarbonMonoxide to
            (R.string.card_detector_no_carbon_monoxide to R.string.card_detector_carbon_monoxide),
        DetectorKind.Other to (R.string.card_off to R.string.card_on),
    )

/** What a detector of [kind] says, clear or detected (components 3.12); sheets list it as a reading. */
@StringRes
public fun detectorText(kind: DetectorKind, isDetected: Boolean): Int =
    detectorTexts.getValue(kind).let { (clear, detected) -> if (isDetected) detected else clear }

private fun detectorIcon(kind: DetectorKind, isDetected: Boolean): Int =
    when (kind) {
        DetectorKind.Door -> if (isDetected) R.drawable.icon_door_open else R.drawable.icon_door_closed
        DetectorKind.GarageDoor -> R.drawable.icon_garage
        DetectorKind.Window -> R.drawable.icon_window
        DetectorKind.Motion -> R.drawable.icon_motion
        DetectorKind.Moisture -> R.drawable.icon_leak
        DetectorKind.Smoke, DetectorKind.Gas, DetectorKind.CarbonMonoxide -> R.drawable.icon_smoke
        DetectorKind.Other -> R.drawable.icon_detector
    }
