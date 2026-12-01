package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.palette.Accent
import io.github.hazymorning.zuhause.design.palette.Palette
import io.github.hazymorning.zuhause.design.palette.Theme
import io.github.hazymorning.zuhause.design.palette.accentSwatch
import io.github.hazymorning.zuhause.design.palette.over

// The pairs of foundations 9.1 to 9.4, as relaxed there, by group. A pair is named role to
// background and coloured foreground to background.

internal fun Palette.backdropPairs(): List<RolePair> {
    val surfaces = surfaces()
    val texts = surfaces + listOf(ROOM_FACE_START to roomFaceStart, ROOM_FACE_END to roomFaceEnd)
    val outlined = surfaces.filter { it.first in outlineBackgrounds }
    val onHandle = Color(over(layer = handle, background = surface.toArgb()))
    return texts.map { (name, it) -> text("onSurface" to name, onSurface to it) } +
        texts.map { (name, it) -> text("onSurfaceMuted" to name, onSurfaceMuted to it) } +
        outlined.map { (name, it) -> mark("outline" to name, outline to it) } +
        listOf(
            separation(SURFACE to BACKDROP_TOP, surface to backdropTop, SEPARATION),
            separation(SURFACE to BACKDROP_BOTTOM, surface to backdropBottom, SEPARATION),
            separation(SURFACE_PRESSED to SURFACE, surfacePressed to surface, PRESSED),
            separation(SURFACE_PRESSED to LIT_ROLE, surfacePressed to lit, PRESSED_FROM_LIT),
            separation(SURFACE_FIELD to SURFACE_SHEET, surfaceField to surfaceSheet, PRESSED),
            separation("coverBand" to LIT_ROLE, coverBand to lit, SEPARATION),
            mark("onSurface" to "handle on surface", onSurface to onHandle),
        )
}

internal fun Palette.accentPairs(theme: Theme): List<RolePair> {
    val lits = listOf(LIT_ROLE to lit, LIT_FILL to litFill, LIT_PRESSED to litPressed, COVER_BAND to coverBand)
    val selected = surfaces().filter { it.first in selectionBackgrounds }
    val onLitHandle = Color(over(layer = handle, background = lit.toArgb()))
    return lits.map { (name, it) -> text("onLit" to name, onLit to it) } +
        lits.map { (name, it) -> mark("accentOnLit" to name, accentOnLit to it) } +
        selected.map { (name, it) -> mark("selection" to name, selection to it) } +
        listOfNotNull(
            separation(LIT_ROLE to SURFACE, lit to surface, if (theme == Theme.Dark) NON_TEXT else LIT),
            separation(LIT_ROLE to SURFACE_FIELD, lit to surfaceField, LIT).takeIf { theme == Theme.Light },
            separation(LIT_FILL to LIT_ROLE, litFill to lit, LIT),
            separation(LIT_PRESSED to LIT_FILL, litPressed to litFill, PRESSED),
            mark("onLit" to "handle on lit", onLit to onLitHandle),
            text("onAction" to ACTION, onAction to action),
            separation(ACTION to SURFACE_SHEET, action to surfaceSheet, NON_TEXT),
            separation(ACTION to BACKDROP_TOP, action to backdropTop, NON_TEXT),
            separation("holdTrack" to SURFACE, holdTrack to surface, TRACK),
            mark("holdProgress" to SURFACE, holdProgress to surface),
            mark("holdProgress" to "holdTrack", holdProgress to holdTrack),
            separation("holdTrackOnLit" to LIT_ROLE, holdTrackOnLit to lit, TRACK),
            mark("holdProgressOnLit" to LIT_ROLE, holdProgressOnLit to lit),
            mark("holdProgressOnLit" to "holdTrackOnLit", holdProgressOnLit to holdTrackOnLit),
        ) +
        Accent.entries.map { mark("accentSwatch($it)" to SURFACE_SHEET, accentSwatch(it) to surfaceSheet) }
}

