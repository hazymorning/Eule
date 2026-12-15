package io.github.hazymorning.malu.ui.theme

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.data.DashboardLook
import io.github.hazymorning.malu.design.Elevation
import io.github.hazymorning.malu.design.Radius
import io.github.hazymorning.malu.design.Sizes
import io.github.hazymorning.malu.design.TypeTokens
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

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
    val toast: Color,
    val onToast: Color,
    val toastAction: Color,
    val codeTag: Color,
    val codeAttribute: Color,
    val codeString: Color,
    val codeNumber: Color,
    val codeComment: Color,
    val codePlaceholder: Color,
    val cardElevation: Dp,
    val isDark: Boolean,
)

/**
 * What the app's own designs take from neither the Malu tones nor the ink: danger, warning, the editor's colors and how
 * far cards stand out.
 */
private val LightBase = Palette(
    canvas = Color(0xFFFFFFFF),
    surface = Color(0xFFF0F3F8),
    raised = Color(0xFFFFFFFF),
    sunken = Color(0xFFE6EAF0),
    ink = Color(0xFF1F1F1F),
    inkMuted = Color(0xFF444746),
    inkFaint = Color(0xFF747775),
    accent = Color.Unspecified,
    onAccent = Color.Unspecified,
    accentSoft = Color.Unspecified,
    onAccentSoft = Color.Unspecified,
    danger = Color(0xFFB3261E),
    dangerSoft = Color(0xFFF9DEDC),
    onDangerSoft = Color(0xFF410E0B),
    warning = Color(0xFF8C5000),
    toast = Color(0xFF2F3033),
    onToast = Color(0xFFF2F2F2),
    toastAction = Color.Unspecified,
    codeTag = Color.Unspecified,
    codeAttribute = Color(0xFF8C5000),
    codeString = Color(0xFF146C2E),
    codeNumber = Color(0xFFB3261E),
    codeComment = Color(0xFF747775),
    codePlaceholder = Color.Unspecified,
    cardElevation = Elevation.card,
    isDark = false,
)

private val DarkBase = Palette(
    canvas = Color(0xFF131314),
    surface = Color(0xFF1F2023),
    raised = Color(0xFF2A2B2F),
    sunken = Color(0xFF0E0E0F),
    ink = Color(0xFFE3E3E3),
    inkMuted = Color(0xFFC4C7C5),
    inkFaint = Color(0xFF8E918F),
    accent = Color.Unspecified,
    onAccent = Color.Unspecified,
    accentSoft = Color.Unspecified,
    onAccentSoft = Color.Unspecified,
    danger = Color(0xFFF2B8B5),
    dangerSoft = Color(0xFF5C1D1A),
    onDangerSoft = Color(0xFFF9DEDC),
    warning = Color(0xFFFFB870),
    toast = Color(0xFF3A3B3F),
    onToast = Color(0xFFE3E3E3),
    toastAction = Color.Unspecified,
    codeTag = Color.Unspecified,
    codeAttribute = Color(0xFFFFB870),
    codeString = Color(0xFF7ED492),
    codeNumber = Color(0xFFF2B8B5),
    codeComment = Color(0xFF8E918F),
    codePlaceholder = Color.Unspecified,
    cardElevation = Elevation.none,
    isDark = true,
)

/** The tones of the Malu style's dashboard, as its stylesheet gives them to the app. */
internal val MaluLook = DashboardLook(
    page = 0xFFF7F5F1.toInt(),
    surface = 0xFFEFEAE2.toInt(),
    raised = 0xFFFFFFFF.toInt(),
    ink = 0xFF1F1D1A.toInt(),
    inkMuted = 0xFF66615A.toInt(),
    radius = 24f,
    dark = false,
)

internal val MaluNightLook = DashboardLook(
    page = 0xFF1A1918.toInt(),
    surface = 0xFF252422.toInt(),
    raised = 0xFF312E2A.toInt(),
    ink = 0xFFE4DFD8.toInt(),
    inkMuted = 0xFF9C968D.toInt(),
    radius = 24f,
    dark = true,
)

