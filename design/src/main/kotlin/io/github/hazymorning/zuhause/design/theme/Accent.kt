package io.github.hazymorning.zuhause.design.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.util.Locale

/**
 * The app's one accent, chosen in Settings: it marks a control that is active, on, chosen or running, and nothing else.
 * It is [Neutral], the primary ink, for a calm look without colour, unless the user takes a colour of their own
 * ([Own]). Either has a shade for each theme and a pressed shade of each.
 */
@Immutable
public sealed interface Accent {
    /** The primary ink, a little lighter while pressed in the light theme and a little darker in the dark one. */
    public data object Neutral : Accent

    /**
     * A colour of the user's own, [seed], such as the colour a cover is about. The symbol on it is white in the light
     * theme, and in the dark theme its own hue, deep, as in Material's tonal colour schemes, never one ink on one colour
     * and the other on the next. In the light theme the accent is the seed itself where white reads on it as text does
     * (4.5:1) and it stands out from every face a control lies on (3:1), else the seed darkened just that far, its hue
     * kept. In the dark theme it is the seed's hue, light and calm as the concept's accents are there, since bright
     * colours flicker on a dark ground, and never more colourful than in the light theme. Pressed, either is a step
     * darker, or a step lighter where it is nearly black.
     */
    public data class Own(public val seed: Color) : Accent

    public companion object {
        /** The accent until one is chosen. */
        public val Default: Accent = Neutral

        /** The colour an own accent starts from until the user picks one: the concept's emerald. */
        public val FirstOwn: Own = Own(Palette.emerald)

        /**
         * The accent [key] names ([Accent.key]): Neutral, or a colour as a hex code. The five accents there were before
         * own colours stand for their colours; anything else, or nothing, for the default.
         */
        public fun fromKey(key: String?): Accent =
            when (key) {
                null -> Default
                NEUTRAL -> Neutral
                else -> formerAccents[key]?.let(::Own) ?: colourOfHex(key)?.let(::Own) ?: Default
            }
    }
}

/** The name this accent is kept under: Neutral, or its colour as a hex code, such as `#3A7D5C`. */
public val Accent.key: String
    get() =
        when (this) {
            Accent.Neutral -> NEUTRAL
            is Accent.Own -> seed.hex
        }

/** The colour as a hex code of its red, green and blue, such as `#3A7D5C`. */
public val Color.hex: String
    get() = String.format(Locale.ROOT, "#%06X", toArgb() and RGB)

/** The opaque colour a hex code of six digits names, `#3A7D5C`, also without its hash and in any case; else null. */
public fun colourOfHex(text: String): Color? {
    val digits = text.trim().removePrefix("#")
    if (digits.length != HEX_DIGITS || digits.any { Character.digit(it, HEX) < 0 }) return null
    return Color(digits.toLong(HEX) or OPAQUE)
}

/**
 * An accent's shades: in the light theme, pressed there, the symbol on it and the face of a card that is on, the accent
 * dimmed; then the same in the dark theme.
 */
internal class AccentShades(
    val light: Color,
    val lightPressed: Color,
    val onLight: Color,
    val lightFace: Color,
    val dark: Color,
    val darkPressed: Color,
    val onDark: Color,
    val darkFace: Color,
)

/** This accent's shades, as [Accent.Neutral] and [Accent.Own] say. */
internal fun Accent.shades(): AccentShades =
    when (this) {
        Accent.Neutral -> neutralShades
        is Accent.Own -> ownShades(seed)
    }

// The primary ink has no hue to dim: a card that is on takes the face that is on, white in the light theme and lit up
// in the dark one.
private val neutralShades =
    AccentShades(
        light = Palette.neutral,
        lightPressed = Palette.neutralPressed,
        onLight = Palette.onAccentLight,
        lightFace = Palette.surfaceOnLight,
        dark = Palette.neutralDark,
        darkPressed = Palette.neutralDarkPressed,
        onDark = Palette.onAccentDark,
        darkFace = Palette.surfaceOnDark,
    )

