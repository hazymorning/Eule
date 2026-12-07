package io.github.hazymorning.zuhause

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation3.runtime.NavKey

/**
 * Calls [onLeave] when the user leaves the app of their own choice (update decision S6): the leave hint, then stop
 * with no resume between. Rotation, screen-off, a call or an alarm give no hint; Recents and back resumes first.
 */
@Composable
fun LeaveEffect(isSafe: Boolean, onLeave: () -> Unit) {
    val activity = checkNotNull(LocalActivity.current) as ComponentActivity
    val currentIsSafe by rememberUpdatedState(isSafe)
    val currentOnLeave by rememberUpdatedState(onLeave)
    val hasLeft = remember { BooleanArray(1) } // not state: nothing draws from it
    DisposableEffect(activity) {
        val hint = Runnable { hasLeft[0] = true }
        activity.addOnUserLeaveHintListener(hint)
        onDispose { activity.removeOnUserLeaveHintListener(hint) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { hasLeft[0] = false }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { if (hasLeft[0] && currentIsSafe) currentOnLeave() }
}

/**
 * A leave may install from the tabs, a room, Settings and its pages, the blocks' pages among them; Connect and the
 * proposal never do.
 */
fun NavKey?.isLeaveSafe(): Boolean =
    this?.tab != null ||
        this is RoomKey ||
        this?.isFeaturePage() == true ||
        this is AppearanceKey ||
        this is ServerKey ||
        this is PrivacyKey ||
        this is LicencesKey ||
        this is LicenceKey
