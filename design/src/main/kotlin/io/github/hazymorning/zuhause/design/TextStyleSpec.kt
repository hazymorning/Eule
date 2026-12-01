package io.github.hazymorning.zuhause.design

import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** One row of the type scale, in sp at font scale 1. */
internal class TextStyleSpec(
    val size: Float,
    val lineHeight: Float,
    val weight: Int,
    val tracking: Float,
    val tabularFigures: Boolean,
    val maxScale: Float,
) {
    fun scaled(fontScale: Float, locales: LocaleList): TextStyle {
        val factor = minOf(a = fontScale, b = maxScale)
        return TextStyle(
            fontFamily = figtree,
            fontWeight = FontWeight(weight),
            fontSize = (size * factor).sp,
            lineHeight = (lineHeight * factor).sp,
            letterSpacing = tracking.em,
            fontFeatureSettings = if (tabularFigures) "tnum" else null,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            localeList = locales,
            lineBreak = LineBreak.Paragraph,
            hyphens = Hyphens.None,
        )
    }
}

internal val numeralXlSpec =
    TextStyleSpec(
        size = 64f,
        lineHeight = 68f,
        weight = 500,
        tracking = -0.020f,
        tabularFigures = true,
        maxScale = 1.2f,
    )

internal val numeralLSpec =
    TextStyleSpec(
        size = 44f,
        lineHeight = 48f,
        weight = 500,
        tracking = -0.020f,
        tabularFigures = true,
        maxScale = 1.3f,
    )

internal val headingLSpec =
    TextStyleSpec(
        size = 34f,
        lineHeight = 40f,
        weight = 600,
        tracking = -0.015f,
        tabularFigures = false,
        maxScale = 1.4f,
    )

internal val headingMSpec =
    TextStyleSpec(
        size = 30f,
        lineHeight = 36f,
        weight = 600,
        tracking = -0.012f,
        tabularFigures = false,
        maxScale = 1.4f,
    )

internal val headingSSpec =
    TextStyleSpec(
        size = 24f,
        lineHeight = 30f,
        weight = 600,
        tracking = -0.010f,
        tabularFigures = false,
        maxScale = 1.6f,
    )

internal val numeralMSpec =
    TextStyleSpec(
        size = 28f,
        lineHeight = 32f,
        weight = 500,
        tracking = -0.010f,
        tabularFigures = true,
        maxScale = 1.5f,
    )

internal val strongSpec =
    TextStyleSpec(
        size = 17f,
        lineHeight = 22f,
        weight = 600,
        tracking = 0f,
        tabularFigures = false,
        maxScale = 2.0f,
    )

internal val bodySpec =
    TextStyleSpec(
        size = 16f,
        lineHeight = 22f,
        weight = 400,
        tracking = 0f,
        tabularFigures = false,
        maxScale = 2.0f,
    )

internal val supportSpec =
    TextStyleSpec(
        size = 15f,
        lineHeight = 20f,
        weight = 400,
        tracking = 0.005f,
        tabularFigures = true,
        maxScale = 2.0f,
    )

internal val supportStrongSpec =
    TextStyleSpec(
        size = 15f,
        lineHeight = 20f,
        weight = 600,
        tracking = 0.005f,
        tabularFigures = true,
        maxScale = 2.0f,
    )

internal val sectionSpec =
    TextStyleSpec(
        size = 15f,
        lineHeight = 20f,
        weight = 600,
        tracking = 0.010f,
        tabularFigures = false,
        maxScale = 2.0f,
    )

internal val smallSpec =
    TextStyleSpec(
        size = 14f,
        lineHeight = 18f,
        weight = 500,
        tracking = 0.010f,
        tabularFigures = false,
        maxScale = 2.0f,
    )

// The one bundled variable font, declared once per weight. Text styles use 400 to 600; the heavier
// entries serve Android's bold text setting. Compose's font resolver adds its weight adjustment
// (300) to every weight, so 600 becomes 900, the heaviest entry; no style goes past it.
private val figtree =
    FontFamily(
        listOf(400, 500, 600, 700, 800, 900).map { weight ->
            Font(
                resId = R.font.figtree,
                weight = FontWeight(weight),
                variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
            )
        },
    )
