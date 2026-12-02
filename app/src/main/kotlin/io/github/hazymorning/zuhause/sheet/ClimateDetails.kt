package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.rememberClimateSteps
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.SegmentedChoice
import io.github.hazymorning.zuhause.design.control.Stepper
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.ClimateMode
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState

/**
 * A thermostat's sheet (light-sheet3): the target between minus and plus with the room's temperature under it, then
 * the modes the thermostat reports, Off last, a few to a tray so that each keeps its word whole.
 */
@Composable
internal fun ClimateDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val climate = card.state as? ControlState.Climate
    val steps = rememberClimateSteps(climate?.targetTemperature, card.controls, send)
    val target = steps.target
    val locale = LocalConfiguration.current.locales[0]
    val canStep = target != null && !state.isDisabled
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.grid)) {
        Stepper(
            label = stringResource(R.string.sheet_target),
            value = target?.let { Formats.setTemperature(it, locale) } ?: Formats.UNKNOWN_NUMBER,
            caption =
            climate?.temperature?.let {
                stringResource(R.string.sheet_current, Formats.measuredTemperature(it, locale))
            },
            onDecrease = steps.onCooler,
            onIncrease = steps.onWarmer,
            canDecrease = canStep,
            canIncrease = canStep,
        )
        val trays =
            card.capabilities.climateModes
                .sortedBy { it == ClimateMode.Off }
                .chunked(Counts.modesPerTray)
        trays.forEach { modes ->
            SegmentedChoice(
                options = modes.map { stringResource(modeText(it)) },
                selected = modes.indexOf(climate?.mode).takeIf { it >= 0 },
                onSelect = { send(Command.SetClimateMode(card.controls, modes[it]), true) },
            )
        }
    }
}

private fun modeText(mode: ClimateMode): Int =
    when (mode) {
        ClimateMode.Off -> R.string.card_off
        ClimateMode.Heat -> R.string.sheet_mode_heat
        ClimateMode.Cool -> R.string.sheet_mode_cool
        ClimateMode.HeatCool -> R.string.sheet_mode_heat_cool
        ClimateMode.Auto -> R.string.sheet_mode_auto
        ClimateMode.Dry -> R.string.sheet_mode_dry
        ClimateMode.FanOnly -> R.string.sheet_mode_fan_only
    }