/**
 * The app's own light design: the Malu tones, which the splash already shows and the recommended dashboard keeps. It has
 * no color of its own: [monochrome] gives the accent, a toast's action and the editor's tags and placeholders the ink,
 * on every screen.
 */
internal val Light = checkNotNull(paletteOf(MaluLook)).monochrome()

/** The app's own dark design, in ink as [Light] is. */
internal val Dark = checkNotNull(paletteOf(MaluNightLook)).monochrome()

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

/**
 * Cabin, the font of the Malu style, also on the app's own screens, so that the app and its dashboard read as one. One
 * variable file holds the weights from 400 to 700; each weight sets its axis. Characters it lacks, as of other scripts,
 * come from the system's font.
 */
val Cabin = FontFamily(listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { Font(R.font.cabin, it) })

private val MaluTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(
            fontSize = TypeTokens.displaySize,
            lineHeight = TypeTokens.displayLine,
            fontWeight = FontWeight.Normal,
        ),
        headlineMedium = base.headlineMedium.copy(
            fontSize = TypeTokens.headlineSize,
            lineHeight = TypeTokens.headlineLine,
            fontWeight = FontWeight.Normal,
        ),
        headlineSmall = base.headlineSmall.copy(
            fontSize = TypeTokens.headlineSmallSize,
            lineHeight = TypeTokens.headlineSmallLine,
            fontWeight = FontWeight.Normal,
        ),
        titleLarge = base.titleLarge.copy(fontSize = TypeTokens.titleLargeSize, lineHeight = TypeTokens.titleLargeLine, fontWeight = FontWeight.Medium),
        titleMedium = base.titleMedium.copy(
            fontSize = TypeTokens.titleSize,
            lineHeight = TypeTokens.titleLine,
            fontWeight = FontWeight.Medium,
            letterSpacing = TypeTokens.tracking,
        ),
        bodyLarge = base.bodyLarge.copy(fontSize = TypeTokens.bodyLargeSize, lineHeight = TypeTokens.bodyLargeLine, letterSpacing = TypeTokens.bodyTracking),
        bodyMedium = base.bodyMedium.copy(fontSize = TypeTokens.bodySize, lineHeight = TypeTokens.bodyLine, letterSpacing = TypeTokens.bodyTracking),
        labelLarge = base.labelLarge.copy(
            fontSize = TypeTokens.labelSize,
            lineHeight = TypeTokens.labelLine,
            fontWeight = FontWeight.Medium,
            letterSpacing = TypeTokens.labelTracking,
        ),
    )
}.let { type ->
    type.copy(
        displayLarge = type.displayLarge.copy(fontFamily = Cabin),
        displayMedium = type.displayMedium.copy(fontFamily = Cabin),
        displaySmall = type.displaySmall.copy(fontFamily = Cabin),
        headlineLarge = type.headlineLarge.copy(fontFamily = Cabin),
        headlineMedium = type.headlineMedium.copy(fontFamily = Cabin),
        headlineSmall = type.headlineSmall.copy(fontFamily = Cabin),
        titleLarge = type.titleLarge.copy(fontFamily = Cabin),
        titleMedium = type.titleMedium.copy(fontFamily = Cabin),
        titleSmall = type.titleSmall.copy(fontFamily = Cabin),
        bodyLarge = type.bodyLarge.copy(fontFamily = Cabin),
        bodyMedium = type.bodyMedium.copy(fontFamily = Cabin),
        bodySmall = type.bodySmall.copy(fontFamily = Cabin),
        labelLarge = type.labelLarge.copy(fontFamily = Cabin),
        labelMedium = type.labelMedium.copy(fontFamily = Cabin),
        labelSmall = type.labelSmall.copy(fontFamily = Cabin),
    )
}

val CodeStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = TypeTokens.codeSize, lineHeight = TypeTokens.codeLine)

internal val MaluShapes = Shapes(
    extraSmall = RoundedCornerShape(Radius.extraSmall),
    small = RoundedCornerShape(Radius.small),
    medium = RoundedCornerShape(Radius.medium),
    large = RoundedCornerShape(Radius.large),
    extraLarge = RoundedCornerShape(Radius.extraLarge),
)

