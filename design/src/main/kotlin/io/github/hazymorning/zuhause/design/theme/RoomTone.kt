package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/**
 * The face of a room without a picture: a diagonal wash from [lightStart] to [light] in the light theme, from
 * [darkStart] to [dark] in the dark one. The washes are quiet tints of the grey steps, so a room without a picture sits
 * beside a photographed one without breaking the calm.
 */
public enum class RoomTone(
    internal val lightStart: Color,
    internal val light: Color,
    internal val darkStart: Color,
    internal val dark: Color,
) {
    Stone(Palette.stoneStart, Palette.stone, Palette.stoneStartDark, Palette.stoneDark),
    Sage(Palette.sageStart, Palette.sage, Palette.sageStartDark, Palette.sageDark),
    Mist(Palette.mistStart, Palette.mist, Palette.mistStartDark, Palette.mistDark),
    Linen(Palette.linenStart, Palette.linen, Palette.linenStartDark, Palette.linenDark),
    Birch(Palette.birchStart, Palette.birch, Palette.birchStartDark, Palette.birchDark),
    Clay(Palette.clayStart, Palette.clay, Palette.clayStartDark, Palette.clayDark),
}
