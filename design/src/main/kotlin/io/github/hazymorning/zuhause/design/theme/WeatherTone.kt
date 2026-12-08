package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/**
 * The face of the weather's icon in Home's head by the weather outside, [light] in the light theme and [dark] in the
 * dark one, whatever the accent: the one face with a colour of its own, a sky colour of one lightness in every weather,
 * as light as a face that is on, raised off the block it lies in. Only a clear sky has a face of its own at night;
 * every other weather keeps its face, and its glyph tells the night. [Plain], the face that is on itself, stands where
 * the weather is not known.
 */
public enum class WeatherTone(internal val light: Color, internal val dark: Color) {
    ClearDay(Palette.clearDay, Palette.clearDayDark),
    ClearNight(Palette.clearNight, Palette.clearNightDark),
    PartlyCloudy(Palette.partlyCloudy, Palette.partlyCloudyDark),
    Cloudy(Palette.cloudy, Palette.cloudyDark),
    Fog(Palette.fog, Palette.fogDark),
    Rain(Palette.rain, Palette.rainDark),
    Thunderstorm(Palette.thunderstorm, Palette.thunderstormDark),
    Snow(Palette.snow, Palette.snowDark),
    Plain(Palette.surfaceOnLight, Palette.surfaceOnDark),
}
