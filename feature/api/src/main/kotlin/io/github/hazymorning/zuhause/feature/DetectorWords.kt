package io.github.hazymorning.zuhause.feature

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.haclient.ControlKind

/** What a detector of [kind] says when it detects and when not; smoke, gas and the rest raise an alarm. */
@Composable
public fun detectorStatus(kind: ControlKind?, isDetected: Boolean): String =
    stringResource(detectorText(kind, isDetected))

/** The words of [detectorStatus], for where they are read outside a composition. */
@StringRes
public fun detectorText(kind: ControlKind?, isDetected: Boolean): Int {
    val (detected, clear) = detectorTexts[kind] ?: (R.string.card_alarm to R.string.card_no_alarm)
    return if (isDetected) detected else clear
}

private val detectorTexts =
    mapOf(
        ControlKind.Door to (R.string.card_open to R.string.card_closed),
        ControlKind.Window to (R.string.card_open to R.string.card_closed),
        ControlKind.GarageDoor to (R.string.card_open to R.string.card_closed),
        ControlKind.Opening to (R.string.card_open to R.string.card_closed),
        ControlKind.Moisture to (R.string.card_water to R.string.card_dry),
        ControlKind.Motion to (R.string.card_motion to R.string.card_no_motion),
        ControlKind.Occupancy to (R.string.card_occupied to R.string.card_vacant),
        ControlKind.Presence to (R.string.card_present to R.string.card_away),
    )
