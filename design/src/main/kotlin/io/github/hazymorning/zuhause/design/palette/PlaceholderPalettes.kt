package io.github.hazymorning.zuhause.design.palette

import androidx.compose.ui.graphics.Color

/**
 * Placeholder palettes: one fixed value per colour role and theme, the only place colour roles get
 * values until the palette algorithm (foundations 9.6) replaces this file. They meet none of the
 * contrast requirements on purpose and are the same for every backdrop. The window theme
 * (res/values/themes.xml, res/values-night/themes.xml) repeats `backdropBottom`.
 */
internal object PlaceholderPalettes {
    val light: Palette =
        Palette(
            backdropTop = Color(0xFFEDE8E0),
            backdropBottom = Color(0xFFE3DCD1),
            roomFaceStart = Color(0xFFD9D0C3),
            roomFaceEnd = Color(0xFFC9BEAF),
            surface = Color(0xFFF7F3ED),
            surfacePressed = Color(0xFFE9E2D8),
            surfaceSheet = Color(0xFFFBF9F5),
            surfaceField = Color(0xFFEFE9E1),
            surfaceDisabled = Color(0xFFEAE4DB),
            onSurface = Color(0xFF201C17),
            onSurfaceMuted = Color(0xFF5F574D),
            hairline = Color(0x24201C17),
            outline = Color(0xFF8A8176),
            coverBand = Color(0xFFCFC6B9),
            handle = Color(0x1A201C17),
            lit = Color(0xFFF6D9A9),
            litFill = Color(0xFFEDBF79),
            litPressed = Color(0xFFF0CE98),
            onLit = Color(0xFF2B2015),
            accentOnLit = Color(0xFF7D4B00),
            action = Color(0xFF7A4A00),
            onAction = Color(0xFFFFFFFF),
            selection = Color(0xFF8A5300),
            holdTrack = Color(0xFF6B5A44),
            holdProgress = Color(0xFF201C17),
            holdTrackOnLit = Color(0xFFC39556),
            holdProgressOnLit = Color(0xFF2B2015),
            litDisabled = Color(0xFFEFE4D2),
            litFillDisabled = Color(0xFFE4D3B7),
            onLitDisabled = Color(0xFF4B4136),
            accentOnLitDisabled = Color(0xFF86683C),
            warning = Color(0xFFB3261E),
            warningOnLit = Color(0xFF981E17),
            warningSurface = Color(0xFFB3261E),
            onWarningSurface = Color(0xFFFFFFFF),
            warningOnImage = Color(0xFFFFB4A9),
        )

    val dark: Palette =
        Palette(
            backdropTop = Color(0xFF25221E),
            backdropBottom = Color(0xFF1A1815),
            roomFaceStart = Color(0xFF3B362F),
            roomFaceEnd = Color(0xFF2E2A25),
            surface = Color(0xFF2D2925),
            surfacePressed = Color(0xFF37322D),
            surfaceSheet = Color(0xFF242120),
            surfaceField = Color(0xFF302C28),
            surfaceDisabled = Color(0xFF272421),
            onSurface = Color(0xFFF2EDE6),
            onSurfaceMuted = Color(0xFFB9B0A5),
            hairline = Color(0x29F2EDE6),
            outline = Color(0xFF908779),
            coverBand = Color(0xFF4A433B),
            handle = Color(0x1AF2EDE6),
            lit = Color(0xFFC99A55),
            litFill = Color(0xFFAE7E38),
            litPressed = Color(0xFFBD8E4A),
            onLit = Color(0xFF1F160B),
            accentOnLit = Color(0xFF3E2B0E),
            action = Color(0xFFE8B56A),
            onAction = Color(0xFF2A1C08),
            selection = Color(0xFFE8B56A),
            holdTrack = Color(0xFF6E5A3E),
            holdProgress = Color(0xFFF2EDE6),
            holdTrackOnLit = Color(0xFF9A733B),
            holdProgressOnLit = Color(0xFF1F160B),
            litDisabled = Color(0xFF6B5639),
            litFillDisabled = Color(0xFF594830),
            onLitDisabled = Color(0xFFE1D7C9),
            accentOnLitDisabled = Color(0xFFD9B57E),
            warning = Color(0xFFFF8A7A),
            warningOnLit = Color(0xFF7A140E),
            warningSurface = Color(0xFFC4352A),
            onWarningSurface = Color(0xFFFFFFFF),
            warningOnImage = Color(0xFFFFB4A9),
        )
}
