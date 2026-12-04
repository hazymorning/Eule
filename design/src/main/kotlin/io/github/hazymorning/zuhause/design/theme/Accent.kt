package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/**
 * The app's one accent, chosen in Settings: it marks a control that is active, on, chosen or running, and nothing else.
 * Each is a pair of one hue, darker in the light theme ([light]) for its contrast on white and lighter and a little
 * calmer in the dark one ([dark]), as bright colours flicker on a dark ground; each also has its pressed shade. Neutral
 * is the primary ink, for a calm look without colour.
 */
public enum class Accent(
    internal val light: Color,
    internal val lightPressed: Color,
    internal val dark: Color,
    internal val darkPressed: Color,
) {
    Emerald(Palette.emerald, Palette.emeraldPressed, Palette.emeraldDark, Palette.emeraldDarkPressed),
    Sapphire(Palette.sapphire, Palette.sapphirePressed, Palette.sapphireDark, Palette.sapphireDarkPressed),
    Copper(Palette.copper, Palette.copperPressed, Palette.copperDark, Palette.copperDarkPressed),
    Plum(Palette.plum, Palette.plumPressed, Palette.plumDark, Palette.plumDarkPressed),
    Neutral(Palette.neutral, Palette.neutralPressed, Palette.neutralDark, Palette.neutralDarkPressed),
    ;

    /** The pigment a swatch shows for this accent in the theme drawn, so the choice looks as it will. */
    public fun swatch(isDark: Boolean): Color = if (isDark) dark else light

    public companion object {
        /** The accent until one is chosen. */
        public val Default: Accent = Emerald
    }
}
