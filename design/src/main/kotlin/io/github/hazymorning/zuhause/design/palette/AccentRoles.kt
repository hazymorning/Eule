package io.github.hazymorning.zuhause.design.palette

/** The roles of the accent (foundations 9.6.5), as 8-bit ARGB, the same in every palette of a theme. */
internal data class AccentRoles(
    val lit: Int,
    val litFill: Int,
    val litPressed: Int,
    val onLit: Int,
    val accentOnLit: Int,
    val action: Int,
    val onAction: Int,
    val holdTrack: Int,
    val holdProgress: Int,
    val holdTrackOnLit: Int,
    val holdProgressOnLit: Int,
    val litDisabled: Int,
    val litFillDisabled: Int,
    val onLitDisabled: Int,
    val accentOnLitDisabled: Int,
)

/**
 * The accent roles of [accent]; the hold progress is solved against [surface] of the palette, and the
 * content roles of a lit surface also against its [coverBand].
 */
internal fun accentRoles(accent: Accent, theme: Theme, surface: Int, coverBand: Int): AccentRoles {
    val context = ToneContext(theme = theme, scale = accent.chromaFactor, hue = accent.hue)
    val lit = litTone.colour(context)
    val litFill = litFillTone.colour(context)
    val litPressed = litPressedTone.colour(context)
    val action =
        if (theme == Theme.Light) {
            actionTone.solved(context, listOf(WHITE), Contrast.text)
        } else {
            actionTone.colour(context)
        }
    val holdTrack = holdTrackTone.colour(context)
    val holdTrackOnLit = holdTrackOnLitTone.colour(context)
    val litDisabled = litDisabledTone.colour(context)
    val litFillDisabled = litFillDisabledTone.colour(context)
    val disabledContent = listOf(litDisabled, litFillDisabled, coverBand)
    return AccentRoles(
        lit = lit,
        litFill = litFill,
        litPressed = litPressed,
        onLit = onLitTone.colour(context),
        accentOnLit = accentOnLitTone.solved(context, listOf(lit, litFill, litPressed, coverBand), Contrast.nonText),
        action = action,
        onAction = if (theme == Theme.Light) WHITE else onActionTone.solved(context, listOf(action), Contrast.text),
        holdTrack = holdTrack,
        holdProgress = holdProgressTone.solved(context, listOf(surface, holdTrack), Contrast.nonText),
        holdTrackOnLit = holdTrackOnLit,
        holdProgressOnLit = holdProgressOnLitTone.solved(context, listOf(lit, holdTrackOnLit), Contrast.nonText),
        litDisabled = litDisabled,
        litFillDisabled = litFillDisabled,
        onLitDisabled = onLitDisabledTone.solved(context, disabledContent, Contrast.text),
        accentOnLitDisabled =
        accentOnLitDisabledTone.solved(context, disabledContent, Contrast.nonText),
    )
}

/** The swatch of [accent] in the accent picker, solved against the palette's [surfaceSheet]. */
internal fun accentSwatch(accent: Accent, theme: Theme, surfaceSheet: Int): Int =
    accentSwatchTone.solved(
        context = ToneContext(theme = theme, scale = accent.chromaFactor, hue = accent.hue),
        backgrounds = listOf(surfaceSheet),
        target = Contrast.nonText,
    )

internal const val WHITE = 0xFFFFFFFF.toInt()

// The table of foundations 9.6.5; chroma is a multiple of the accent's factor, 0 for Graphite.
internal val litTone =
    Tone(
        light = Shade(lightness = 0.965f, chroma = 0.03f, hueShift = 8f),
        dark = Shade(lightness = 0.78f, chroma = 0.06f, hueShift = 8f),
    )
private val litFillTone =
    Tone(
        light = Shade(lightness = 0.88f, chroma = 0.085f, hueShift = 4f),
        dark = Shade(lightness = 0.70f, chroma = 0.09f, hueShift = 4f),
    )
private val litPressedTone =
    Tone(
        light = Shade(lightness = 0.84f, chroma = 0.09f, hueShift = 4f),
        dark = Shade(lightness = 0.74f, chroma = 0.08f, hueShift = 4f),
    )
private val onLitTone =
    Tone(
        light = Shade(lightness = 0.20f, chroma = 0.03f, hueShift = -10f),
        dark = Shade(lightness = 0.19f, chroma = 0.03f, hueShift = -10f),
    )
private val accentOnLitTone =
    Tone(
        light = Shade(lightness = 0.50f, chroma = 0.13f, hueShift = -12f),
        dark = Shade(lightness = 0.48f, chroma = 0.13f, hueShift = -12f),
    )
private val actionTone =
    Tone(
        light = Shade(lightness = 0.52f, chroma = 0.13f, hueShift = -10f),
        dark = Shade(lightness = 0.82f, chroma = 0.12f, hueShift = 2f),
    )
private val onActionTone =
    Tone(
        light = Shade(lightness = 0.20f, chroma = 0.03f),
        dark = Shade(lightness = 0.20f, chroma = 0.03f),
    )
private val holdTrackTone =
    Tone(
        light = Shade(lightness = 0.70f, chroma = 0.06f),
        dark = Shade(lightness = 0.55f, chroma = 0.06f),
    )
private val holdProgressTone =
    Tone(
        light = Shade(lightness = 0.45f, chroma = 0.13f, hueShift = -12f, bound = 0.20f),
        dark = Shade(lightness = 0.85f, chroma = 0.08f, hueShift = -12f, bound = 0.98f),
    )
private val holdTrackOnLitTone =
    Tone(
        light = Shade(lightness = 0.80f, chroma = 0.06f),
        dark = Shade(lightness = 0.60f, chroma = 0.06f),
    )
private val holdProgressOnLitTone =
    Tone(
        light = Shade(lightness = 0.45f, chroma = 0.13f, hueShift = -12f, bound = 0.15f),
        dark = Shade(lightness = 0.35f, chroma = 0.08f, hueShift = -12f, bound = 0.10f),
    )
private val accentSwatchTone =
    Tone(
        light = Shade(lightness = 0.60f, chroma = 0.13f),
        dark = Shade(lightness = 0.78f, chroma = 0.13f, bound = 1f),
    )
internal val litDisabledTone =
    Tone(
        light = Shade(lightness = 0.93f, chroma = 0.012f, hueShift = 8f),
        dark = Shade(lightness = 0.68f, chroma = 0.03f, hueShift = 8f),
    )
private val litFillDisabledTone =
    Tone(
        light = Shade(lightness = 0.85f, chroma = 0.04f, hueShift = 4f),
        dark = Shade(lightness = 0.60f, chroma = 0.04f, hueShift = 4f),
    )
private val onLitDisabledTone =
    Tone(
        light = Shade(lightness = 0.30f, chroma = 0.02f, hueShift = -10f),
        dark = Shade(lightness = 0.15f, chroma = 0.02f, hueShift = -10f),
    )
private val accentOnLitDisabledTone =
    Tone(
        light = Shade(lightness = 0.55f, chroma = 0.08f, hueShift = -12f),
        dark = Shade(lightness = 0.40f, chroma = 0.08f, hueShift = -12f),
    )
