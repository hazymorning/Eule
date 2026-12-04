package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import io.github.hazymorning.zuhause.card.vacuumKeys
import io.github.hazymorning.zuhause.card.vacuumMain
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.ActionKeys
import io.github.hazymorning.zuhause.design.control.DropdownRow
import io.github.hazymorning.zuhause.design.control.KeyAction
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.VacuumAction
import io.github.hazymorning.zuhause.haclient.VacuumPhase

/**
 * A robot vacuum's sheet, its controls first: its main action across the width, which starts, resumes or pauses a run,
 * and the keys it has besides that make sense now, such as home while it is out. Under them its rows: the suction it
 * cleans with, whose levels unfold under it, how full its battery is, and its device's other readings, but for its
 * diagnostics, which tell its upkeep rather than its state. What it does now stands under its name, as a lock's state
 * does ([subtitle]), so that no second heading competes with the sheet's.
 */
@Composable
internal fun VacuumDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val vacuum = state.card.state as? ControlState.Vacuum
    if (vacuum != null) VacuumActions(state, vacuum.phase, send)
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

// The main action across the width over the keys the vacuum has besides, a group of their own.
@Composable
private fun VacuumActions(state: DetailsSheetUiState, phase: VacuumPhase, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val can = card.capabilities.vacuumActions
    val main = vacuumMain(phase, can)
    val keys = vacuumKeys(phase, can)
    if (main == null && keys.isEmpty()) return
    val haptics = rememberHaptics()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.grid)) {
        if (main != null) {
            WideButton(
                text = stringResource(mainText(main, phase)),
                onTap = {
                    haptics.confirm()
                    send(Command.Vacuum(card.controls, main), true)
                },
                isPending = card.isPending,
            )
        }
        if (keys.isNotEmpty()) {
            ActionKeys(
                actions =
                keys.map { action ->
                    KeyAction(glyph = vacuumGlyph(action), label = stringResource(keyText(action))) {
                        haptics.tick()
                        send(Command.Vacuum(card.controls, action), true)
                    }
                },
                isEnabled = !state.isDisabled,
                columns = PER_ROW,
            )
        }
    }
}

private fun mainText(action: VacuumAction, phase: VacuumPhase): Int =
    when {
        action == VacuumAction.Pause -> R.string.sheet_vacuum_pause
        phase == VacuumPhase.Paused -> R.string.sheet_vacuum_resume
        else -> R.string.sheet_vacuum_start
    }

private fun keyText(action: VacuumAction): Int =
    when (action) {
        VacuumAction.Start -> R.string.sheet_vacuum_start
        VacuumAction.Pause -> R.string.sheet_vacuum_pause
        VacuumAction.Stop -> R.string.sheet_vacuum_stop
        VacuumAction.ReturnHome -> R.string.sheet_vacuum_dock
        VacuumAction.Locate -> R.string.sheet_vacuum_locate
        VacuumAction.CleanSpot -> R.string.sheet_vacuum_spot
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

// Up to three options share a row; more stand two to a row, so that each keeps room for its words, as four keys do:
// stop and home side by side, finding and a spot under them.
private const val PER_ROW = 2