internal fun Palette.disabledPairs(theme: Theme): List<RolePair> {
    val lits = listOf(LIT_DISABLED to litDisabled, "litFillDisabled" to litFillDisabled, COVER_BAND to coverBand)
    val fromSurface = if (theme == Theme.Dark) NON_TEXT else SEPARATION
    return lits.map { (name, it) -> text("onLitDisabled" to name, onLitDisabled to it) } +
        lits.map { (name, it) -> mark("accentOnLitDisabled" to name, accentOnLitDisabled to it) } +
        listOf(
            separation(LIT_DISABLED to "surfaceDisabled", litDisabled to surfaceDisabled, fromSurface),
            separation("litFillDisabled" to LIT_DISABLED, litFillDisabled to litDisabled, SEPARATION),
        )
}

internal fun Palette.warningPairs(theme: Theme): List<RolePair> {
    val lits =
        listOf(LIT_ROLE to lit, LIT_FILL to litFill, LIT_PRESSED to litPressed, LIT_DISABLED to litDisabled) +
            (COVER_BAND to coverBand)
    val unlit = surfaces() + listOf(ROOM_FACE_START to roomFaceStart, ROOM_FACE_END to roomFaceEnd)
    val warningScrim = Scrims.roomCardImageWarning
    val underScrim = Color(over(layer = warningScrim.colour.copy(alpha = warningScrim.alpha), background = WHITE))
    return unlit.map { (name, it) -> text("warning" to name, warning to it) } +
        lits.map { (name, it) -> text("warningOnLit" to name, warningOnLit to it) } +
        listOfNotNull(
            text("warningOnImage" to "roomCardImageWarning over white", warningOnImage to underScrim),
            text("onWarningSurface" to WARNING_SURFACE, onWarningSurface to warningSurface),
            separation(WARNING_SURFACE to SURFACE, warningSurface to surface, NON_TEXT),
            separation(WARNING_SURFACE to LIT_ROLE, warningSurface to lit, NON_TEXT).takeIf { theme == Theme.Light },
        )
}

// The unlit surfaces and the wash, which text and the warning colour hold on.
private fun Palette.surfaces(): List<Pair<String, Color>> =
    listOf(
        SURFACE to surface,
        SURFACE_PRESSED to surfacePressed,
        SURFACE_SHEET to surfaceSheet,
        SURFACE_FIELD to surfaceField,
        "surfaceDisabled" to surfaceDisabled,
        BACKDROP_TOP to backdropTop,
        BACKDROP_BOTTOM to backdropBottom,
    )

private fun text(names: Pair<String, String>, colours: Pair<Color, Color>) =
    RolePair(names = names, colours = colours, minimum = TEXT, kind = RolePair.Kind.Text)

private fun mark(names: Pair<String, String>, colours: Pair<Color, Color>) =
    RolePair(names = names, colours = colours, minimum = NON_TEXT, kind = RolePair.Kind.NonText)

private fun separation(names: Pair<String, String>, colours: Pair<Color, Color>, minimum: Double) =
    RolePair(names = names, colours = colours, minimum = minimum, kind = RolePair.Kind.Separation)

private const val SURFACE = "surface"
private const val SURFACE_PRESSED = "surfacePressed"
private const val SURFACE_SHEET = "surfaceSheet"
private const val BACKDROP_TOP = "backdropTop"
private const val BACKDROP_BOTTOM = "backdropBottom"
private const val ROOM_FACE_START = "roomFaceStart"
private const val ROOM_FACE_END = "roomFaceEnd"
private const val LIT_ROLE = "lit"
private const val LIT_DISABLED = "litDisabled"
private const val SURFACE_FIELD = "surfaceField"
private const val LIT_FILL = "litFill"
private const val LIT_PRESSED = "litPressed"
private const val WARNING_SURFACE = "warningSurface"
private const val ACTION = "action"
private const val COVER_BAND = "coverBand"
private const val WHITE = 0xFFFFFFFF.toInt()

private val outlineBackgrounds = setOf(SURFACE, SURFACE_SHEET, SURFACE_FIELD, BACKDROP_TOP, BACKDROP_BOTTOM)
private val selectionBackgrounds = setOf(SURFACE_SHEET, SURFACE_FIELD, SURFACE, BACKDROP_TOP)

internal const val TEXT = 4.5
internal const val NON_TEXT = 3.0
private const val SEPARATION = 1.15
private const val PRESSED = 1.1
private const val LIT = 1.25
private const val TRACK = 1.5

// A pressed unlit card never reads as lit (foundations 9.1).
private const val PRESSED_FROM_LIT = 1.5
