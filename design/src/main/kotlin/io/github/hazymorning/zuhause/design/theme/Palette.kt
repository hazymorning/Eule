package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/**
 * Every colour value of the kit, named once, as the owner's colour concept sets them: one neutral grey scale, a
 * breath cool (OKLCH hue 255°, chroma at most 0.008) and of the same hue in both themes, for every face, ink and
 * control; the neutral accent and the coloured ones an own accent may start from; and red for real problems only.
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
    val textSecondaryLight = Color(0xFF4D5054)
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
    val textSecondaryDark = Color(0xFFC2C6CB)
    val textTertiaryDark = Color(0xFF7A7E82)
    val onAccentDark = Color(0xFF16181B)
    val warningDark = Color(0xFFF47B74)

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
}
