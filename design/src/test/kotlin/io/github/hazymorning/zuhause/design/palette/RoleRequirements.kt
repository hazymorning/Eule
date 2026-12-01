package io.github.hazymorning.zuhause.design.palette

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.hypot

/** Every "must meet" of foundations 9.1 to 9.4, as relaxed there, for one palette. */
fun requirements(palette: Palette, theme: Theme, accent: Accent): List<Requirement> {
    val dark = theme == Theme.Dark
    return backdropRequirements(palette) +
        accentRequirements(palette = palette, dark = dark) +
        disabledRequirements(palette = palette, dark = dark) +
        warningRequirements(palette = palette, dark = dark) +
        lightnessRules(palette = palette, dark = dark, accent = accent)
}

private fun backdropRequirements(palette: Palette): List<Requirement> {
    val p = palette
    val texts =
        listOf(p.surface, p.surfacePressed, p.surfaceSheet, p.surfaceField, p.surfaceDisabled) +
            listOf(p.backdropTop, p.backdropBottom, p.roomFaceStart, p.roomFaceEnd)
    val onHandle = Color(over(layer = p.handle, background = p.surface.toArgb()))
    val onLitHandle = Color(over(layer = p.handle, background = p.lit.toArgb()))
    val inks = listOf("onSurface" to p.onSurface, "onSurfaceMuted" to p.onSurfaceMuted)
    val outlined = listOf(p.surface, p.surfaceSheet, p.surfaceField, p.backdropTop, p.backdropBottom)
    return texts.flatMap { background -> inks.map { (name, ink) -> pair(name, ink to background, TEXT) } } +
        outlined.map { background -> pair("outline", p.outline to background, NON_TEXT) } +
        listOf(
            pair("surface from backdropTop", p.surface to p.backdropTop, SEPARATION),
            pair("surface from backdropBottom", p.surface to p.backdropBottom, SEPARATION),
            pair("surfacePressed from surface", p.surfacePressed to p.surface, PRESSED),
            pair("surfacePressed from lit", p.surfacePressed to p.lit, PRESSED_FROM_LIT),
            pair("surfaceField from surfaceSheet", p.surfaceField to p.surfaceSheet, PRESSED),
            pair("coverBand from lit", p.coverBand to p.lit, SEPARATION),
            pair("onSurface on the handle", p.onSurface to onHandle, NON_TEXT),
            pair("onLit on the handle", p.onLit to onLitHandle, NON_TEXT),
        )
}

private fun accentRequirements(palette: Palette, dark: Boolean): List<Requirement> {
    val p = palette
    val lits = listOf(p.lit, p.litFill, p.litPressed, p.coverBand)
    val selected = listOf(p.surfaceSheet, p.surfaceField, p.surface, p.backdropTop)
    return lits.map { background -> pair("onLit", p.onLit to background, TEXT) } +
        lits.map { background -> pair("accentOnLit", p.accentOnLit to background, NON_TEXT) } +
        selected.map { background -> pair("selection", p.selection to background, NON_TEXT) } +
        Accent.entries.map { accent ->
            pair("accentSwatch($accent)", p.accentSwatch(accent) to p.surfaceSheet, NON_TEXT)
        } +
        listOfNotNull(
            pair("lit from surface", p.lit to p.surface, if (dark) NON_TEXT else LIT),
            pair("lit from surfaceField", p.lit to p.surfaceField, LIT).takeUnless { dark },
            pair("litFill from lit", p.litFill to p.lit, LIT),
            pair("litPressed from litFill", p.litPressed to p.litFill, PRESSED),
            pair("onAction on action", p.onAction to p.action, TEXT),
            pair("action on surfaceSheet", p.action to p.surfaceSheet, NON_TEXT),
            pair("action on backdropTop", p.action to p.backdropTop, NON_TEXT),
            pair("holdTrack from surface", p.holdTrack to p.surface, TRACK),
            pair("holdProgress on surface", p.holdProgress to p.surface, NON_TEXT),
            pair("holdProgress on holdTrack", p.holdProgress to p.holdTrack, NON_TEXT),
            pair("holdTrackOnLit from lit", p.holdTrackOnLit to p.lit, TRACK),
            pair("holdProgressOnLit on lit", p.holdProgressOnLit to p.lit, NON_TEXT),
            pair("holdProgressOnLit on its track", p.holdProgressOnLit to p.holdTrackOnLit, NON_TEXT),
        )
}