private fun ownShades(seed: Color): AccentShades {
    val own = seed.toOklch()
    val light = if (servesLight(seed)) seed else darkenedToServe(own)
    val lit = light.toOklch()
    // Calm in the dark theme: a little colour at most, and no more than the light theme's shade has.
    val chroma = minOf(own.chroma, DARK_CHROMA, lit.chroma)
    val dark = oklch(DARK_LIGHTNESS, chroma, own.hue)
    // A card that is on: the accent dimmed to a face, pale in the light theme and deep in the dark one, with as little
    // of its colour as still tells it at a glance.
    val faceChroma = minOf(own.chroma * FACE_SHARE, FACE_CHROMA)
    return AccentShades(
        light = light,
        lightPressed = oklch(pressed(lit.lightness), lit.chroma, lit.hue),
        onLight = Palette.onAccentLight,
        lightFace = oklch(FACE_LIGHTNESS, faceChroma, own.hue),
        dark = dark,
        darkPressed = oklch(pressed(DARK_LIGHTNESS), chroma, own.hue),
        onDark = oklch(DEEP_LIGHTNESS, chroma, own.hue),
        darkFace = oklch(DARK_FACE_LIGHTNESS, faceChroma, own.hue),
    )
}

// Whether [colour] serves as the light theme's accent: white, the symbol on it, reads on it as text does, and it stands
// out from every face of the light theme that a control in the accent lies on.
private fun servesLight(colour: Color): Boolean =
    contrast(Palette.onAccentLight, colour) >= TEXT_CONTRAST &&
        lightGrounds.all { contrast(colour, it) >= LEAST_CONTRAST }

// The lightest shade of [colour]'s hue and chroma, as far as sRGB holds it, that serves as the light theme's accent.
private fun darkenedToServe(colour: Oklch): Color {
    var low = 0.0
    var high = colour.lightness
    repeat(SEARCH_STEPS) {
        val middle = (low + high) / 2
        if (servesLight(oklch(middle, colour.chroma, colour.hue))) low = middle else high = middle
    }
    return oklch(low, colour.chroma, colour.hue)
}

private fun pressed(lightness: Double): Double =
    if (lightness < LIGHTER_PRESSED_BELOW) lightness + PRESSED_STEP else lightness - PRESSED_STEP

// The faces of the light theme a control in the accent lies on, the darkest of them the control's own.
private val lightGrounds =
    listOf(
        Palette.surfaceOnLight,
        Palette.bgLight,
        Palette.surfaceOffLight,
        Palette.trackLight,
        Palette.controlLight,
    )

// The accents there were before own colours, by the names they were kept under.
private val formerAccents =
    mapOf(
        "Emerald" to Palette.emerald,
        "Sapphire" to Palette.sapphire,
        "Copper" to Palette.copper,
        "Plum" to Palette.plum,
    )

private const val NEUTRAL = "Neutral"

// WCAG's least contrast for text, which the symbol on the accent keeps, as a count on it is text, and for a control
// against what lies around it.
private const val TEXT_CONTRAST = 4.5
private const val LEAST_CONTRAST = 3.0

// The lightness and most chroma of an own accent in the dark theme, as the concept's accents have there, and how much
// darker a pressed shade is, or lighter where the shade is nearly black.
private const val DARK_LIGHTNESS = 0.785
private const val DARK_CHROMA = 0.095

// The lightness of the symbol on an own accent in the dark theme: Material's tone 20, which its tonal colour schemes
// set under an accent of tone 80; under ours, about tone 75, it keeps 6.5:1 and more.
private const val DEEP_LIGHTNESS = 0.31
private const val PRESSED_STEP = 0.06
private const val LIGHTER_PRESSED_BELOW = 0.3

// The face of a card that is on: as light as the light theme's faces, a little above the dark theme's face that is on,
// and with at most this share of the accent's chroma, and no more than this.
private const val FACE_LIGHTNESS = 0.95
private const val DARK_FACE_LIGHTNESS = 0.33
private const val FACE_SHARE = 0.35
private const val FACE_CHROMA = 0.05

private const val SEARCH_STEPS = 24
private const val HEX = 16
private const val HEX_DIGITS = 6
private const val RGB = 0xFFFFFF
private const val OPAQUE = 0xFF000000L
