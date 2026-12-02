package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/**
 * The canvas of a room without a picture: a diagonal wash from [lightStart] to [light] in the light
 * theme, from [darkStart] to [dark] in the dark one. The dark starts keep each tone's hue a step
 * lighter than its base, as the light starts sit a step darker than theirs.
 */
public enum class RoomTone(
    internal val lightStart: Color,
    internal val light: Color,
    internal val darkStart: Color,
    internal val dark: Color,
) {
    WarmSand(
        lightStart = Palette.sandStart,
        light = Palette.sand,
        darkStart = Palette.sandStartDark,
        dark = Palette.sandDark,
    ),
    OatLimewash(
        lightStart = Palette.oatStart,
        light = Palette.oat,
        darkStart = Palette.oatStartDark,
        dark = Palette.oatDark,
    ),
    MistSlate(
        lightStart = Palette.mistStart,
        light = Palette.mist,
        darkStart = Palette.mistStartDark,
        dark = Palette.mistDark,
    ),
    BirchSage(
        lightStart = Palette.birchStart,
        light = Palette.birch,
        darkStart = Palette.birchStartDark,
        dark = Palette.birchDark,
    ),
    WarmLinen(
        lightStart = Palette.linenStart,
        light = Palette.linen,
        darkStart = Palette.linenStartDark,
        dark = Palette.linenDark,
    ),
    SoftClay(
        lightStart = Palette.clayToneStart,
        light = Palette.clayTone,
        darkStart = Palette.clayToneStartDark,
        dark = Palette.clayToneDark,
    ),
}
