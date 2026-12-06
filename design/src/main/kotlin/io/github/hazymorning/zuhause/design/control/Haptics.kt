package io.github.hazymorning.zuhause.design.control

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * The app's haptics as one system, one feel for each kind of touch: something switched on or off clicks as a toggle,
 * a slider reaching an end, a step and a choice tick, each step of a slowly moved slider ticks lightly, a scene or
 * script that runs and a hold that completes confirm, and a command that failed rejects. The phone's settings decide whether they are felt.
 */
@Stable
public class Haptics internal constructor(private val feedback: HapticFeedback) {
    /** Something was switched on, or off unless [isOn]. */
    public fun toggle(isOn: Boolean) {
        feedback.performHapticFeedback(if (isOn) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
    }

    /** A slider reached an end or was taken by a hold; a step or a choice was made. */
    public fun tick() {
        feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    /** A slow finger moved a slider by one step. */
    public fun step() {
        feedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    }

    /** A scene or script started; a hold ran its action. */
    public fun confirm() {
        feedback.performHapticFeedback(HapticFeedbackType.Confirm)
    }

    /** A command did not take effect, or a choice could not be undone, as the last of those chosen. */
    public fun reject() {
        feedback.performHapticFeedback(HapticFeedbackType.Reject)
    }
}

/** The [Haptics] of the screen this is composed in. */
@Composable
public fun rememberHaptics(): Haptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { Haptics(feedback) }
}
