package io.github.hazymorning.zuhause.design.specimen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.control.ColourSwatches
import io.github.hazymorning.zuhause.design.control.HoldButton
import io.github.hazymorning.zuhause.design.control.LabelledSlider
import io.github.hazymorning.zuhause.design.control.SegmentedChoice
import io.github.hazymorning.zuhause.design.control.SliderTrack
import io.github.hazymorning.zuhause.design.control.Stepper
import io.github.hazymorning.zuhause.design.control.SwitchBar
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.sheet.Pin
import io.github.hazymorning.zuhause.design.sheet.SheetFrame
import io.github.hazymorning.zuhause.design.sheet.SheetShape
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.weather.ForecastRow
import io.github.hazymorning.zuhause.design.weather.StatBox
import io.github.hazymorning.zuhause.design.weather.WeatherCard

/** The weather, light, climate and lock sheets (light-sheet1 to 3). */
@Composable
internal fun ColumnScope.SheetsPage() {
    Column(
        modifier = Modifier.padding(top = Spacing.section),
        verticalArrangement = Arrangement.spacedBy(Spacing.section),
    ) {
        SheetCard {
            SheetFrame(title = "Wetter", subtitle = "Maple House", onClose = {}) {
                WeatherCard(
                    temperature = "14,2°",
                    glyph = Glyph.WeatherPartlyCloudy,
                    condition = "Teils bewölkt",
                    low = "9°",
                    high = "17°",
                )
                val stats = listOf("Gefühlt" to "13°", "Wind" to "14 km/h", "Feuchte" to "64 %")
                CardGrid(
                    count = stats.size,
                    columns = stats.size,
                    minColumn = Sizes.statColumn,
                    modifier = Modifier.padding(vertical = Spacing.grid),
                ) { index, modifier ->
                    StatBox(label = stats[index].first, value = stats[index].second, modifier = modifier)
                }
                ForecastRow(day = "Heute", low = "9°", high = "17°", isToday = true)
                ForecastRow(day = "Di", low = "8°", high = "15°")
                ForecastRow(day = "Mi", low = "10°", high = "19°", isLast = true)
            }
        }
        SheetCard {
            var isOn by remember { mutableStateOf(true) }
            var swatch by remember { mutableIntStateOf(0) }
            val brightness = level(start = 0.72f)
            val kelvin = level(start = 0.24f)
            var isPinned by remember { mutableStateOf(true) }
            SheetFrame(
                title = "Stehlampe Sofa",
                subtitle = "Wohnzimmer",
                onClose = {},
                pin = Pin(isPinned = isPinned, onChange = { isPinned = it }),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.controlGroup)) {
                    SwitchBar(
                        label = if (isOn) "An" else "Aus",
                        value = brightness.valueText,
                        isOn = isOn,
                        onToggle = { isOn = it },
                    )
                    LabelledSlider(
                        label = "Helligkeit",
                        valueText = brightness.valueText,
                        value = brightness.value,
                        onValueChange = brightness.onChange,
                    )
                    LabelledSlider(
                        label = "Farbtemperatur",
                        valueText = "2900 K",
                        value = kelvin.value,
                        onValueChange = kelvin.onChange,
                        track = SliderTrack.Kelvin,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.label)) {
                        Text(text = "Farbe", style = Zuhause.type.label, colour = Zuhause.colours.inkMuted)
                        ColourSwatches(selected = swatch, onSelect = { swatch = it })
                    }
                }
            }
        }
        SheetCard {
            var mode by remember { mutableIntStateOf(0) }
            SheetFrame(
                title = "Fußbodenheizung",
                subtitle = "Wohnzimmer",
                onClose = {},
                pin = Pin(isPinned = false, onChange = {}),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.grid)) {
                    Stepper(
                        label = "Zieltemperatur",
                        value = "21,5 °C",
                        caption = "Aktuell 21,2 °C",
                        onDecrease = {},
                        onIncrease = {},
                    )
                    SegmentedChoice(
                        options = listOf("Heizen", "Auto", "Aus"),
                        selected = mode,
                        onSelect = { mode = it },
                    )
                }
            }
        }
        SheetCard {
            SheetFrame(title = "Haustür-Schloss", subtitle = "Flur · Geöffnet", onClose = {}) {
                HoldButton(label = "Zum Verriegeln halten", glyph = Glyph.LockClosed, onHeld = {}, isWarning = true)
            }
        }
    }
}

@Composable
private fun SheetCard(content: @Composable () -> Unit) {
    val colours = Zuhause.colours
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .background(colours.surface, SheetShape)
            .border(Sizes.hairline, colours.rim, SheetShape),
    ) { content() }
}
