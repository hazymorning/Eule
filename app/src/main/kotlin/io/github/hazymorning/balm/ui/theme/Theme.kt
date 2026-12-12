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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hazymorning.balm.data.DashboardLook
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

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

// Quiet neutrals with one calm blue: light surfaces stand out by tone and a soft shadow, dark ones by tone alone.
internal val Light = Palette(
    canvas = Color(0xFFFFFFFF),
    surface = Color(0xFFF0F3F8),
    raised = Color(0xFFFFFFFF),
    sunken = Color(0xFFE6EAF0),
    ink = Color(0xFF1F1F1F),
    inkMuted = Color(0xFF444746),
    inkFaint = Color(0xFF747775),
    accent = Color(0xFF0B57D0),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0xFFD3E3FD),
    onAccentSoft = Color(0xFF041E49),
    danger = Color(0xFFB3261E),
    dangerSoft = Color(0xFFF9DEDC),
    onDangerSoft = Color(0xFF410E0B),
    warning = Color(0xFF8C5000),
    toast = Color(0xFF2F3033),
    onToast = Color(0xFFF2F2F2),
    toastAction = Color(0xFFA8C7FA),
    codeTag = Color(0xFF0B57D0),
    codeAttribute = Color(0xFF8C5000),
    codeString = Color(0xFF146C2E),
    codeNumber = Color(0xFFB3261E),
    codeComment = Color(0xFF747775),
    codePlaceholder = Color(0xFF7438B8),
    codePunctuation = Color(0xFF444746),
    cardElevation = 1.dp,
    isDark = false,
)

