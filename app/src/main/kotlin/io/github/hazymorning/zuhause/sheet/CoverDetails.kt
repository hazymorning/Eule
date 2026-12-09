package io.github.hazymorning.zuhause.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.fractionOf
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.rememberSliderValue
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase

/**
 * How far a blind is open, under the keys that move it ([mainKeys]), where the blind takes a position: a slider from
 * shut to open that tells it itself, while the sheet's head tells whether the blind is open, shut or on its way. The
 * position where the finger lifts is sent once. A blind or a garage door without a position has none; its head tells
 * how far it is open where it reports that.
 */
@Composable
internal fun CoverDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    if (!card.capabilities.canSetPosition) return
    val cover = card.state as? ControlState.Cover
    val isClosed = cover?.phase == CoverPhase.Closed
    val position = cover?.position ?: if (isClosed) 0 else percentOf(1f)
    val opening =
        key(card.key) {
            rememberSliderValue(
                reported = fractionOf(position),
                commit = { send(Command.SetPosition(card.controls, percentOf(it)), true) },
            )
        }
    Slider(
        value = opening.value,
        onValueChange = opening::change,
        description = stringResource(R.string.sheet_opening),
        valueText = Formats.percentage(percentOf(opening.value), LocalConfiguration.current.locales[0]),
        onValueChangeFinished = opening::finish,
        isEnabled = !state.isDisabled,
        // The accent marks a blind that is open, as on its tile.
        isActive = !isClosed,
    )
}
