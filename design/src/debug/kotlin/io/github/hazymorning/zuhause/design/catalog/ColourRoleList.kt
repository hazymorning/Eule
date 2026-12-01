package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.palette.Palette
import java.util.Locale

private const val COLUMNS = 2

@Composable
internal fun ColourRoleList() {
    val palette = AppTheme.palette
    listOf(
        "Backdrop roles" to palette.backdropRoles,
        "Accent roles" to palette.accentRoles,
        "Disabled roles" to palette.disabledRoles,
        "Warning roles" to palette.warningRoles,
        fixedColours,
    ).forEach { (group, roles) ->
        Note(group)
        SwatchGrid(roles)
    }
}

private val Palette.backdropRoles: List<Pair<String, Color>>
    get() =
        listOf(
            "backdropTop" to backdropTop,
            "backdropBottom" to backdropBottom,
            "roomFaceStart" to roomFaceStart,
            "roomFaceEnd" to roomFaceEnd,
            "surface" to surface,
            "surfacePressed" to surfacePressed,
            "surfaceSheet" to surfaceSheet,
            "surfaceField" to surfaceField,
            "surfaceDisabled" to surfaceDisabled,
            "onSurface" to onSurface,
            "onSurfaceMuted" to onSurfaceMuted,
            "hairline" to hairline,
            "outline" to outline,
            "coverBand" to coverBand,
            "handle" to handle,
        )

private val Palette.accentRoles: List<Pair<String, Color>>
    get() =
        listOf(
            "lit" to lit,
            "litFill" to litFill,
            "litPressed" to litPressed,
            "onLit" to onLit,
            "accentOnLit" to accentOnLit,
            "action" to action,
            "onAction" to onAction,
            "selection" to selection,
            "holdTrack" to holdTrack,
            "holdProgress" to holdProgress,
            "holdTrackOnLit" to holdTrackOnLit,
            "holdProgressOnLit" to holdProgressOnLit,
        )

private val Palette.disabledRoles: List<Pair<String, Color>>
    get() =
        listOf(
            "litDisabled" to litDisabled,
            "litFillDisabled" to litFillDisabled,
            "onLitDisabled" to onLitDisabled,
            "accentOnLitDisabled" to accentOnLitDisabled,
        )

private val Palette.warningRoles: List<Pair<String, Color>>
    get() =
        listOf(
            "warning" to warning,
            "warningOnLit" to warningOnLit,
            "warningSurface" to warningSurface,
            "onWarningSurface" to onWarningSurface,
            "warningOnImage" to warningOnImage,
        )

private val fixedColours =
    "FixedColours" to
        listOf(
            "onImage" to FixedColours.onImage,
            "onImageMuted" to FixedColours.onImageMuted,
            "imageControl" to FixedColours.imageControl,
            "whiteCandle" to FixedColours.whiteCandle,
            "whiteWarm" to FixedColours.whiteWarm,
            "whiteSoft" to FixedColours.whiteSoft,
            "whiteNeutral" to FixedColours.whiteNeutral,
            "whiteDaylight" to FixedColours.whiteDaylight,
            "colourRed" to FixedColours.colourRed,
            "colourYellow" to FixedColours.colourYellow,
            "colourGreen" to FixedColours.colourGreen,
            "colourBlue" to FixedColours.colourBlue,
            "colourViolet" to FixedColours.colourViolet,
            "swatchEdge" to FixedColours.swatchEdge,
        )

@Composable
private fun SwatchGrid(swatches: List<Pair<String, Color>>) {
    swatches.chunked(COLUMNS).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            row.forEach { (name, colour) -> Swatch(name, colour, Modifier.weight(1f)) }
            repeat(COLUMNS - row.size) { Box(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Swatch(name: String, colour: Color, modifier: Modifier = Modifier) {
    val outline = AppTheme.palette.onSurface
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(Spacing.s10)
                .drawBehind { drawRect(colour) }
                .border(Strokes.hairline, outline),
        )
        Column {
            Note(name, maxLines = 1)
            Note(String.format(Locale.ROOT, "#%08X", colour.toArgb()))
        }
    }
}