internal val FieldShape = RoundedCornerShape(Radius.field)

object Motion {
    const val ENTER = 220
    const val EXIT = 160
    private val Settle = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> enter(): FiniteAnimationSpec<T> = tween(ENTER, easing = Settle)

    fun <T> exit(): FiniteAnimationSpec<T> = tween(EXIT, easing = FastOutLinearInEasing)
}

/** Screens of words and switches keep to this width, a bottom sheet's, in the middle of a wider window. */
val ReadingWidth = Sizes.reading

/** The outer corner of a group of bands: the look's card corner, at most [Radius.groupMax]. */
val LocalGroupCorner = staticCompositionLocalOf { Radius.groupMax }

val LocalPalette = staticCompositionLocalOf { Light }

val LocalFieldShape = staticCompositionLocalOf<Shape> { FieldShape }

object MaluTheme {
    val palette: Palette @Composable get() = LocalPalette.current
    val fieldShape: Shape @Composable get() = LocalFieldShape.current
}

@Composable
fun MaluTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val palette = if (dark) Dark else Light
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.scheme(),
            typography = MaluTypography,
            shapes = MaluShapes,
            content = content,
        )
    }
}

/**
 * The screens above the dashboard use the colors of its [look] where its page declares one,
 * and are monochrome either way.
 */
@Composable
fun SettingsTheme(look: DashboardLook?, content: @Composable () -> Unit) {
    val palette = rememberSettingsPalette(look)
    val scheme = remember(palette) { palette.scheme() }
    val shapes = remember(look?.radius) { settingsShapes(look?.radius) }
    val corner = look?.radius?.takeIf { it.isFinite() }?.coerceIn(0f, MOST_RADIUS)?.let(Radius::fromLook)?.coerceAtMost(Radius.groupMax)
        ?: Radius.groupMax
    CompositionLocalProvider(LocalPalette provides palette, LocalFieldShape provides fieldShape(shapes), LocalGroupCorner provides corner) {
        MaterialTheme(colorScheme = scheme, typography = MaluTypography, shapes = shapes, content = content)
    }
}

@Composable
fun rememberSettingsPalette(look: DashboardLook?): Palette {
    val dark = isSystemInDarkTheme()
    return remember(look, dark) { settingsPalette(look, dark) }
}

fun settingsPalette(look: DashboardLook?, dark: Boolean): Palette {
    val declared = look?.takeIf { it.dark == dark }?.let(::paletteOf)
    return (declared ?: if (dark) Dark else Light).monochrome()
}

/** Tones the look leaves out, or that would blend with those around them, are derived from its own a step at a time. */
private fun paletteOf(look: DashboardLook): Palette? {
    val canvas = Color(look.page ?: return null)
    val ink = Color(look.ink ?: return null)
    // Unreadable settings would also hide the way to fix the stylesheet, so the app's own colors stay instead.
    if (contrast(ink, canvas) < INK_CONTRAST) return null
    val surface = apart(Color(look.surface ?: return null), ink, listOf(canvas), from = 0)
    val darkTones = ink.lightness() > canvas.lightness()
    val lift = look.raised?.let(::Color) ?: if (darkTones) {
        apart(surface, ink, listOf(canvas, surface))
    } else {
        lerp(if (canvas.lightness() > surface.lightness()) canvas else surface, Color.White, RAISED_LIGHT)
    }
    val tones = listOf(canvas, surface, lift)
    val sunk = if (darkTones) sunkAtNight(canvas, surface, tones) else null
    val track = sunk ?: apart(surface, ink, tones)
    // What is chosen lifts above its track: at night, a derived raised tone below the track swaps with it.
    val (sunken, raised) =
        if (darkTones && look.raised == null && track.lightness() > lift.lightness()) lift to track else track to lift
    // Second lines, hints and glyphs lie on all four tones, and must read on each of them.
    val grounds = listOf(canvas, surface, raised, sunken)
    val inkMuted = look.inkMuted?.let(::Color)
        ?.takeIf { muted -> grounds.all { contrast(muted, it) >= MUTED_CONTRAST } }
        ?: readable(ink, grounds, MUTED_SHARE, MUTED_CONTRAST)
    return (if (darkTones) DarkBase else LightBase).copy(
        canvas = canvas,
        surface = surface,
        raised = raised,
        sunken = sunken,
        ink = ink,
        inkMuted = inkMuted,
        inkFaint = readable(inkMuted, grounds, FAINT_SHARE, FAINT_CONTRAST),
        toast = if (darkTones) lerp(raised, ink, TOAST_SHARE) else lerp(ink, canvas, TOAST_SHARE),
        onToast = if (darkTones) ink else canvas,
    )
}

