package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.ClimateSteps
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.DropdownRow
import io.github.hazymorning.zuhause.design.control.Labelled
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.sheet.MainKeys
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.ClimateMode
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState

/**
 * A thermostat's controls under its sheet's head, which tells what its room measures, each named as every control on a
 * sheet is ([Labelled]): first the target, its value at the end of its name, with the minus and plus that step it
 * across the sheet under them ([steps]); then the modes the thermostat reports, Off last, whose mark stays quiet while
 * Off is chosen, as nothing on the sheet of a device that is off stands in the accent.
 */
@Composable
internal fun ClimateDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit, steps: ClimateSteps) {
    val card = state.card
    val climate = card.state as? ControlState.Climate
    val locale = LocalConfiguration.current.locales[0]
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
        Labelled(
            label = stringResource(R.string.sheet_target),
            value = steps.target?.let { Formats.setTemperature(it, locale) } ?: Formats.UNKNOWN_NUMBER,
            isLive = true,
        ) {
            MainKeys(climateKeys(steps = steps, isEnabled = !state.isDisabled))
        }
        val modes = card.capabilities.climateModes.sortedBy { it == ClimateMode.Off }
        val names = modes.map { stringResource(modeText(it)) }
        val chosen = modes.indexOf(climate?.mode).takeIf { it >= 0 }
        val choose = { index: Int -> send(Command.SetClimateMode(card.controls, modes[index]), true) }
        if (modes.size > MOST_TABS) {
            val label = stringResource(R.string.sheet_mode)
            val row = @Composable { DropdownRow(label = label, options = names, selected = chosen, onSelect = choose) }
            SettingsGroup(rows = listOf(row))
        } else if (modes.isNotEmpty()) {
            Labelled(label = stringResource(R.string.sheet_mode)) {
                Tabs(options = names, selected = chosen, onSelect = choose, isActive = climate?.isOn == true)
            }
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

// A thermostat's modes side by side as tabs while they are this few, in a row that unfolds them once they are more, as
// every choice on a sheet that tabs cannot hold.
private const val MOST_TABS = 3
