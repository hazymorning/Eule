package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/**
 * Every colour value of the kit, named once: the owner's Nordic architectural palette, cool grey in tonal steps
 * (canvas, passive, active, elevated) and one accent. Two values differ from the owner's design on purpose: the third
 * ink is a step darker in light and lighter in dark so that "Off" reads at WCAG AA on a passive tile (the design's
 * #7A7A74 on #EAEAE5 is 3.6:1), and warnings are amber, which no accent can be mistaken for.
 */
internal object Palette {
    val canvasLight = Color(0xFFF5F5F2)
    val passiveLight = Color(0xFFEAEAE5)
    val activeLight = Color(0xFFFFFFFF)
    val elevatedLight = Color(0xFFFAF9F7)
    val controlLight = Color(0xFFDFDFD9)
    val controlRaisedLight = Color(0xFFECECE7)
    val inkLight = Color(0xFF141413)
    val inkSecondaryLight = Color(0xFF575753)
    val inkTertiaryLight = Color(0xFF686862)

    val canvasDark = Color(0xFF0F1011)
    val passiveDark = Color(0xFF18191B)
    val activeDark = Color(0xFF222427)
    val elevatedDark = Color(0xFF1A1B1E)
    val controlDark = Color(0xFF232529)
    val controlRaisedDark = Color(0xFF2B2E32)
    val inkDark = Color(0xFFF4F4F2)
    val inkSecondaryDark = Color(0xFF9D9FA3)
    val inkTertiaryDark = Color(0xFF888B91)

    val warningLight = Color(0xFF9A5500)
    val warningSurfaceLight = Color(0xFFFBF0E1)
    val warningDark = Color(0xFFF0A848)
    val warningSurfaceDark = Color(0xFF2A2216)

    val white = Color(0xFFFFFFFF)

    // The four accents: light, its ink, dark, its ink.
    val moss = Color(0xFF265341)
    val mossDark = Color(0xFF6BAE92)
    val onMossDark = Color(0xFF0B1A13)
    val fjord = Color(0xFF2B4F6B)
    val fjordDark = Color(0xFF7AA6C9)
    val onFjordDark = Color(0xFF0C1720)
    val oak = Color(0xFF785233)
    val oakDark = Color(0xFFCFA074)
    val onOakDark = Color(0xFF1C130B)
    val terracotta = Color(0xFF8C4636)
    val terracottaDark = Color(0xFFD78D7C)
    val onTerracottaDark = Color(0xFF1F100D)

    // The washes of rooms without a picture: quiet tints of the grey steps, cool to warm.
    val stoneStart = Color(0xFFE2E1DB)
    val stone = Color(0xFFF1F1EE)
    val stoneStartDark = Color(0xFF26272A)
    val stoneDark = Color(0xFF141517)
    val sageStart = Color(0xFFDCE1DA)
    val sage = Color(0xFFEFF1EE)
    val sageStartDark = Color(0xFF232A26)
    val sageDark = Color(0xFF131614)
    val mistStart = Color(0xFFDBDFE3)
    val mist = Color(0xFFEFF1F2)
    val mistStartDark = Color(0xFF242A30)
    val mistDark = Color(0xFF131517)
    val linenStart = Color(0xFFE4E0D8)
    val linen = Color(0xFFF3F1ED)
    val linenStartDark = Color(0xFF2A2823)
    val linenDark = Color(0xFF151413)
    val birchStart = Color(0xFFDFE0D6)
    val birch = Color(0xFFF1F1EC)
    val birchStartDark = Color(0xFF282922)
    val birchDark = Color(0xFF141512)
    val clayStart = Color(0xFFE6DDD7)
    val clay = Color(0xFFF4F0ED)
    val clayStartDark = Color(0xFF2C2522)
    val clayDark = Color(0xFF161312)
}
