package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/**
 * Every colour value of the kit, named once, as the owner's colour concept sets them: one neutral grey scale, a
 * breath cool (OKLCH hue 255°, chroma at most 0.008) and of the same hue in both themes, for every face, ink and
 * control; the neutral accent and the coloured ones an own accent may start from; red for real problems only,
 * orange for what is worth a look; and the discs of Home's head, the one face with a colour of its own.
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
    val cautionLight = Color(0xFFC16302)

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
    val cautionDark = Color(0xFFF0A556)

    val white = Color(0xFFFFFFFF)

    // The concept's four coloured accents in the light theme, which an own accent may be: emerald, the colour one starts
    // from, and the others, which a choice kept from before own colours stands for.
    val emerald = Color(0xFF017C59)
    val sapphire = Color(0xFF2F62AC)
    val copper = Color(0xFFB45922)
    val plum = Color(0xFF94436D)

    // The neutral accent, the primary ink, a little lighter while pressed in the light theme and darker in the dark one.
    val neutral = Color(0xFF16181B)
    val neutralPressed = Color(0xFF313336)
    val neutralDark = Color(0xFFE1E3E5)
    val neutralDarkPressed = Color(0xFFCECFD2)

    // The discs of the weather in Home's head by the weather outside, raised off the block they lie in as a face that
    // is on is: one lightness in every weather, OKLCH L 0.975 in the light theme and 0.305 in the dark one, a face's
    // that is on, only the hue and the faintest chroma changing, at most 0.014 in the light theme, as much as so light
    // a sky colour allows, and 0.024 in the dark one; sky colours of the cool family, of one hue in both themes.
    val clearDay = Color(0xFFEEF9FF)
    val clearDayDark = Color(0xFF233139)
    val clearNight = Color(0xFFF3F7FF)
    val clearNightDark = Color(0xFF2A2F3A)
    val partlyCloudy = Color(0xFFF0F8FC)
    val partlyCloudyDark = Color(0xFF273136)
    val cloudy = Color(0xFFF5F7F9)
    val cloudyDark = Color(0xFF2D2F32)
    val fog = Color(0xFFF6F6F8)
    val fogDark = Color(0xFF2E2F30)
    val rain = Color(0xFFF2F8FD)
    val rainDark = Color(0xFF273039)
    val thunderstorm = Color(0xFFF5F6FE)
    val thunderstormDark = Color(0xFF2D2E39)
    val snow = Color(0xFFF0F9FA)
    val snowDark = Color(0xFF273133)

    // The discs of what is urgent in Home's head, a pale face of their ink's hue, as light as the weather's in the
    // light theme and as dark in the dark one, yet tinted enough to tell at a glance: a warning's orange, OKLCH hue 70
    // and 65, and an alarm's red, hue 25, the hue of the red for real problems.
    val cautionDisc = Color(0xFFFFEDD9)
    val cautionDiscDark = Color(0xFF45301C)
    val warningDisc = Color(0xFFFFE6E4)
    val warningDiscDark = Color(0xFF492826)
}
