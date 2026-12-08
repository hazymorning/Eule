package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.control.TextField
import io.github.hazymorning.zuhause.design.sheet.SheetMessage
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.LockPhase

/**
 * A lock's controls: the code field where the lock asks for one, then how its action at the sheet's foot runs, which
 * locks or unlocks after a hold of about a second. The [code] lives in memory only, never in the saved state.
 */
@Composable
internal fun LockDetails(state: DetailsSheetUiState, code: TextFieldState) {
    val card = state.card
    val isLocked = (card.state as? ControlState.Lock)?.phase == LockPhase.Locked
    if (card.capabilities.needsCode) {
        TextField(
            state = code,
            placeholder = stringResource(R.string.sheet_code),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            isSecret = true,
        )
    }
    SheetMessage(stringResource(if (isLocked) R.string.sheet_hold_unlock else R.string.sheet_hold_lock))
}
