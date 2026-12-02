package io.github.hazymorning.zuhause.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.hazymorning.zuhause.design.Steps
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.control.rememberSliderValue
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState
import kotlinx.coroutines.delay
import kotlin.math.roundToLong

/** The climate target shown on a card or sheet, and its Warmer and Cooler taps, each while the range has room. */
internal data class ClimateSteps(
    val target: Double?,
    val isStepping: Boolean,
    val canWarm: Boolean,
    val canCool: Boolean,
    val onWarmer: () -> Unit,
    val onCooler: () -> Unit,
)

// A step moves the shown target at once by the thermostat's own step, within its range; the command goes out
// `Timing.climateDebounce` after the last tap, and the target stays until the thermostat reports it.
@Composable
internal fun rememberClimateSteps(card: CardUiState, send: (Command, Boolean) -> Unit): ClimateSteps {
    val capabilities = card.capabilities
    val step = capabilities.temperatureStep?.takeIf { it > 0.0 } ?: Steps.temperature
    val lowest = capabilities.minTemperature ?: Double.NEGATIVE_INFINITY
    val highest = capabilities.maxTemperature ?: Double.POSITIVE_INFINITY
    val target =
        rememberSliderValue(
            reported = (card.state as? ControlState.Climate)?.targetTemperature,
            commit = { temperature -> temperature?.let { send(Command.SetTemperature(card.controls, it), true) } },
        )
    var taps by remember { mutableIntStateOf(0) }
    LaunchedEffect(taps) {
        if (taps > 0) {
            delay(Timing.climateDebounce)
            target.finish()
        }
    }
    val shown = target.value
    val stepped = { by: Double ->
        shown?.let { from ->
            val next = ((from + by) / step).roundToLong() * step
            target.change(next.coerceAtMost(highest).coerceAtLeast(lowest))
            taps++
        }
    }
    return ClimateSteps(
        target = shown,
        isStepping = target.isAdjusting,
        canWarm = shown != null && shown < highest,
        canCool = shown != null && shown > lowest,
        onWarmer = { stepped(step) },
        onCooler = { stepped(-step) },
    )
}
