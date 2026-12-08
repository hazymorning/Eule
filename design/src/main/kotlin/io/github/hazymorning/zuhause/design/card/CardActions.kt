package io.github.hazymorning.zuhause.design.card

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Steps

/**
 * What TalkBack offers on a device card's front besides turning it over: the card's round button, such as turning a
 * light on or off, and its [next] where given, opening its details ([onOpen]), and a light's brightness a tenth up or
 * down while it is on. A device that cannot be reached offers only its details, which a tap opens; a lock's hold
 * button offers its own long press on the back.
 */
@Composable
internal fun cardActions(
    action: CardAction,
    control: CardControl?,
    onOpen: () -> Unit,
    isOffline: Boolean,
    next: CardAction.Tap? = null,
): List<CustomAccessibilityAction> {
    val details = stringResource(R.string.control_details)
    val brighter = stringResource(R.string.control_brighter)
    val dimmer = stringResource(R.string.control_dimmer)
    val brightness = (control as? CardControl.Brightness)?.takeIf { it.isShown && !isOffline }?.level
    return buildList {
        if (action is CardAction.Tap && !isOffline) {
            add(CustomAccessibilityAction(label = action.description) { true.also { action.onTap() } })
        }
        if (next != null && !isOffline) {
            add(CustomAccessibilityAction(label = next.description) { true.also { next.onTap() } })
        }
        if (!isOffline) add(CustomAccessibilityAction(label = details) { true.also { onOpen() } })
        if (brightness != null) {
            add(CustomAccessibilityAction(label = brighter) { true.also { brightness.nudge(Steps.brightness) } })
            add(CustomAccessibilityAction(label = dimmer) { true.also { brightness.nudge(-Steps.brightness) } })
        }
    }
}

// The level moved [by] a share of its range and sent, as a tap on the slider would.
private fun CardLevel.nudge(by: Float) {
    onChange((value + by).coerceIn(minimumValue = 0f, maximumValue = 1f))
    onChangeFinished()
}
