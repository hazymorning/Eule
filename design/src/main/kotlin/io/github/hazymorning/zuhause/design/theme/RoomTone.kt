package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/**
 * The face of a room without a picture: one flat colour, [light] in the light theme and [dark] in the dark one. The
 * faces are quiet tints of the grey steps, so a room without a picture sits beside a photographed one without breaking
 * the calm.
 */
public enum class RoomTone(internal val light: Color, internal val dark: Color) {
    Stone(Palette.stone, Palette.stoneDark),
    Sage(Palette.sage, Palette.sageDark),
    Mist(Palette.mist, Palette.mistDark),
    Linen(Palette.linen, Palette.linenDark),
    Birch(Palette.birch, Palette.birchDark),
    Clay(Palette.clay, Palette.clayDark),
}
