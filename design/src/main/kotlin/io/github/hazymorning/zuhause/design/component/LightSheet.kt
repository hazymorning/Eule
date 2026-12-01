package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
 * light cannot dim. Unavailable, it says so in place of the controls.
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
) {
    Column(modifier.fillMaxWidth()) {
        SheetHead(icon = icon, name = name, subLine = room)
        if (isUnavailable) {
            UnavailableText(hasBattery = hasBattery)
        } else {
            LightControls(
                name = name,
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

@Composable
private fun LightControls(
    name: String,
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
    val isDisabled = condition.isDisabled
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
            )
        } else if (condition.isError) {
            ErrorLine(text = stringResource(R.string.sheet_error, name))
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
                        isEnabled = !isDisabled,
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
                        isEnabled = !isDisabled,
                    )
                }
            }
        }
        if (includedLights.isNotEmpty()) {
            IncludedLights(lights = includedLights, onToggle = onToggleIncluded, isDisabled = isDisabled)
        }
    }
}

@Composable
private fun IncludedLights(lights: List<IncludedLight>, onToggle: (IncludedLight) -> Unit, isDisabled: Boolean) {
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
                isEnabled = !isDisabled,
            )
        }
    }
}

/**
 * Swatches spread with equal space between, the first and last at the content edges. From
 * `TextStyles.scaleOneColumn` they wrap, start-aligned, `Spacing.s3` apart both ways (components 0.7).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SwatchRow(content: @Composable () -> Unit) {
    val isWrapping = TextStyles.fontScale >= TextStyles.scaleOneColumn
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isWrapping) Arrangement.spacedBy(Spacing.s3) else Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
    ) { content() }
}
