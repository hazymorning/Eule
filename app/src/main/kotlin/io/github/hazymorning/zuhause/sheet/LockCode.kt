package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.control.TextField

/**
 * The code field of a lock that asks for one, just before the hold that sends the code ([mainKeys]), whose words say
 * how it runs. The [code] lives in memory only, never in the saved state.
 */
@Composable
internal fun LockCode(state: DetailsSheetUiState, code: TextFieldState) {
    if (!state.card.capabilities.needsCode) return
    TextField(
        state = code,
        placeholder = stringResource(R.string.sheet_code),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        isSecret = true,
    )
}
