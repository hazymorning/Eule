package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/** The app's one accent, chosen in Settings; [NordicMoss] unless the owner picks another. */
public enum class Accent(internal val light: Color, internal val onLight: Color, internal val dark: Color) {
    NordicMoss(light = Palette.mossLight, onLight = Palette.onMossLight, dark = Palette.mossDark),
    OakBronze(light = Palette.bronzeLight, onLight = Palette.warmWhite, dark = Palette.bronzeDark),
    FjordSlate(light = Palette.fjordLight, onLight = Palette.onFjordLight, dark = Palette.fjordDark),
    ClayOchre(light = Palette.clayLight, onLight = Palette.onClayLight, dark = Palette.clayDark),
}
