package io.github.hazymorning.balm.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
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
    /** Short messages at the bottom: a tone of their own, their text and their action, each clearly readable. */
    val toast: Color,
    val onToast: Color,
    val toastAction: Color,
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

// Warm, quiet neutrals with one calm blue: light surfaces stand out by tone and a soft shadow, dark ones by tone alone.
private val Light = Palette(
    canvas = Color(0xFFFBFAF8),
    surface = Color(0xFFF1EFEB),
    raised = Color(0xFFFFFFFF),
    sunken = Color(0xFFE7E4DE),
    ink = Color(0xFF24221F),
    inkMuted = Color(0xFF5F5A53),
    inkFaint = Color(0xFF7D776E),
    accent = Color(0xFF0B57D0),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0xFFD3E3FD),
    onAccentSoft = Color(0xFF041E49),
    danger = Color(0xFFB3261E),
    dangerSoft = Color(0xFFF9DEDC),
    onDangerSoft = Color(0xFF410E0B),
    warning = Color(0xFF8C5000),
    toast = Color(0xFF2E2C29),
    onToast = Color(0xFFF3F0EB),
    toastAction = Color(0xFFA8C7FA),
    codeTag = Color(0xFF0B57D0),
    codeAttribute = Color(0xFF8C5000),
    codeString = Color(0xFF146C2E),
    codeNumber = Color(0xFFB3261E),
    codeComment = Color(0xFF7D776E),
    codePlaceholder = Color(0xFF7438B8),
    codePunctuation = Color(0xFF5F5A53),
    cardElevation = 1.dp,
    isDark = false,
)

private val Dark = Palette(
    canvas = Color(0xFF1A1918),
    surface = Color(0xFF252422),
    raised = Color(0xFF2E2C29),
    sunken = Color(0xFF141312),
    ink = Color(0xFFE4DFD8),
    inkMuted = Color(0xFFA9A398),
    inkFaint = Color(0xFF8A847B),
    accent = Color(0xFFA8C7FA),
    onAccent = Color(0xFF062E6F),
    accentSoft = Color(0xFF0F3A63),
    onAccentSoft = Color(0xFFD3E3FD),
    danger = Color(0xFFF2B8B5),
    dangerSoft = Color(0xFF5C1D1A),
    onDangerSoft = Color(0xFFF9DEDC),
    warning = Color(0xFFFFB870),
    toast = Color(0xFF3A3834),
    onToast = Color(0xFFEDE8E1),
    toastAction = Color(0xFFA8C7FA),
    codeTag = Color(0xFFA8C7FA),
    codeAttribute = Color(0xFFFFB870),
    codeString = Color(0xFF7ED492),
    codeNumber = Color(0xFFF2B8B5),
    codeComment = Color(0xFF8A847B),
    codePlaceholder = Color(0xFFD7BAFF),
    codePunctuation = Color(0xFFA9A398),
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
        inversePrimary = toastAction,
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
        inverseSurface = toast,
        inverseOnSurface = onToast,
        error = danger,
        onError = if (isDark) Color(0xFF601410) else Color(0xFFFFFFFF),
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

/** Motion, soft but quick: what comes slows into place, what goes leaves a little faster. */
object Motion {
    const val ENTER = 220
    const val EXIT = 160
    private val Settle = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> enter(): FiniteAnimationSpec<T> = tween(ENTER, easing = Settle)

    fun <T> exit(): FiniteAnimationSpec<T> = tween(EXIT, easing = FastOutLinearInEasing)
}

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
