package io.github.hazymorning.zuhause.sheet

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.controlStatus
import io.github.hazymorning.zuhause.card.suctionFallback
import io.github.hazymorning.zuhause.card.suctionKey
import io.github.hazymorning.zuhause.card.vacuumGlyph
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.ActionKeys
import io.github.hazymorning.zuhause.design.control.DropdownRow
import io.github.hazymorning.zuhause.design.control.KeyAction
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.VacuumPhase

/**
 * A robot vacuum's controls under its sheet's head: the keys it has now that the sheet's foot has no room for, after
 * its main action and the two keys that come first ([restVacuum]), then its rows: the suction it cleans with, whose
 * levels unfold under it, how full its battery is, and its device's other readings, but for its diagnostics, which tell
 * its upkeep rather than its state. What it does now stands under its name, as a lock's state does ([subtitle]), so
 * that no second heading competes with the sheet's.
 */
@Composable
internal fun VacuumDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val vacuum = state.card.state as? ControlState.Vacuum
    if (vacuum != null) MoreKeys(state, vacuum.phase, send)
    VacuumRows(state, vacuum, send)
}

// The suction in a row that unfolds its levels, then the battery and the device's other readings.
@Composable
private fun VacuumRows(state: DetailsSheetUiState, vacuum: ControlState.Vacuum?, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val speeds = card.capabilities.fanSpeeds
    val names = speeds.map { suctionText(it) }
    val battery =
        state.deviceControls.firstOrNull {
            it.control.isBattery && (it.state as? ControlState.Value)?.number != null
        }
    val readings =
        state.deviceControls.filter {
            it.id !in card.controls && !it.control.isBattery && !it.control.isAuxiliary
        }
    val rows =
        buildList<@Composable () -> Unit> {
            if (speeds.isNotEmpty()) {
                add {
                    DropdownRow(
                        label = stringResource(R.string.sheet_suction),
                        options = names,
                        selected = speeds.indexOf(vacuum?.fanSpeed).takeIf { it >= 0 },
                        onSelect = { send(Command.SetFanSpeed(card.controls, speeds[it]), true) },
                        modifier = Modifier.testTag(TestTags.SUCTION),
                    )
                }
            }
            if (battery != null) {
                add {
                    SettingsRow(
                        label = stringResource(R.string.sheet_battery),
                        value = controlStatus(battery.state, battery.control.kind, battery.control.unit),
                    )
                }
            }
            readings.forEach { listed ->
                add {
                    SettingsRow(
                        label = listed.name,
                        value = controlStatus(listed.state, listed.control.kind, listed.control.unit),
                    )
                }
            }
        }
    if (rows.isNotEmpty()) SettingsGroup(rows = rows)
}

// The keys the foot has no room for, in their words, a group of their own over the rows; each ticks.
@Composable
private fun MoreKeys(state: DetailsSheetUiState, phase: VacuumPhase, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val keys = restVacuum(phase, card.capabilities.vacuumActions)
    if (keys.isEmpty()) return
    val haptics = rememberHaptics()
    ActionKeys(
        actions =
        keys.map { action ->
            KeyAction(glyph = vacuumGlyph(action), label = stringResource(vacuumText(action, phase))) {
                haptics.tick()
                send(Command.Vacuum(card.controls, action), true)
            }
        },
        isEnabled = !state.isDisabled,
    )
}

// A suction level by its name in the app, or as its integration spells it where the app has none.
@Composable
private fun suctionText(speed: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return suctionTexts[suctionKey(speed)]?.let { stringResource(it) } ?: suctionFallback(speed, locale)
}

private val suctionTexts =
    mapOf(
        "off" to R.string.card_off,
        "quiet" to R.string.sheet_suction_quiet,
        "silent" to R.string.sheet_suction_quiet,
        "gentle" to R.string.sheet_suction_gentle,
        "low" to R.string.sheet_suction_low,
        "eco" to R.string.sheet_suction_eco,
        "balanced" to R.string.sheet_suction_balanced,
        "standard" to R.string.sheet_suction_standard,
        "normal" to R.string.sheet_suction_normal,
        "medium" to R.string.sheet_suction_medium,
        "mid" to R.string.sheet_suction_medium,
        "strong" to R.string.sheet_suction_strong,
        "high" to R.string.sheet_suction_high,
        "turbo" to R.string.sheet_suction_turbo,
        "max" to R.string.sheet_suction_max,
        "maximum" to R.string.sheet_suction_max,
        "max+" to R.string.sheet_suction_max_plus,
        "max_plus" to R.string.sheet_suction_max_plus,
        "auto" to R.string.sheet_suction_auto,
        "custom" to R.string.sheet_suction_custom,
    )
