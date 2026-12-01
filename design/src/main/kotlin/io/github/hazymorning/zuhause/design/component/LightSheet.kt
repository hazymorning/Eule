package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The details sheet of a light (components 7.4): brightness on a slab, the whites within
 * [colourTemperatureRange] (kelvin; null when the light has no colour temperature), five colours when
 * [hasColour], and the [includedLights] when it is a group. A white or colour is sent at once and
 * turns the light on. While pending, [isOn], [brightness], [colourTemperature], [hue] and
 * [saturation] are the expectation; in an error, the reported state. [brightness] is null when the
 * light cannot dim; then a toggle row switches it through [onToggle]. Unavailable, it says so in place
 * of the controls.
 */
@Composable
public fun LightSheet(
    name: String,
    room: String?,
    @DrawableRes icon: Int,
    isOn: Boolean?,
    brightness: Int?,
    onBrightnessChange: (Int) -> Unit,
    onBrightnessChangeFinished: (Int) -> Unit,
    modifier: Modifier = Modifier,
    colourTemperature: Int? = null,
    colourTemperatureRange: IntRange? = null,
    onColourTemperatureChange: (Int) -> Unit = {},
    hasColour: Boolean = false,
    hue: Float? = null,
    saturation: Float? = null,
    onColourChange: (hue: Float, saturation: Float) -> Unit = { _, _ -> },
    includedLights: List<IncludedLight> = emptyList(),
    onToggleIncluded: (IncludedLight) -> Unit = {},
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    hasBattery: Boolean = false,
    onToggle: () -> Unit = {},
) {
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
                LightControls(
                    name = name,
                    icon = icon,
                    onToggle = onToggle,
                    isOn = isOn,
                    brightness = brightness,
                    onBrightnessChange = onBrightnessChange,
                    onBrightnessChangeFinished = onBrightnessChangeFinished,
                    colourTemperature = colourTemperature,
                    colourTemperatureRange = colourTemperatureRange,
                    onColourTemperatureChange = onColourTemperatureChange,
                    hasColour = hasColour,
                    hue = hue,
                    saturation = saturation,
                    onColourChange = onColourChange,
                    includedLights = includedLights,
                    onToggleIncluded = onToggleIncluded,
                    condition = CardCondition(isDisabled = isDisabled, isError = isError, isPending = isPending),
                )
            }
        }
    }
}

@Suppress("LongParameterList") // As LightSheet.
@Composable
private fun LightControls(
    name: String,
    @DrawableRes icon: Int,
    onToggle: () -> Unit,
    isOn: Boolean?,
    brightness: Int?,
    onBrightnessChange: (Int) -> Unit,
    onBrightnessChangeFinished: (Int) -> Unit,
    colourTemperature: Int?,
    colourTemperatureRange: IntRange?,
    onColourTemperatureChange: (Int) -> Unit,
    hasColour: Boolean,
    hue: Float?,
    saturation: Float?,
    onColourChange: (hue: Float, saturation: Float) -> Unit,
    includedLights: List<IncludedLight>,
    onToggleIncluded: (IncludedLight) -> Unit,
    condition: CardCondition,
) {
    Column {
        if (brightness != null) {
            Slab(
                icon = R.drawable.icon_brightness,
                name = stringResource(R.string.sheet_brightness),
                percent = brightness,
                isOn = isOn == true,
                height = Sizes.brightnessSlabHeight,
                valueStyle = TextStyles.headingL,
                description = R.string.sheet_brightness_description,
                onChange = onBrightnessChange,
                onChangeFinished = onBrightnessChangeFinished,
                condition = condition,
                errorText = stringResource(R.string.sheet_error, name),
                offText = stringResource(R.string.card_off),
            )
        } else {
            LightSwitch(name = name, icon = icon, isOn = isOn == true, onToggle = onToggle, isError = condition.isError)
        }
        val whites = colourTemperatureRange?.let { range -> LightWhite.entries.filter { it.kelvin in range } }.orEmpty()
        if (whites.isNotEmpty()) {
            SheetSection(text = stringResource(R.string.sheet_white))
            SwatchRow {
                whites.forEach { white ->
                    Swatch(
                        colour = white.colour,
                        name = stringResource(white.text),
                        isSelected = isOn == true && white.matches(colourTemperature),
                        onChoose = { onColourTemperatureChange(white.kelvin) },
                    )
                }
            }
        }
        if (hasColour) {
            SheetSection(text = stringResource(R.string.sheet_colour))
            SwatchRow {
                LightColour.entries.forEach { colour ->
                    Swatch(
                        colour = colour.colour,
                        name = stringResource(colour.text),
                        isSelected = isOn == true && colour.matches(hue = hue, saturation = saturation),
                        onChoose = { onColourChange(colour.hue, colour.saturation) },
                    )
                }
            }
        }
        if (includedLights.isNotEmpty()) {
            IncludedLights(lights = includedLights, onToggle = onToggleIncluded)
        }
    }
}

// A light that cannot set its brightness is switched here, in place of the slab (components 7.4).
@Composable
private fun LightSwitch(name: String, @DrawableRes icon: Int, isOn: Boolean, onToggle: () -> Unit, isError: Boolean) {
    ToggleRow(
        name = stringResource(R.string.sheet_light_switch),
        subLine = stringResource(if (isOn) R.string.card_on else R.string.card_off),
        isOn = isOn,
        onToggle = onToggle,
        icon = icon,
    )
    if (isError) ErrorLine(text = stringResource(R.string.sheet_error, name))
}

@Composable
private fun IncludedLights(lights: List<IncludedLight>, onToggle: (IncludedLight) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    SheetSection(text = stringResource(R.string.sheet_included_lights))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        lights.forEach { light ->
            val state =
                when {
                    light.isUnavailable -> {
                        stringResource(R.string.card_unavailable)
                    }

                    light.isOn == null -> {
                        stringResource(R.string.card_unknown)
                    }

                    !light.isOn -> {
                        stringResource(R.string.card_off)
                    }

                    light.brightness == null -> {
                        stringResource(R.string.card_on)
                    }

                    else -> {
                        stringResource(
                            R.string.card_on_power,
                            Formats.percentage(value = light.brightness, locale = locale),
                        )
                    }
                }
            ToggleRow(
                name = light.name,
                subLine = state,
                isOn = light.isOn == true,
                onToggle = { onToggle(light) },
                icon = light.icon,
                isUnavailable = light.isUnavailable,
            )
        }
    }
}

/**
 * Swatches spread with equal space between, the first and last at the content edges, at least
 * `Spacing.s2` apart; where they do not fit, they wrap, start-aligned, `Spacing.s3` apart both ways
 * (components 8.3, 0.7).
 */
@Composable
internal fun SwatchRow(content: @Composable () -> Unit) {
    SpreadOrWrap(
        leastGap = Spacing.s2,
        wrapGap = Spacing.s3,
        isSpread = true,
        modifier = Modifier.fillMaxWidth(),
        content = content,
    )
}
