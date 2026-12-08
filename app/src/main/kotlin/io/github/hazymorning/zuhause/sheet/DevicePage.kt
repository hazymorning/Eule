package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.hazymorning.zuhause.card.rememberClimateSteps
import io.github.hazymorning.zuhause.card.status
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.sheet.SheetFoot
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState

/**
 * What a device's sheet shows, as a sheet takes it: the device's name, the one line under it, its keys and controls
 * under the head ([DetailsSheet]), and what goes with no one control at its foot, if anything ([deviceFoot]).
 */
internal class DevicePage(
    val title: String,
    val subtitle: String?,
    val foot: SheetFoot?,
    val content: @Composable ColumnScope.() -> Unit,
)

/**
 * The sheet of [state]'s device. Its head tells how the device is, once, as its tile does: its room, then its state
 * in the tile's words, or the value a finger is setting on the sheet while it holds a control ([HeldStatus]); a scene
 * and a camera, whose tile names only what they are, keep to their room. A thermostat's target, which its keys step,
 * and a lock's code, which its hold sends, live here, so that they outlast what the sheet shows of them. Every control
 * sends through [send] with whether the command is a use of its own; [still] fetches a camera's still.
 */
@Composable
internal fun devicePage(
    state: DetailsSheetUiState,
    send: (Command, Boolean) -> Unit,
    still: suspend (ControlId) -> ByteArray?,
): DevicePage {
    val card = state.card
    val held = remember(card.key) { HeldStatus() }
    val steps = key(card.key) { rememberClimateSteps(card, send) }
    val code = remember(card.key) { TextFieldState() }
    val told = held.text ?: status(card).takeIf { card.type !in unstated || card.state == ControlState.Unavailable }
    return DevicePage(
        title = card.name,
        subtitle = listOfNotNull(card.roomName, told).joinToString(Formats.SEPARATOR).ifEmpty { null },
        foot = deviceFoot(state = state, send = send),
        content = {
            DetailsSheet(state = state, send = send, still = still, held = held, steps = steps, code = code)
        },
    )
}

private val unstated = setOf(CardType.Scene, CardType.Camera)

/**
 * What a sheet's controls tell its head in place of the device's own state: the value a finger is setting, or has
 * just set, such as a brightness on its way to the lamp; none while the head tells the state.
 */
@Stable
internal class HeldStatus {
    var text: String? by mutableStateOf(null)
        private set

    /** Tells the head [value], or the device's own state again where it is null, for as long as the control shows. */
    @Composable
    fun Tell(value: String?) {
        SideEffect { text = value }
        DisposableEffect(this) { onDispose { text = null } }
    }
}
