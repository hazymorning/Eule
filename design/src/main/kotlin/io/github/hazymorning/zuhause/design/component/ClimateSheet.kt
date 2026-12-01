package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import java.util.Locale

/**
 * The details sheet of a thermostat (components 7.5): the [target] (and [targetHigh] for a range)
 * large, "Now 20.6° · Heating" under it, Cooler and Warmer, and the [modes] it supports with [mode]
 * lit. [warmerTarget] and [coolerTarget] are the targets a step would set, null at a limit. The
 * caller sends a step `Timing.climateDebounce` after the last tap and shows the target pending
 * meanwhile; a mode is sent at once. Unavailable, it says so in place of the controls.
 */
@Composable
public fun ClimateSheet(
    name: String,
    room: String?,
    @DrawableRes icon: Int,
    target: Double?,
    current: Double?,
    activity: ClimateActivity,
    modes: List<ClimateMode>,
    mode: ClimateMode?,
    warmerTarget: Double?,
    coolerTarget: Double?,
    onWarmer: () -> Unit,
    onCooler: () -> Unit,
    onModeChange: (ClimateMode) -> Unit,
    modifier: Modifier = Modifier,
    targetHigh: Double? = null,
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    hasBattery: Boolean = false,
) {
    val palette = AppTheme.palette
    val locale = LocalConfiguration.current.locales[0]
    Column(modifier.fillMaxWidth()) {
        DetailsSheetContent(
            isDisabled = isDisabled && !isUnavailable,
            head = { message ->
                SheetHead(icon = icon, name = name, subLine = message ?: room, isSubLineName = message == null)
            },
        ) {
            if (isUnavailable) {
                UnavailableText(hasBattery = hasBattery)
            } else {
                val targetText = target?.let { setText(low = it, high = targetHigh, locale = locale) }
                AppText(
                    text = targetText ?: Formats.UNKNOWN_NUMBER,
                    style = TextStyles.numeralXl.copy(textAlign = TextAlign.Center),
                    colour = palette.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 1,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppText(
                        text = nowText(current = current, activity = activity, locale = locale),
                        style = TextStyles.body.copy(textAlign = TextAlign.Center),
                        colour = palette.onSurfaceMuted,
                        maxLines = 2,
                    )
                    if (isPending) PendingRing(colour = { palette.onSurfaceMuted })
                }
                if (isError) ErrorLine(text = stringResource(R.string.sheet_error, name))
                ClimateControls(
                    modes = modes,
                    mode = mode,
                    warmerTarget = warmerTarget,
                    coolerTarget = coolerTarget,
                    onWarmer = onWarmer,
                    onCooler = onCooler,
                    onModeChange = onModeChange,
                )
            }
        }
    }
}

@Composable
private fun ClimateControls(
    modes: List<ClimateMode>,
    mode: ClimateMode?,
    warmerTarget: Double?,
    coolerTarget: Double?,
    onWarmer: () -> Unit,
    onCooler: () -> Unit,
    onModeChange: (ClimateMode) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    TileGrid(
        columns = listOf(2, 1),
        gap = Spacing.cardGap,
        modifier = Modifier.padding(top = Spacing.s6),
    ) {
        StepTile(
            text = stringResource(R.string.sheet_climate_cooler),
            icon = R.drawable.icon_cooler,
            onTap = onCooler,
            isEnabled = coolerTarget != null,
            description = stepDescription(R.string.sheet_climate_cooler, coolerTarget, locale),
        )
        StepTile(
            text = stringResource(R.string.sheet_climate_warmer),
            icon = R.drawable.icon_warmer,
            onTap = onWarmer,
            isEnabled = warmerTarget != null,
            description = stepDescription(R.string.sheet_climate_warmer, warmerTarget, locale),
        )
    }
    if (modes.isEmpty()) return
    SheetSection(text = stringResource(R.string.sheet_climate_mode))
    ModeTiles(
        modes = modes,
        names = modes.map { stringResource(modeName(it)) },
        selected = mode,
        onChoose = onModeChange,
    )
}

@Composable
private fun stepDescription(step: Int, target: Double?, locale: Locale): String? =
    target?.let { next ->
        stringResource(
            R.string.sheet_climate_step_description,
            stringResource(step),
            stringResource(R.string.card_degrees_description, Formats.setTemperature(value = next, locale = locale)),
        )
    }

@Composable
private fun nowText(current: Double?, activity: ClimateActivity, locale: Locale): String {
    val now = current?.let { Formats.measuredTemperature(value = it, locale = locale) } ?: Formats.UNKNOWN_NUMBER
    val doing =
        when (activity) {
            ClimateActivity.Heating -> R.string.card_climate_heating_short
            ClimateActivity.Cooling -> R.string.card_climate_cooling_short
            ClimateActivity.Drying -> R.string.card_climate_drying
            ClimateActivity.Fan -> R.string.card_climate_fan
            ClimateActivity.Idle, ClimateActivity.Off -> null
        }
    return if (doing == null) {
        stringResource(R.string.sheet_climate_now_only, now)
    } else {
        stringResource(R.string.sheet_climate_now, now, stringResource(doing))
    }
}

private fun modeName(mode: ClimateMode): Int =
    when (mode) {
        ClimateMode.Heat -> R.string.sheet_climate_mode_heat
        ClimateMode.Cool -> R.string.sheet_climate_mode_cool
        ClimateMode.Auto -> R.string.sheet_climate_mode_auto
        ClimateMode.Off -> R.string.sheet_climate_mode_off
    }
