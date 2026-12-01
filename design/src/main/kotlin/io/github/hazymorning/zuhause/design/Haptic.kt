package io.github.hazymorning.zuhause.design

import android.os.Build
import android.view.View
import androidx.compose.runtime.Immutable

/** One haptic token: the feedback constant for API 34 and later, for API 30 to 33, and for API 29. */
@Immutable
public class Haptic internal constructor(private val api34: Int, private val api30: Int, private val api29: Int) {
    /**
     * Plays it on [view]. The system's touch-feedback setting applies; components switch Compose's
     * own feedback off, so nothing plays twice.
     */
    public fun play(view: View) {
        val constant =
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> api34
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> api30
                else -> api29
            }
        view.performHapticFeedback(constant)
    }
}
