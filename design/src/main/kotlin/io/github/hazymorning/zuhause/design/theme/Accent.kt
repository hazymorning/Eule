package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/**
 * The app's one accent, chosen in Settings: it marks what is on and the primary action, nothing else. The four pigments
 * and their inks are the owner's; each holds WCAG AA as text and under its ink in both themes. In the dark theme each
 * is muted further, so that it rests on the dark canvas instead of glowing on it.
 */
public enum class Accent(internal val light: Color, internal val dark: Color, internal val onDark: Color) {
    NordicMoss(light = Palette.moss, dark = Palette.mossDark, onDark = Palette.onMossDark),
    FjordSlate(light = Palette.fjord, dark = Palette.fjordDark, onDark = Palette.onFjordDark),
    OakBronze(light = Palette.oak, dark = Palette.oakDark, onDark = Palette.onOakDark),
    ClayOchre(light = Palette.terracotta, dark = Palette.terracottaDark, onDark = Palette.onTerracottaDark),
    ;

    /** The pigment a swatch shows for this accent in the theme drawn, so the choice looks as it will. */
    public fun swatch(isDark: Boolean): Color = if (isDark) dark else light
}
