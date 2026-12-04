package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/**
 * Every colour value of the kit, named once: the owner's Nordic architectural palette, grey in tonal steps (canvas,
 * passive, active, elevated), cool in the light theme and a quiet green grey in the dark one, and one accent. In the
 * dark theme a round control's disc stands a clear step above every face it lies on, a room's tone included. The inks
 * are soft, a green black and a green white, never pure black or white. Two values differ from the owner's design on
 * purpose: the third ink is a step darker in light and lighter in dark so that "Off" reads at WCAG AA on a passive
 * tile (the design's #7A7A74 on #EAEAE5 is 3.6:1), and warnings are amber, which no accent can be mistaken for.
 */
internal object Palette {
    val canvasLight = Color(0xFFF5F5F2)
    val passiveLight = Color(0xFFEAEAE5)
    val activeLight = Color(0xFFFFFFFF)
    val elevatedLight = Color(0xFFFAF9F7)
    val controlLight = Color(0xFFDFDFD9)
    val controlRaisedLight = Color(0xFFECECE7)
    val inkLight = Color(0xFF1B201D)
    val inkSecondaryLight = Color(0xFF5A615C)
    val inkTertiaryLight = Color(0xFF636A65)

    val canvasDark = Color(0xFF0E100F)
    val passiveDark = Color(0xFF171A18)
    val activeDark = Color(0xFF222724)
    val elevatedDark = Color(0xFF1B1F1D)
    val controlDark = Color(0xFF2E3530)
    val controlRaisedDark = Color(0xFF2E3530)
    val inkDark = Color(0xFFEAECE8)
    val inkSecondaryDark = Color(0xFF98A09A)
    val inkTertiaryDark = Color(0xFF8A928C)

    // The stand-in cover of media without artwork: a soft warm grey.
    val artworkLight = Color(0xFFE4E4DE)
    val artworkDark = Color(0xFF272B29)

    val warningLight = Color(0xFF9A5500)
    val warningSurfaceLight = Color(0xFFFBF0E1)
    val warningDark = Color(0xFFF0A848)
    val warningSurfaceDark = Color(0xFF2A2216)

    val white = Color(0xFFFFFFFF)

    // A round button on a picture: a solid dark disc that reads on the lightest picture and on the busiest.
    val photoControl = Color(0xFF1B1F1D)

    // The four accents: light, its ink, dark, its ink. The dark ones are muted pigments, a sage, a slate, a bronze and
    // a clay, so that none glows on the dark canvas.
    val moss = Color(0xFF265341)
    val mossDark = Color(0xFF92AD98)
    val onMossDark = Color(0xFF0B1A13)
    val fjord = Color(0xFF2B4F6B)
    val fjordDark = Color(0xFF87A9C5)
    val onFjordDark = Color(0xFF0C1720)
    val oak = Color(0xFF785233)
    val oakDark = Color(0xFFC6A384)
    val onOakDark = Color(0xFF1C130B)
    val terracotta = Color(0xFF8C4636)
    val terracottaDark = Color(0xFFCA998D)
    val onTerracottaDark = Color(0xFF1F100D)

    // The faces of rooms without a picture: quiet tints of the grey steps, cool to warm, one flat colour each, and none
    // of them green, which reads as a cast on a grey face.
    val stone = Color(0xFFE2E1DB)
    val stoneDark = Color(0xFF26272A)
    val ash = Color(0xFFE0DFDD)
    val ashDark = Color(0xFF272928)
    val mist = Color(0xFFDBDFE3)
    val mistDark = Color(0xFF242A30)
    val linen = Color(0xFFE4E0D8)
    val linenDark = Color(0xFF2A2823)
    val clay = Color(0xFFE6DDD7)
    val clayDark = Color(0xFF2C2522)

    // The faces of the weather card, by the weather outside: greys with a faint tint, a little more of it than a
    // room's, warm in the sun, blue in rain and snow, violet in a thunderstorm and at night, rose in severe weather and
    // all but grey under clouds and fog; none of them green.
    val sun = Color(0xFFEFE7D6)
    val sunDark = Color(0xFF2C251B)
    val night = Color(0xFFE0E2EF)
    val nightDark = Color(0xFF20212B)
    val clouds = Color(0xFFDFE7EE)
    val cloudsDark = Color(0xFF1F2529)
    val overcast = Color(0xFFE0E3E6)
    val overcastDark = Color(0xFF222426)
    val fog = Color(0xFFE5E4E2)
    val fogDark = Color(0xFF262523)
    val rain = Color(0xFFD8E5F0)
    val rainDark = Color(0xFF1B242C)
    val downpour = Color(0xFFD5DFEE)
    val downpourDark = Color(0xFF19202B)
    val snow = Color(0xFFE4EDF0)
    val snowDark = Color(0xFF23292B)
    val storm = Color(0xFFE3DFED)
    val stormDark = Color(0xFF221E29)
    val wind = Color(0xFFDFE8EA)
    val windDark = Color(0xFF1F2527)
    val severe = Color(0xFFF1E2E1)
    val severeDark = Color(0xFF2B2120)

    // A day's rain on the weather card: a muted blue that stands at least 3:1 off every face of the card.
    val rainMark = Color(0xFF567896)
    val rainMarkDark = Color(0xFF8BA9C2)
}