/**
 * At night fields and choice tracks sink toward black, as in the app's own dark; on a black page that leaves them
 * between the page and the surface.
 */
private fun sunkAtNight(canvas: Color, surface: Color, tones: List<Color>): Color? =
    listOf(if (canvas.lightness() < surface.lightness()) canvas else surface, surface)
        .map { apart(it, Color.Black, tones) }
        .firstOrNull { it.standsApartFrom(tones) }

/**
 * Malu shows no color of its own: the accent, a toast's action and the editor's tags and placeholders take the ink. The
 * editor marks tags by weight and placeholders by a soft tone beneath them.
 */
private fun Palette.monochrome(): Palette = copy(
    accent = ink,
    onAccent = canvas,
    accentSoft = apart(surface, ink, listOf(canvas, surface, raised, sunken), from = 2),
    onAccentSoft = ink,
    toastAction = onToast,
    codeTag = ink,
    codePlaceholder = ink,
)

private fun apart(start: Color, toward: Color, others: List<Color>, from: Int = 1): Color {
    fun tone(steps: Int) = if (steps == 0) start else lerp(start, toward, STEP * steps)
    var steps = from
    while (steps < MOST_STEPS && !tone(steps).standsApartFrom(others)) steps++
    return tone(steps)
}

private fun Color.standsApartFrom(others: List<Color>): Boolean = others.all { abs(it.lightness() - lightness()) >= APART }

/** [from] moved toward the first of [grounds] as far as it still reads on all of them, or [from] itself. */
private fun readable(from: Color, grounds: List<Color>, share: Float, contrast: Float): Color =
    (SHARES downTo 1).map { lerp(from, grounds.first(), share * it / SHARES) }
        .firstOrNull { tone -> grounds.all { contrast(tone, it) >= contrast } } ?: from

/** Perceived lightness from 0 to 1: Oklab's L, which Compose keeps in the red component. */
private fun Color.lightness(): Float = convert(ColorSpaces.Oklab).red

private fun contrast(a: Color, b: Color): Float {
    val light = max(a.luminance(), b.luminance())
    val dark = min(a.luminance(), b.luminance())
    return (light + 0.05f) / (dark + 0.05f)
}

fun settingsShapes(radius: Float?): Shapes {
    val card = radius?.takeIf { it.isFinite() }?.coerceIn(0f, MOST_RADIUS) ?: return MaluShapes
    fun corner(value: Float) = RoundedCornerShape(Radius.fromLook(value.coerceAtLeast(0f)))
    return Shapes(
        extraSmall = corner(max(4f, card - 14f)),
        small = corner(card - 10f),
        medium = corner(card - 4f),
        large = corner(card),
        extraLarge = corner(card + 6f),
    )
}

internal fun fieldShape(shapes: Shapes): Shape = if (shapes == MaluShapes) FieldShape else shapes.medium

// An ink with less contrast than this on its page cannot be read there.
private const val INK_CONTRAST = 3f
private const val STEP = 0.05f
// The least difference in lightness that still shows between two tones laid on each other.
private const val APART = 0.025f
private const val MOST_STEPS = 6
private const val RAISED_LIGHT = 0.6f
private const val MUTED_SHARE = 0.3f
private const val MUTED_CONTRAST = 4.5f
private const val FAINT_SHARE = 0.3f
private const val FAINT_CONTRAST = 3f
private const val SHARES = 6
private const val TOAST_SHARE = 0.12f
// Rounder than this, a tall card would turn into a capsule.
private const val MOST_RADIUS = 48f
