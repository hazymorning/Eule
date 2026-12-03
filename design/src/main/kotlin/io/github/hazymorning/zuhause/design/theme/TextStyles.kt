package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.hazymorning.zuhause.design.R

/**
 * The type scale, all in Instrument Sans: bold titles, semibold names, medium text. Styles that show a changing number
 * set it in tabular figures, so a value moving under a finger does not shift its neighbours. Sizes are sp, so the
 * phone's font scale applies.
 */
public object TextStyles {
    /** Home's title, the home's name. */
    public val display: TextStyle = style(size = 30f, weight = 700, tracking = -0.03f, height = 1.1f)

    /** The temperature outside, on Home. */
    public val temperature: TextStyle = style(size = 32f, weight = 700, tracking = -0.035f, height = 1.1f, isNumeric = true)

    /** A tab's title and a room's name on its hero. */
    public val title: TextStyle = style(size = 28f, weight = 700, tracking = -0.03f, height = 1.15f)

    /** A sub view's title, such as Settings. */
    public val headerTitle: TextStyle = style(size = 24f, weight = 700, tracking = -0.03f, height = 1.15f)

    public val sheetTitle: TextStyle = style(size = 21f, weight = 700, tracking = -0.02f, height = 1.2f)

    /** A room's name on its card. */
    public val cardTitle: TextStyle = style(size = 19f, weight = 700, tracking = -0.02f, height = 1.2f)

    /** The large value of a sheet: a brightness, a target temperature. */
    public val bigValue: TextStyle = style(size = 28f, weight = 700, tracking = -0.03f, height = 1.1f, isNumeric = true)

    /** A thermostat's target between its minus and plus on a tile. */
    public val target: TextStyle = style(size = 21f, weight = 700, tracking = -0.03f, height = 1.1f, isNumeric = true)

    /** A room's name on a tile of the rooms grid. */
    public val tileTitle: TextStyle = style(size = 15.5f, weight = 700, tracking = -0.015f, height = 1.2f)

    /** What is playing, as a card's title. */
    public val nameStrong: TextStyle = style(size = 15.5f, weight = 700, tracking = -0.01f, height = 1.25f)

    /** A section's title. */
    public val section: TextStyle = style(size = 14.5f, weight = 700, tracking = -0.01f, height = 1.3f)

    /** A device's name on its tile. */
    public val name: TextStyle = style(size = 15f, weight = 600, tracking = -0.01f, height = 1.2f)

    /** A row of a list, such as a setting or a speaker. */
    public val row: TextStyle = style(size = 14.5f, weight = 500, height = 1.35f)
    public val rowStrong: TextStyle = style(size = 14.5f, weight = 600, height = 1.35f)

    /** Subtitles and running text. */
    public val body: TextStyle = style(size = 13.5f, weight = 500, height = 1.4f, isNumeric = true)

    /** A section's or a card's text action, such as "All off". */
    public val link: TextStyle = style(size = 13f, weight = 600, height = 1.3f)

    /** Keys, buttons and a chosen segment. */
    public val key: TextStyle = style(size = 13f, weight = 600, height = 1.3f)

    /** A segment or chip that is not chosen. */
    public val chip: TextStyle = style(size = 13f, weight = 500, height = 1.3f)

    /** A tile's state line: "Off", "11 %", "Heating · 16.0° now". */
    public val status: TextStyle = style(size = 12.5f, weight = 500, height = 1.25f, isNumeric = true)

    /** What a value means, above or beside it, such as "Status and brightness". */
    public val label: TextStyle = style(size = 12f, weight = 500, height = 1.3f, isNumeric = true)

    /** The line above a title, such as the player playing it. */
    public val caption: TextStyle = style(size = 12f, weight = 600, height = 1.3f, isNumeric = true)

    /** A value beside a slider. */
    public val value: TextStyle = style(size = 12.5f, weight = 600, height = 1.3f, isNumeric = true)

    /** Scale ends, notes and the smallest values. */
    public val small: TextStyle = style(size = 11.5f, weight = 500, height = 1.3f, isNumeric = true)

    /** The bottom navigation's labels. */
    public val navigation: TextStyle = style(size = 11f, weight = 500, tracking = 0.005f, height = 1.2f)
    public val navigationChosen: TextStyle = style(size = 11f, weight = 700, tracking = 0.005f, height = 1.2f)

    /** The remote's VOL and CH. */
    public val micro: TextStyle = style(size = 10.5f, weight = 600, tracking = 0.06f, height = 1.2f)
}

private val instrumentSans: Map<Int, FontFamily> =
    listOf(500, 600, 700).associateWith { weight ->
        FontFamily(
            Font(
                resId = R.font.instrument_sans,
                weight = FontWeight(weight),
                variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
            ),
        )
    }

private fun style(size: Float, weight: Int, tracking: Float = 0f, height: Float, isNumeric: Boolean = false) =
    TextStyle(
        fontFamily = instrumentSans.getValue(weight),
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = (size * height).sp,
        letterSpacing = tracking.em,
        fontFeatureSettings = if (isNumeric) "tnum" else null,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineBreak = LineBreak.Paragraph,
        hyphens = Hyphens.Auto,
    )
