package io.github.hazymorning.zuhause.design.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Every colour of one theme with one accent, by role. Depth comes from tonal steps, not from lines: the [canvas],
 * a [surfacePassive] for what is off or quiet, a [surfaceActive] for what is on or holds controls, and a
 * [surfaceElevated] for what floats over the screen (sheets, the docked player). In the light theme an active surface
 * also casts a faint [shadow]; in the dark theme, where no shadow shows, the step alone lifts it. No face has an
 * outline, in either theme. A quiet control's face is the [fill], which shows on any of these steps; what is chosen
 * in it is [sunk], a step darker.
 */
@Immutable
public data class Colours(
    public val isDark: Boolean,
    public val canvas: Color,
    public val surfacePassive: Color,
    public val surfaceActive: Color,
    public val surfaceElevated: Color,
    /** A round control's disc on a passive surface, such as the switch of a light that is off. */
    public val control: Color,
    /** A round control's disc on an active or elevated surface, such as a thermostat's minus and plus. */
    public val controlRaised: Color,
    public val ink: Color,
    public val inkSecondary: Color,
    public val inkTertiary: Color,
    public val hairline: Color,
    /** A slider's rail. */
    public val track: Color,
    /**
     * The face of a quiet control, such as a key, a round button beside a title or a mood tile: ink, faint enough to
     * lie under ink, so that it shows on the canvas, a card and a sheet alike, darker than each in the light theme and
     * lighter in the dark one.
     */
    public val fill: Color,
    /** The chosen part of a [fill], such as the chosen tab: a step darker in either theme, as a key that stays down. */
    public val sunk: Color,
    /** The chosen part of a [fill], such as the chosen tab: raised off it, white in light and lighter in dark. */
    public val chosen: Color,
    /** The bottom navigation's face. */
    public val navigation: Color,
    /** The stand-in cover of media without artwork: a soft warm grey, on which the third ink draws its note. */
    public val artwork: Color,
    public val shadow: Color,
    /**
     * Behind an open sheet: it dims the screen below the sheet's step. In the dark theme the screen's steps lie close
     * to the sheet's, so it dims them further, to near black.
     */
    public val scrim: Color,
    public val accent: Color,
    public val accentSoft: Color,
    public val onAccent: Color,
    public val warning: Color,
    public val warningSurface: Color,
    public val onWarning: Color,
) {
    public fun tone(tone: RoomTone): Color = if (isDark) tone.dark else tone.light

    public fun tone(tone: WeatherTone): Color = if (isDark) tone.dark else tone.light

    /** A day's rain on the weather card, a muted blue that stands at least 3:1 off every [WeatherTone]. */
    public val rain: Color get() = if (isDark) Palette.rainMarkDark else Palette.rainMark

    public companion object {
        public fun forTheme(isDark: Boolean, accent: Accent): Colours = if (isDark) dark(accent) else light(accent)

        private fun light(accent: Accent): Colours {
            val ink = Palette.inkLight
            return Colours(
                isDark = false,
                canvas = Palette.canvasLight,
                surfacePassive = Palette.passiveLight,
                surfaceActive = Palette.activeLight,
                surfaceElevated = Palette.elevatedLight,
                control = Palette.controlLight,
                controlRaised = Palette.controlRaisedLight,
                ink = ink,
                inkSecondary = Palette.inkSecondaryLight,
                inkTertiary = Palette.inkTertiaryLight,
                hairline = ink.copy(alpha = 0.08f),
                track = ink.copy(alpha = 0.1f),
                fill = ink.copy(alpha = 0.06f),
                sunk = ink.copy(alpha = 0.07f),
                chosen = Palette.activeLight,
                navigation = Palette.activeLight,
                artwork = Palette.artworkLight,
                shadow = ink,
                scrim = Palette.canvasDark.copy(alpha = 0.42f),
                accent = accent.light,
                accentSoft = accent.light.copy(alpha = 0.11f),
                onAccent = Palette.white,
                warning = Palette.warningLight,
                warningSurface = Palette.warningSurfaceLight,
                onWarning = Palette.white,
            )
        }

        private fun dark(accent: Accent): Colours {
            val ink = Palette.inkDark
            return Colours(
                isDark = true,
                canvas = Palette.canvasDark,
                surfacePassive = Palette.passiveDark,
                surfaceActive = Palette.activeDark,
                surfaceElevated = Palette.elevatedDark,
                control = Palette.controlDark,
                controlRaised = Palette.controlRaisedDark,
                ink = ink,
                inkSecondary = Palette.inkSecondaryDark,
                inkTertiary = Palette.inkTertiaryDark,
                hairline = ink.copy(alpha = 0.08f),
                track = ink.copy(alpha = 0.14f),
                fill = ink.copy(alpha = 0.08f),
                sunk = Color.Black.copy(alpha = 0.3f),
                chosen = ink.copy(alpha = 0.12f),
                navigation = Palette.elevatedDark,
                artwork = Palette.artworkDark,
                shadow = Color.Black,
                scrim = Color.Black.copy(alpha = 0.64f),
                accent = accent.dark,
                accentSoft = accent.dark.copy(alpha = 0.16f),
                onAccent = accent.onDark,
                warning = Palette.warningDark,
                warningSurface = Palette.warningSurfaceDark,
                onWarning = Palette.canvasDark,
            )
        }
    }
}
