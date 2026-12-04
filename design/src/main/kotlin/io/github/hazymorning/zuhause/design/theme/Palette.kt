package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/**
 * Every colour value of the kit, named once, as the owner's colour concept sets them: one neutral grey scale, a
 * breath cool (OKLCH hue 255°, chroma at most 0.008) and of the same hue in both themes, for every face, ink and
 * control; five accents, each a pair of one hue, darker in the light theme and lighter in the dark one; red for real
 * problems only; and the faces of the weather card, the one face with a colour of its own.
 */
internal object Palette {
    val bgLight = Color(0xFFF4F5F7)
    val surfaceOffLight = Color(0xFFE9EAEC)
    val surfaceOnLight = Color(0xFFFFFFFF)
    val surfaceCardLight = Color(0xFFE9EAEC)
    val navLight = Color(0xFFFFFFFF)
    val controlLight = Color(0xFFDCDEE1)
    val controlOnSurfaceLight = Color(0xFFE9EAEC)
    val trackLight = Color(0xFFDEE0E2)
    val textPrimaryLight = Color(0xFF16181B)
    val textSecondaryLight = Color(0xFF585B5F)
    val textTertiaryLight = Color(0xFF7C7F84)
    val onAccentLight = Color(0xFFFFFFFF)
    val warningLight = Color(0xFFC83B2F)

    val bgDark = Color(0xFF0F1113)
    val surfaceOffDark = Color(0xFF1B1D1F)
    val surfaceOnDark = Color(0xFF2D2F33)
    val surfaceCardDark = Color(0xFF26272A)
    val navDark = Color(0xFF232527)
    val controlDark = Color(0xFF292C2F)
    val controlOnSurfaceDark = Color(0xFF3E4145)
    val trackDark = Color(0xFF45484B)
    val textPrimaryDark = Color(0xFFE1E3E5)
    val textSecondaryDark = Color(0xFFAFB3B8)
    val textTertiaryDark = Color(0xFF7A7E82)
    val onAccentDark = Color(0xFF16181B)
    val warningDark = Color(0xFFF47B74)

    val white = Color(0xFFFFFFFF)

    // The accents, each in the light theme and pressed there, then in the dark theme and pressed there. Pressed is the
    // same hue 0.06 darker in OKLCH lightness; Neutral, the primary ink, a little lighter in light and darker in dark.
    val emerald = Color(0xFF017C59)
    val emeraldPressed = Color(0xFF02684A)
    val emeraldDark = Color(0xFF77CEA9)
    val emeraldDarkPressed = Color(0xFF64BA96)
    val sapphire = Color(0xFF2F62AC)
    val sapphirePressed = Color(0xFF1E5099)
    val sapphireDark = Color(0xFF90B8F2)
    val sapphireDarkPressed = Color(0xFF7EA5DE)
    val copper = Color(0xFFB45922)
    val copperPressed = Color(0xFFA04705)
    val copperDark = Color(0xFFEFAA86)
    val copperDarkPressed = Color(0xFFDB9774)
    val plum = Color(0xFF94436D)
    val plumPressed = Color(0xFF81315C)
    val plumDark = Color(0xFFE0A5C0)
    val plumDarkPressed = Color(0xFFCC92AD)
    val neutral = Color(0xFF16181B)
    val neutralPressed = Color(0xFF313336)
    val neutralDark = Color(0xFFE1E3E5)
    val neutralDarkPressed = Color(0xFFCECFD2)

    // The faces of the weather card by the weather outside: one lightness in every weather, OKLCH L 0.92 in the light
    // theme and 0.255 in the dark one, only the hue and the faintest chroma (at most 0.024) changing; sky colours of
    // the cool family, of one hue in both themes.
    val clearDay = Color(0xFFD8E7F0)
    val clearDayDark = Color(0xFF17252C)
    val clearNight = Color(0xFFDFE5F0)
    val clearNightDark = Color(0xFF1E232E)
    val partlyCloudy = Color(0xFFDCE7EC)
    val partlyCloudyDark = Color(0xFF1B2429)
    val cloudy = Color(0xFFE2E5E8)
    val cloudyDark = Color(0xFF212326)
    val fog = Color(0xFFE4E4E6)
    val fogDark = Color(0xFF222324)
    val rain = Color(0xFFDEE6EE)
    val rainDark = Color(0xFF1B242C)
    val thunderstorm = Color(0xFFE2E4EF)
    val thunderstormDark = Color(0xFF21222C)
    val snow = Color(0xFFDBE7E9)
    val snowDark = Color(0xFF1B2527)
}
