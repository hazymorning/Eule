package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.LocalTheme
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.palette.BackdropPlace
import io.github.hazymorning.zuhause.design.palette.Palette
import io.github.hazymorning.zuhause.design.palette.Wash
import io.github.hazymorning.zuhause.design.palette.contrastAgainst
import io.github.hazymorning.zuhause.design.palette.luminance
import io.github.hazymorning.zuhause.design.palette.softRange
import io.github.hazymorning.zuhause.design.palette.washFloor
import java.util.Locale

/** The backdrop roles of the page's palette and, on an image, the soft layer's worst pixel. */
@Composable
internal fun BackdropRoleList() {
    val palette = AppTheme.palette
    PairGroup(title = "Backdrop roles", pairs = palette.backdropPairs())
    ImageRows(palette)
}

/** The accent and disabled roles of the page's palette. */
@Composable
internal fun AccentRoleList() {
    val palette = AppTheme.palette
    PairGroup(title = "Accent roles", pairs = palette.accentPairs(LocalTheme.current))
    PairGroup(title = "Disabled roles", pairs = palette.disabledPairs(LocalTheme.current))
}

/** The warning roles and the fixed colours. */
@Composable
internal fun WarningRoleList() {
    PairGroup(title = "Warning roles", pairs = AppTheme.palette.warningPairs(LocalTheme.current))
    Note("FixedColours")
    fixedColours.chunked(COLUMNS).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            row.forEach { (name, colour) -> FixedSwatch(name = name, colour = colour, modifier = Modifier.weight(1f)) }
            repeat(COLUMNS - row.size) { Box(Modifier.weight(1f)) }
        }
    }
}

// On an image page: the wash alpha it was raised to, and the inks at the washed soft layer's worst pixel.
@Composable
private fun ImageRows(palette: Palette) {
    val image = LocalPageBackdrop.current.prepared?.image ?: return
    val theme = LocalTheme.current
    val fit = image.fit.getValue(theme)
    val floor = washFloor(place = BackdropPlace.Home, theme = theme)
    val wash =
        Wash(
            top = palette.backdropTop.toArgb(),
            bottom = palette.backdropBottom.toArgb(),
            floor = floor,
            washAlpha = fit.washAlpha,
        )
    val range = softRange(soft = image.soft, size = image.softSize, wash = wash)
    Note(
        String.format(
            Locale.ROOT,
            "Soft layer under Home's wash: alpha %.3f (floor %.2f to %.2f), luminance %.3f to %.3f",
            fit.washAlpha,
            floor.first,
            floor.second,
            range.start,
            range.endInclusive,
        ),
    )
    val inks =
        listOf(
            Triple("onSurface", palette.onSurface, TEXT),
            Triple("onSurfaceMuted", palette.onSurfaceMuted, TEXT),
            Triple("warning", palette.warning, TEXT),
            Triple("outline", palette.outline, NON_TEXT),
        )
    inks.forEach { (name, ink, minimum) ->
        val ratio = contrastAgainst(luminance = luminance(ink.toArgb()), range = range)
        PairRow(label = "$name on the worst soft pixel", ratio = ratio, minimum = minimum) {
            BasicText("Aa", style = annotationStyles.strong, color = { ink })
        }
    }
}

@Composable
private fun PairGroup(title: String, pairs: List<RolePair>) {
    Note(title)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        pairs.forEach { pair ->
            PairRow(label = pair.label, ratio = pair.ratio, minimum = pair.minimum) {
                val background = Modifier.fillMaxSize().drawBehind { drawRect(pair.background) }
                Box(background, contentAlignment = Alignment.Center) {
                    Sample(pair)
                }
            }
        }
    }
}

@Composable
private fun PairRow(label: String, ratio: Double, minimum: Double, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(width = Spacing.s16, height = Spacing.s8), contentAlignment = Alignment.Center) {
            content()
        }
        Column(Modifier.weight(1f)) {
            Note(label, maxLines = 2)
            val verdict = if (ratio >= minimum) "" else "  FAILS"
            Note(String.format(Locale.ROOT, "%.2f : 1, needs %.2f%s", ratio, minimum, verdict), maxLines = 1)
        }
    }
}

@Composable
private fun Sample(pair: RolePair) {
    when (pair.kind) {
        RolePair.Kind.Text -> {
            BasicText("Aa", style = annotationStyles.strong, color = { pair.foreground })
        }

        RolePair.Kind.NonText -> {
            Box(Modifier.size(Spacing.s6).border(Strokes.hold, pair.foreground, RoundedCornerShape(Radii.full)))
        }

        RolePair.Kind.Separation -> {
            Box(
                Modifier.fillMaxSize().drawBehind {
                    drawRect(color = pair.foreground, size = size.copy(width = size.width / 2))
                },
            )
        }
    }
}

@Composable
private fun FixedSwatch(name: String, colour: Color, modifier: Modifier = Modifier) {
    val outline = AppTheme.palette.outline
    Row(
        modifier = modifier,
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

private val fixedColours =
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

private const val COLUMNS = 2