internal val Dark = Palette(
    canvas = Color(0xFF131314),
    surface = Color(0xFF1F2023),
    raised = Color(0xFF2A2B2F),
    sunken = Color(0xFF0E0E0F),
    ink = Color(0xFFE3E3E3),
    inkMuted = Color(0xFFC4C7C5),
    inkFaint = Color(0xFF8E918F),
    accent = Color(0xFFA8C7FA),
    onAccent = Color(0xFF062E6F),
    accentSoft = Color(0xFF0F3A63),
    onAccentSoft = Color(0xFFD3E3FD),
    danger = Color(0xFFF2B8B5),
    dangerSoft = Color(0xFF5C1D1A),
    onDangerSoft = Color(0xFFF9DEDC),
    warning = Color(0xFFFFB870),
    toast = Color(0xFF3A3B3F),
    onToast = Color(0xFFE3E3E3),
    toastAction = Color(0xFFA8C7FA),
    codeTag = Color(0xFFA8C7FA),
    codeAttribute = Color(0xFFFFB870),
    codeString = Color(0xFF7ED492),
    codeNumber = Color(0xFFF2B8B5),
    codeComment = Color(0xFF8E918F),
    codePlaceholder = Color(0xFFD7BAFF),
    codePunctuation = Color(0xFFC4C7C5),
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

internal val BalmShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

// A text field's corners in the app's own design.
internal val FieldShape = RoundedCornerShape(18.dp)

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

/** The corners of a text field: the app's own, or on the screens above the dashboard those its look gives. */
val LocalFieldShape = staticCompositionLocalOf<Shape> { FieldShape }

object BalmTheme {
    val palette: Palette @Composable get() = LocalPalette.current
    val fieldShape: Shape @Composable get() = LocalFieldShape.current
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

/**
 * The screens above the dashboard, such as the settings: in the dashboard's [look] where its page declares one, with
 * corners like its cards, and monochrome either way.
 */
@Composable
fun SettingsTheme(look: DashboardLook?, content: @Composable () -> Unit) {
    val palette = rememberSettingsPalette(look)
    val scheme = remember(palette) { palette.scheme() }
    val shapes = remember(look?.radius) { settingsShapes(look?.radius) }
    CompositionLocalProvider(LocalPalette provides palette, LocalFieldShape provides fieldShape(shapes)) {
        MaterialTheme(colorScheme = scheme, typography = BalmTypography, shapes = shapes, content = content)
    }
}

/** The palette of the screens above the dashboard in the app's light or dark of the moment. */
@Composable
fun rememberSettingsPalette(look: DashboardLook?): Palette {
    val dark = isSystemInDarkTheme()
    return remember(look, dark) { settingsPalette(look, dark) }
}

/**
 * The palette of the screens above the dashboard in the app's light or [dark]: from [look] where it says enough and
 * was taken in the same light or dark, the app's own otherwise; in both, the ink takes the place of the blue.
 */
fun settingsPalette(look: DashboardLook?, dark: Boolean): Palette {
    val declared = look?.takeIf { it.dark == dark }?.let(::paletteOf)
    return (declared ?: if (dark) Dark else Light).monochrome()
}

/**
 * The look's own colors, where its ink can be read on its page. What it leaves out comes from them a calm step at a
 * time, and so does a tone that would look like one it lies on or holds. Danger, warning and the editor's colors stay
 * the app's, for light or dark tones as the look's are, and so does the rule that only light surfaces cast a shadow.
 */
private fun paletteOf(look: DashboardLook): Palette? {
    val canvas = Color(look.page ?: return null)
    val ink = Color(look.ink ?: return null)
    // An ink that hardly stands out from its page, such as a dark design's page under the light design's ink, would
    // leave the settings unreadable, and with them the way to mend the stylesheet; the app's own colors stay instead.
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
    // By day, and at night where nothing below stands apart, a calm step from the surface toward the ink.
    val track = sunk ?: apart(surface, ink, tones)
    // What is chosen lifts above its track. At night, where the track ends above a raised tone the look leaves out, as
    // when the page and its cards are black and nothing lies below them, the two trade places.
    val (sunken, raised) =
        if (darkTones && look.raised == null && track.lightness() > lift.lightness()) lift to track else track to lift
    // A quieter ink that cannot be read on each tone it lies on, the page, its cards and what lifts or sinks among them,
    // comes from the ink, as one the look leaves out.
    val inkMuted = look.inkMuted?.let(::Color)
        ?.takeIf { muted -> listOf(canvas, surface, raised, sunken).all { contrast(muted, it) >= INK_CONTRAST } }
        ?: readable(ink, canvas, MUTED_SHARE, MUTED_CONTRAST)
    return (if (darkTones) Dark else Light).copy(
        canvas = canvas,
        surface = surface,
        raised = raised,
        sunken = sunken,
        ink = ink,
        inkMuted = inkMuted,
        inkFaint = readable(inkMuted, canvas, FAINT_SHARE, FAINT_CONTRAST),
        toast = if (darkTones) lerp(raised, ink, TOAST_SHARE) else lerp(ink, canvas, TOAST_SHARE),
        onToast = if (darkTones) ink else canvas,
    )
}

/**
 * What lies sunk at night, such as a field or the track of a choice: below the page and the surface, toward black, as
 * the app's own dark has it, so that what is chosen lifts above its track; on a page at black already, between the
 * page and the surface. Null where neither stands apart from [tones].
 */
private fun sunkAtNight(canvas: Color, surface: Color, tones: List<Color>): Color? =
    listOf(if (canvas.lightness() < surface.lightness()) canvas else surface, surface)
        .map { apart(it, Color.Black, tones) }
        .firstOrNull { it.standsApartFrom(tones) }

/**
 * No blue: what is on or chosen, and the main action, take the ink, dark on a light page and light on a dark one. So
 * do the editor's tags and keywords, which were blue, and its placeholders, which were purple: the editor sets them
 * apart by a heavier weight and by the soft tone they lie on, while its punctuation keeps the quieter ink. Its other
 * colors stay.
 */
private fun Palette.monochrome(): Palette = copy(
    accent = ink,
    onAccent = canvas,
    accentSoft = apart(surface, ink, listOf(canvas, surface, raised, sunken), from = 2),
    onAccentSoft = ink,
    toastAction = onToast,
    codeTag = ink,
    codePlaceholder = ink,
    codePunctuation = inkMuted,
)

/**
 * The tone [from] calm steps from [start] toward [toward], such as the ink, or further, one step at a time, until it
 * stands apart from each of [others]; never more than a few steps.
 */
private fun apart(start: Color, toward: Color, others: List<Color>, from: Int = 1): Color {
    fun tone(steps: Int) = if (steps == 0) start else lerp(start, toward, STEP * steps)
    var steps = from
    while (steps < MOST_STEPS && !tone(steps).standsApartFrom(others)) steps++
    return tone(steps)
}

private fun Color.standsApartFrom(others: List<Color>): Boolean = others.all { abs(it.lightness() - lightness()) >= APART }

/** [from] taken toward [ground] by at most [share], as far as it stays readable on it, with at least [contrast]. */
private fun readable(from: Color, ground: Color, share: Float, contrast: Float): Color =
    (SHARES downTo 1).map { lerp(from, ground, share * it / SHARES) }.firstOrNull { contrast(it, ground) >= contrast } ?: from

/** How light a color looks, from 0 for black to 1 for white. */
private fun Color.lightness(): Float = convert(ColorSpaces.Oklab).red

private fun contrast(a: Color, b: Color): Float {
    val light = max(a.luminance(), b.luminance())
    val dark = min(a.luminance(), b.luminance())
    return (light + 0.05f) / (dark + 0.05f)
}

/**
 * Corners that follow the dashboard's cards, whose radius is [radius] dp: the cards themselves, what lies in them less
 * round, and dialogs around them rounder; the app's own corners where the dashboard names none.
 */
fun settingsShapes(radius: Float?): Shapes {
    val card = radius?.takeIf { it.isFinite() }?.coerceIn(0f, MOST_RADIUS) ?: return BalmShapes
    fun corner(value: Float) = RoundedCornerShape(value.coerceAtLeast(0f).dp)
    return Shapes(
        extraSmall = corner(max(4f, card - 14f)),
        small = corner(card - 10f),
        medium = corner(card - 4f),
        large = corner(card),
        extraLarge = corner(card + 6f),
    )
}

/** A text field's corners among [shapes]: its own where they are the app's, else those of what lies in a card. */
internal fun fieldShape(shapes: Shapes): Shape = if (shapes == BalmShapes) FieldShape else shapes.medium

// An ink with less contrast than this on its page cannot be read there.
private const val INK_CONTRAST = 3f
// One calm step from a tone toward another, such as the ink, and the least difference in lightness that still shows
// between two tones laid on each other; no tone goes more steps than this.
private const val STEP = 0.05f
private const val APART = 0.025f
private const val MOST_STEPS = 6
// A light look's own raised surface goes this far toward white. A quieter ink of its own goes at most this far from
// the ink toward the page, and the faint ink from the quieter one, tried in as many shares, each keeping this contrast
// on the page. The toast lies this far from the ink, or at night from the raised surface.
private const val RAISED_LIGHT = 0.6f
private const val MUTED_SHARE = 0.3f
private const val MUTED_CONTRAST = 4.5f
private const val FAINT_SHARE = 0.3f
private const val FAINT_CONTRAST = 3f
private const val SHARES = 6
private const val TOAST_SHARE = 0.12f
// Rounder than this, a tall card would turn into a capsule.
private const val MOST_RADIUS = 48f
