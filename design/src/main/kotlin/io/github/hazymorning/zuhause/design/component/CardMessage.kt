package io.github.hazymorning.zuhause.design.component

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Timing
import kotlinx.coroutines.delay

/**
 * A short line that replaces a card's state line for `Timing.stateLineDwell` ("Not connected",
 * "Hold to unlock"); a new one restarts the dwell.
 */
@Stable
internal class CardMessage(private val notConnected: String, initial: String? = null) {
    var text: String? by mutableStateOf(initial)
        private set
    var shown: Int by mutableIntStateOf(0)
        private set

    fun show(text: String) {
        this.text = text
        shown++
    }

    fun clear() {
        text = null
    }

    /**
     * A tap on a card: on an unavailable card it opens the unavailable sheet; on a disabled one it
     * sends nothing and says "Not connected" with `Haptics.notConnected` (components 3.3); else
     * [operation].
     */
    fun operate(condition: CardCondition, view: View, onOpenUnavailable: () -> Unit, operation: () -> Unit) {
        when {
            condition.isUnavailable -> onOpenUnavailable()
            condition.isDisabled -> refuse(view)
            else -> operation()
        }
    }

    /**
     * A tap on a hold surface: it explains the hold ("Hold to unlock") unless a command is under way.
     */
    fun explainHold(condition: CardCondition, view: View, text: String, onOpenUnavailable: () -> Unit) {
        operate(condition = condition, view = view, onOpenUnavailable = onOpenUnavailable) {
            if (!condition.isPending) show(text)
        }
    }

    /** A command refused because the connection is not Connected. */
    fun refuse(view: View) {
        Haptics.notConnected.play(view)
        show(notConnected)
    }
}

@Composable
internal fun rememberCardMessage(initial: String? = null): CardMessage {
    val notConnected = stringResource(R.string.card_not_connected)
    val message = remember { CardMessage(notConnected = notConnected, initial = initial) }
    LaunchedEffect(message.shown) {
        if (message.shown > 0) {
            delay(Timing.stateLineDwell)
            message.clear()
        }
    }
    return message
}
