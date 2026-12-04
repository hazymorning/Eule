package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/**
 * The face of the weather card by the weather outside, [light] in the light theme and [dark] in the dark one: a grey
 * with a faint tint, warm in the sun, blue in rain and snow, violet in a thunderstorm and at night, rose in severe
 * weather and all but grey under clouds and fog; [Plain], the passive face, where the weather is not known.
 */
public enum class WeatherTone(internal val light: Color, internal val dark: Color) {
    Sun(Palette.sun, Palette.sunDark),
    Night(Palette.night, Palette.nightDark),
    Clouds(Palette.clouds, Palette.cloudsDark),
    Overcast(Palette.overcast, Palette.overcastDark),
    Fog(Palette.fog, Palette.fogDark),
    Rain(Palette.rain, Palette.rainDark),
    Downpour(Palette.downpour, Palette.downpourDark),
    Snow(Palette.snow, Palette.snowDark),
    Storm(Palette.storm, Palette.stormDark),
    Wind(Palette.wind, Palette.windDark),
    Severe(Palette.severe, Palette.severeDark),
    Plain(Palette.passiveLight, Palette.passiveDark),
}
