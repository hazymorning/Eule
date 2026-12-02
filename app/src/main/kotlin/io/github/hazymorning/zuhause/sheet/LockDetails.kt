package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.control.HoldButton
import io.github.hazymorning.zuhause.design.control.TextField
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.LockPhase

/**
 * A lock's sheet: the code field when the lock asks for one, then the button that locks or unlocks after a hold of
 * about a second, terracotta while the lock stands open. The code lives in memory only, never in the saved state.
 */
@Composable
internal fun LockDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val isLocked = (card.state as? ControlState.Lock)?.phase == LockPhase.Locked
    val code = remember(card.key) { TextFieldState() }
    if (card.capabilities.needsCode) {
        TextField(
            state = code,
            placeholder = stringResource(R.string.sheet_code),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            isSecret = true,
        )
    }
    HoldButton(
        label = stringResource(if (isLocked) R.string.sheet_hold_unlock else R.string.sheet_hold_lock),
        glyph = if (isLocked) Glyph.LockOpen else Glyph.LockClosed,
        onHeld = {
            val entered = code.text.toString().ifEmpty { null }
            send(if (isLocked) Command.Unlock(card.controls, entered) else Command.Lock(card.controls, entered), true)
        },
        isWarning = !isLocked,
    )
}
