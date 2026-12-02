package io.github.hazymorning.zuhause.design.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Every colour of one theme with one accent. */
@Immutable
public data class Colours(
    public val isDark: Boolean,
    public val canvas: Color,
    public val surface: Color,
    public val surfaceMuted: Color,
    public val iconWell: Color,
    public val ink: Color,
    public val inkMuted: Color,
    public val divider: Color,
    public val rim: Color,
    public val shadow: Color,
    public val floatingShadow: Color,
    public val warning: Color,
    public val warningSoft: Color,
    public val warningSurface: Color,
    public val onWarning: Color,
    public val weatherStart: Color,
    public val weatherEnd: Color,
    public val bar: Color,
    public val accent: Color,
    public val accentSoft: Color,
    public val onAccent: Color,
) {
    public fun toneStart(tone: RoomTone): Color = if (isDark) tone.darkStart else tone.lightStart

    public fun tone(tone: RoomTone): Color = if (isDark) tone.dark else tone.light

    public companion object {
        public fun forTheme(isDark: Boolean, accent: Accent): Colours = if (isDark) dark(accent) else light(accent)

        private fun light(accent: Accent): Colours {
            val ink = Palette.inkLight
            val warning = Palette.warningLight
            return Colours(
                isDark = false,
                canvas = Palette.canvasLight,
                surface = Palette.surfaceLight,
                surfaceMuted = Palette.surfaceMutedLight,
                iconWell = ink.copy(alpha = 0.055f),
                ink = ink,
                inkMuted = Palette.inkMutedLight,
                divider = ink.copy(alpha = 0.075f),
                rim = ink.copy(alpha = 0.06f),
                shadow = ink.copy(alpha = 0.045f),
                floatingShadow = ink.copy(alpha = 0.11f),
                warning = warning,
                warningSoft = warning.copy(alpha = 0.11f),
                warningSurface = Palette.warningSurfaceLight,
                onWarning = Palette.warmWhite,
                weatherStart = Palette.weatherStartLight,
                weatherEnd = Palette.weatherEndLight,
                bar = Palette.surfaceLight.copy(alpha = BAR_ALPHA),
                accent = accent.light,
                accentSoft = accent.light.copy(alpha = SOFT_LIGHT),
                onAccent = accent.onLight,
            )
        }

        private fun dark(accent: Accent): Colours {
            val ink = Palette.inkDark
            val warning = Palette.warningDark
            val onLight = Palette.canvasDark
            return Colours(
                isDark = true,
                canvas = onLight,
                surface = Palette.surfaceDark,
                surfaceMuted = Palette.surfaceMutedDark,
                iconWell = ink.copy(alpha = 0.07f),
                ink = ink,
                inkMuted = Palette.inkMutedDark,
                divider = ink.copy(alpha = 0.085f),
                rim = ink.copy(alpha = 0.075f),
                shadow = Color.Black.copy(alpha = 0.28f),
                floatingShadow = Color.Black.copy(alpha = 0.4f),
                warning = warning,
                warningSoft = warning.copy(alpha = 0.15f),
                warningSurface = Palette.warningSurfaceDark,
                onWarning = onLight,
                weatherStart = Palette.weatherStartDark,
                weatherEnd = Palette.weatherEndDark,
                bar = Palette.barDark.copy(alpha = BAR_ALPHA),
                accent = accent.dark,
                accentSoft = accent.dark.copy(alpha = SOFT_DARK),
                onAccent = onLight,
            )
        }
    }
}

private const val BAR_ALPHA = 0.94f

// The soft accent behind chips and the navigation capsule, lighter than the reference's 13 % and
// 20 % so that accent text on it meets WCAG AA with every accent.
private const val SOFT_LIGHT = 0.1f
private const val SOFT_DARK = 0.12f