private fun disabledRequirements(palette: Palette, dark: Boolean): List<Requirement> {
    val p = palette
    val lits = listOf(p.litDisabled, p.litFillDisabled, p.coverBand)
    val fromSurface = if (dark) NON_TEXT else SEPARATION
    return lits.map { background -> pair("onLitDisabled", p.onLitDisabled to background, TEXT) } +
        lits.map { background -> pair("accentOnLitDisabled", p.accentOnLitDisabled to background, NON_TEXT) } +
        listOf(
            pair("litDisabled from surfaceDisabled", p.litDisabled to p.surfaceDisabled, fromSurface),
            pair("litFillDisabled from litDisabled", p.litFillDisabled to p.litDisabled, SEPARATION),
        )
}

private fun warningRequirements(palette: Palette, dark: Boolean): List<Requirement> {
    val p = palette
    val unlit =
        listOf(p.surface, p.surfacePressed, p.surfaceSheet, p.surfaceField, p.surfaceDisabled) +
            listOf(p.backdropTop, p.backdropBottom, p.roomFaceStart, p.roomFaceEnd)
    val lits = listOf(p.lit, p.litFill, p.litPressed, p.litDisabled, p.coverBand)
    return unlit.map { background -> pair("warning", p.warning to background, TEXT) } +
        lits.map { background -> pair("warningOnLit", p.warningOnLit to background, TEXT) } +
        listOfNotNull(
            pair("warningSurface from surface", p.warningSurface to p.surface, NON_TEXT),
            pair("warningSurface from lit", p.warningSurface to p.lit, NON_TEXT).takeUnless { dark },
            pair("onWarningSurface", p.onWarningSurface to p.warningSurface, TEXT),
        )
}

// The lightness and chroma rules of foundations 9.1 and 9.3.
private fun lightnessRules(palette: Palette, dark: Boolean, accent: Accent): List<Requirement> {
    val p = palette
    val litDisabledBetween = lightness(p.litDisabled) in lightness(p.surface)..lightness(p.lit)
    val theme = if (dark) Theme.Dark else Theme.Light
    val context = ToneContext(theme = theme, scale = accent.chromaFactor, hue = accent.hue)
    val requestedHalf = litDisabledTone.requested(context).chroma <= litTone.requested(context).chroma / 2
    val chromaRules =
        if (accent.chromaFactor == 1f) {
            listOf(
                "accentOnLitDisabled at least $ICON_CHROMA_ABOVE_MUTED more chroma than onSurfaceMuted" to
                    (chroma(p.accentOnLitDisabled) >= chroma(p.onSurfaceMuted) + ICON_CHROMA_ABOVE_MUTED),
            )
        } else {
            emptyList()
        }
    val themeRules =
        if (dark) {
            listOf(
                "surfaceDisabled no lighter than surface" to (lightness(p.surfaceDisabled) <= lightness(p.surface)),
                "litDisabled between surface and lit" to litDisabledBetween,
            )
        } else {
            listOf(
                "surfaceDisabled between surface and backdropBottom" to
                    (lightness(p.surfaceDisabled) in lightness(p.surface)..lightness(p.backdropBottom)),
                "litDisabled between surface and lit" to litDisabledBetween,
                "litDisabled requests at most half the chroma of lit" to requestedHalf,
                "litDisabled no more chroma than lit" to
                    (chroma(p.litDisabled) <= chroma(p.lit) + Contrast.chromaRounding),
            )
        }
    return (themeRules + chromaRules).map { (name, holds) -> Requirement(description = name, holds = holds) }
}

private fun lightness(colour: Color): Double = oklabOf(colour.toArgb())[0]

private fun chroma(colour: Color): Double {
    val lab = oklabOf(colour.toArgb())
    return hypot(x = lab[1], y = lab[2])
}

const val TEXT = 4.5
const val NON_TEXT = 3.0
private const val SEPARATION = 1.15
private const val PRESSED = 1.1
private const val LIT = 1.25
private const val TRACK = 1.5

// A pressed unlit card never reads as lit (foundations 9.1, jury 13).
private const val PRESSED_FROM_LIT = 1.5

// The disabled lit icon is told from an off icon by chroma (foundations 9.3).
private const val ICON_CHROMA_ABOVE_MUTED = 0.025
