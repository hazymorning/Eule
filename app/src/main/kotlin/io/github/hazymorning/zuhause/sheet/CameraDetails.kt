package io.github.hazymorning.zuhause.sheet

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.rememberStill
import io.github.hazymorning.zuhause.card.stillTime
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.media.CameraStill
import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * A camera's sheet: its still across the sheet, at once the one its card showed, then fetched again whenever it is
 * `Timing.stillRefreshOpen` old while the sheet is open.
 */
@Composable
internal fun CameraDetails(card: CardUiState, still: suspend (ControlId) -> ByteArray?) {
    val state = rememberStill(card.main, Timing.stillRefreshOpen, still)
    val shown = state.still
    val caption =
        when {
            shown != null -> stringResource(R.string.sheet_camera_taken, stillTime(shown))
            state.isMissing -> stringResource(R.string.sheet_camera_none)
            else -> null
        }
    CameraStill(
        still = shown?.image,
        description = card.name,
        caption = caption,
        isLoading = shown == null && !state.isMissing,
        isMissing = shown == null && state.isMissing,
    )
}
