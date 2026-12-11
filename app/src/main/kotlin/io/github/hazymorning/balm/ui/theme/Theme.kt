package io.github.hazymorning.balm.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Colors beyond Material's roles: quieter text, the editor's syntax colors and how surfaces lift. */
@Immutable
data class Palette(
    val canvas: Color,
    val surface: Color,
    val raised: Color,
    val sunken: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkFaint: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val onAccentSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val onDangerSoft: Color,
    val warning: Color,
    val codeTag: Color,
    val codeAttribute: Color,
    val codeString: Color,
    val codeNumber: Color,
    val codeComment: Color,
    val codePlaceholder: Color,
    val codePunctuation: Color,
    /** Light surfaces lift with a soft shadow; dark ones only by their tone. */
    val cardElevation: Dp,
    val isDark: Boolean,
)

private val Light = Palette(
    canvas = Color(0xFFF2F0E9),
    surface = Color(0xFFFAF9F5),
    raised = Color(0xFFFFFFFF),
    sunken = Color(0xFFE8E5DB),
    ink = Color(0xFF1D2A2B),
    inkMuted = Color(0xFF55625F),
    inkFaint = Color(0xFF7B8784),
    accent = Color(0xFF2F5F5B),
    onAccent = Color(0xFFF7F6F0),
    accentSoft = Color(0xFFDCE7E1),
    onAccentSoft = Color(0xFF1C3D3A),
    danger = Color(0xFF9C4331),
    dangerSoft = Color(0xFFF4DED6),
    onDangerSoft = Color(0xFF5A2318),
    warning = Color(0xFF8C6239),
    codeTag = Color(0xFF2F5F5B),
    codeAttribute = Color(0xFF8C6239),
    codeString = Color(0xFF4F7A3B),
    codeNumber = Color(0xFFA14E3A),
    codeComment = Color(0xFF7B8784),
    codePlaceholder = Color(0xFF7D5A86),
    codePunctuation = Color(0xFF55625F),
    cardElevation = 2.dp,
    isDark = false,
)

private val Dark = Palette(
    canvas = Color(0xFF10191B),
    surface = Color(0xFF182427),
    raised = Color(0xFF203033),
    sunken = Color(0xFF0B1315),
    ink = Color(0xFFE5E6DD),
    inkMuted = Color(0xFFA9B4B1),
    inkFaint = Color(0xFF7F8C89),
    accent = Color(0xFF93C4B8),
    onAccent = Color(0xFF0E2522),
    accentSoft = Color(0xFF243B3C),
    onAccentSoft = Color(0xFFCFE5DD),
    danger = Color(0xFFE7A493),
    dangerSoft = Color(0xFF3D2420),
    onDangerSoft = Color(0xFFF6D5CB),
    warning = Color(0xFFD9B38C),
    codeTag = Color(0xFF93C4B8),
    codeAttribute = Color(0xFFD9B38C),
    codeString = Color(0xFFAFCB95),
    codeNumber = Color(0xFFE3A08A),
    codeComment = Color(0xFF7F8C89),
    codePlaceholder = Color(0xFFC9AAD2),
    codePunctuation = Color(0xFFA9B4B1),
    cardElevation = 0.dp,
    isDark = true,
)

private fun Palette.scheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentSoft,
        onPrimaryContainer = onAccentSoft,
        inversePrimary = accent,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = accentSoft,
        onSecondaryContainer = onAccentSoft,
        tertiary = codePlaceholder,
        onTertiary = onAccent,
        tertiaryContainer = accentSoft,
        onTertiaryContainer = onAccentSoft,
        background = canvas,
        onBackground = ink,
        surface = canvas,
        onSurface = ink,
        surfaceVariant = sunken,
        onSurfaceVariant = inkMuted,
        surfaceTint = Color.Transparent,
        inverseSurface = if (isDark) Color(0xFFE5E6DD) else Color(0xFF223132),
        inverseOnSurface = if (isDark) Color(0xFF10191B) else Color(0xFFF2F0E9),
        error = danger,
        onError = if (isDark) Color(0xFF3D1A12) else Color(0xFFFFFFFF),
        errorContainer = dangerSoft,
        onErrorContainer = onDangerSoft,
        outline = inkFaint,
        outlineVariant = Color.Transparent,
        surfaceBright = raised,
        surfaceDim = canvas,
        surfaceContainerLowest = raised,
        surfaceContainerLow = surface,
        surfaceContainer = raised,
        surfaceContainerHigh = raised,
        surfaceContainerHighest = sunken,
    )
}

private val BalmTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Normal),
        headlineMedium = base.headlineMedium.copy(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.Normal),
        headlineSmall = base.headlineSmall.copy(fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Normal),
        titleLarge = base.titleLarge.copy(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium),
        titleMedium = base.titleMedium.copy(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
        bodyLarge = base.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.1.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp),
        labelLarge = base.labelLarge.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
    )
}

val CodeStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp, lineHeight = 22.sp)

private val BalmShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

/** Spacing steps; screens breathe, nothing sits tight. */
object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
    val screen = 24.dp
}

val LocalPalette = staticCompositionLocalOf { Light }

object BalmTheme {
    val palette: Palette @Composable get() = LocalPalette.current
}

@Composable
fun BalmTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val palette = if (dark) Dark else Light
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.scheme(),
            typography = BalmTypography,
            shapes = BalmShapes,
            content = content,
        )
    }
}
