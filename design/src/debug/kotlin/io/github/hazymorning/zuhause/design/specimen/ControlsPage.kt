package io.github.hazymorning.zuhause.design.specimen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import io.github.hazymorning.zuhause.design.control.LabelledSlider
import io.github.hazymorning.zuhause.design.control.SliderTrack
import io.github.hazymorning.zuhause.design.navigation.RoomHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.room.RoomLight
import io.github.hazymorning.zuhause.design.room.RoomTile
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.RoomTone
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.raised

/** The sliders (light-stage2), the room header once revealed and the grid of rooms. */
@Composable
internal fun ColumnScope.ControlsPage(photo: ImageBitmap?) {
    RoomHeader(
        name = "Wohnzimmer",
        onBack = {},
        isRevealed = true,
        light = RoomLight(isOn = true, description = "Licht im Wohnzimmer", onToggle = {}),
    )
    Body {
        Section {
            SectionHeader(title = "Einheitliche Slider-Varianten")
            Column(
                modifier = Modifier.raised(RoundedCornerShape(Radii.source)).padding(Spacing.card),
                verticalArrangement = Arrangement.spacedBy(Spacing.controlGroup),
            ) {
                val brightness = level(start = 0.72f)
                val kelvin = level(start = 0.24f)
                val volume = level(start = 0.38f)
                LabelledSlider(
                    label = "Helligkeit (direkt ziehbar)",
                    valueText = brightness.valueText,
                    value = brightness.value,
                    onValueChange = brightness.onChange,
                )
                LabelledSlider(
                    label = "Farbtemperatur (Kelvin)",
                    valueText = "2900 K",
                    value = kelvin.value,
                    onValueChange = kelvin.onChange,
                    track = SliderTrack.Kelvin,
                )
                LabelledSlider(
                    label = "Lautsprecher (mit Halte-Schutz)",
                    valueText = volume.valueText,
                    value = volume.value,
                    onValueChange = volume.onChange,
                    isProtected = true,
                )
            }
        }
        Section {
            SectionHeader(title = "Alle Räume", action = "Karussell")
            Grid(
                { modifier ->
                    RoomTile(
                        name = "Wohnzimmer",
                        summary = "21,2 °C · 2 Lichter an",
                        tone = RoomTone.WarmSand,
                        picture = photo ?: warmRoom(),
                        light = RoomLight(isOn = true, description = "Licht im Wohnzimmer", onToggle = {}),
                        onTap = {},
                        modifier = modifier,
                    )
                },
                { modifier ->
                    RoomTile(
                        name = "Küche",
                        summary = "Lichter aus",
                        tone = RoomTone.OatLimewash,
                        picture = whiteRoom(),
                        light = RoomLight(isOn = false, description = "Licht in der Küche", onToggle = {}),
                        onTap = {},
                        modifier = modifier,
                    )
                },
            )
            Grid(
                { modifier ->
                    RoomTile(
                        name = "Schlafzimmer",
                        summary = "19,5 °C",
                        tone = RoomTone.MistSlate,
                        light = RoomLight(isOn = false, description = "Licht im Schlafzimmer", onToggle = {}),
                        onTap = {},
                        modifier = modifier,
                    )
                },
                { modifier ->
                    RoomTile(
                        name = "Bad",
                        summary = "23,0 °C · 61 %",
                        tone = RoomTone.BirchSage,
                        onTap = {},
                        modifier = modifier,
                    )
                },
            )
            Grid(
                { modifier ->
                    RoomTile(
                        name = "Flur",
                        summary = "Lichter aus",
                        tone = RoomTone.WarmLinen,
                        onTap = {},
                        modifier = modifier,
                    )
                },
                { RoomTile(name = "Büro", summary = "20,1 °C", tone = RoomTone.SoftClay, onTap = {}, modifier = it) },
            )
        }
    }
}
