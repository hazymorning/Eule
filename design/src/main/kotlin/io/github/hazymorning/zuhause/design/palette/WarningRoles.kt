package io.github.hazymorning.zuhause.design.palette

/** The warning roles (foundations 9.6.5): a fixed hue, never derived from a seed or the accent. */
internal data class WarningRoles(
    val warning: Int,
    val warningOnLit: Int,
    val warningSurface: Int,
    val onWarningSurface: Int,
)

internal fun warningRoles(theme: Theme, backdrop: BackdropRoles, accent: AccentRoles): WarningRoles {
    val context = ToneContext(theme = theme, scale = 1f, hue = WARNING_HUE)
    val light = theme == Theme.Light
    val lits = with(accent) { listOf(lit, litFill, litPressed, litDisabled) } + backdrop.coverBand
    val warningSurface =
        if (light) {
            warningSurfaceTone.solved(context, listOf(WHITE), Contrast.text)
        } else {
            warningSurfaceTone.colour(context)
        }
    return WarningRoles(
        warning = warning(theme = theme, backdrop = backdrop),
        warningOnLit = warningOnLitTone.solved(context, lits, Contrast.text),
        warningSurface = warningSurface,
        onWarningSurface =
        if (light) WHITE else onWarningSurfaceTone.solved(context, listOf(warningSurface), Contrast.text),
    )
}

/** `warning`: text on the nine unlit roles of foundations 9.4. */
internal fun warning(theme: Theme, backdrop: BackdropRoles): Int {
    val unlit =
        with(backdrop) {
            listOf(surface, surfacePressed, surfaceSheet, surfaceField, surfaceDisabled) +
                listOf(backdropTop, backdropBottom, roomFaceStart, roomFaceEnd)
        }
    return warningTone.solved(ToneContext(theme = theme, scale = 1f, hue = WARNING_HUE), unlit, Contrast.text)
}

/** OKLCH L 0.84, C 0.10 at the warning hue, gamut-mapped: error text on a room card image. */
internal const val WARNING_ON_IMAGE = 0xFFFFB5AC.toInt()

private const val WARNING_HUE = 27f

private val warningTone =
    Tone(
        light = Shade(lightness = 0.50f, chroma = 0.17f),
        dark = Shade(lightness = 0.74f, chroma = 0.14f, bound = 1f),
    )
private val warningOnLitTone =
    Tone(
        light = Shade(lightness = 0.50f, chroma = 0.17f),
        dark = Shade(lightness = 0.50f, chroma = 0.17f),
    )
private val warningSurfaceTone =
    Tone(
        light = Shade(lightness = 0.56f, chroma = 0.18f),
        dark = Shade(lightness = 0.64f, chroma = 0.16f),
    )
private val onWarningSurfaceTone =
    Tone(
        light = Shade(lightness = 0.20f, chroma = 0.03f),
        dark = Shade(lightness = 0.20f, chroma = 0.03f),
    )
