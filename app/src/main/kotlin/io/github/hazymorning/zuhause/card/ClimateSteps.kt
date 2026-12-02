package io.github.hazymorning.zuhause.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.hazymorning.zuhause.design.Steps
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.component.ClimateActivity
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import kotlinx.coroutines.delay

/** The climate target shown on a card or sheet, and its Warmer and Cooler taps. */
internal data class ClimateSteps(
    val target: Double?,
    val isStepping: Boolean,
    val onWarmer: () -> Unit,
    val onCooler: () -> Unit,
)

// A step moves the shown target at once; the command goes out `Timing.climateDebounce` after the last tap.
@Composable
internal fun rememberClimateSteps(
    reported: Double?,
    controls: List<ControlId>,
    send: (Command, Boolean) -> Unit,
): ClimateSteps {
    var stepped by remember { mutableStateOf<Double?>(null) }
    val target = stepped ?: reported
    LaunchedEffect(stepped) {
        stepped?.let { temperature ->
            delay(Timing.climateDebounce)
            send(Command.SetTemperature(controls, temperature), true)
            stepped = null
        }
    }
    return ClimateSteps(
        target = target,
        isStepping = stepped != null,
        onWarmer = { target?.let { stepped = it + Steps.temperature } },
        onCooler = { target?.let { stepped = it - Steps.temperature } },
    )
}

/** What a thermostat is doing: off, heating while its target is above the room, else idle. */
internal fun climateActivity(climate: ControlState.Climate?): ClimateActivity {
    val current = climate?.temperature
    val target = climate?.targetTemperature
    return when {
        climate?.isOn != true -> ClimateActivity.Off
        current != null && target != null && target > current -> ClimateActivity.Heating
        else -> ClimateActivity.Idle
    }
}
