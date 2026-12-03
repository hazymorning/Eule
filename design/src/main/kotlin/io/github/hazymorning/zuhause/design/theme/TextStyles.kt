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
 * The type scale, all in Instrument Sans: five sizes, two weights. What heads something is bold, everything else is
 * regular; size sets a text's level and colour what is secondary in it, so no third weight is needed. Figures are
 * tabular throughout, so a value that moves under a finger does not shift its neighbours. Sizes are sp, so the phone's
 * font scale applies.
 */
public object TextStyles {
    /** A screen's title, a room's name on its picture, and the large value of a sheet or of the weather. */
    public val display: TextStyle = style(size = 30f, weight = BOLD, tracking = -0.03f, height = 1.1f)

    /** A sheet's title, a room's name on its card and a thermostat's target on its tile. */
    public val title: TextStyle = style(size = 20f, weight = BOLD, tracking = -0.02f, height = 1.2f)

    /** A section's title, and a name that heads its tile, card or row: a device, a room, what is playing. */
    public val heading: TextStyle = style(size = 15f, weight = BOLD, tracking = -0.01f, height = 1.25f)

    /** Running text, a subtitle and a row of a list. */
    public val body: TextStyle = style(size = 15f, weight = REGULAR, height = 1.4f)

    /** A state line, a value, a key, a link or a note: "Off", "75 %", "All off". */
    public val label: TextStyle = style(size = 13f, weight = REGULAR, height = 1.3f)

    /** A scale's ends, a graph's axis and the remote's VOL and CH. */
    public val small: TextStyle = style(size = 11f, weight = REGULAR, tracking = 0.01f, height = 1.3f)
}

private const val REGULAR = 400
private const val BOLD = 700

private val instrumentSans: Map<Int, FontFamily> =
    listOf(REGULAR, BOLD).associateWith { weight ->
        FontFamily(
            Font(
                resId = R.font.instrument_sans,
                weight = FontWeight(weight),
                variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
            ),
        )
    }

private fun style(size: Float, weight: Int, tracking: Float = 0f, height: Float) =
    TextStyle(
        fontFamily = instrumentSans.getValue(weight),
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = (size * height).sp,
        letterSpacing = tracking.em,
        fontFeatureSettings = "tnum",
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineBreak = LineBreak.Paragraph,
        hyphens = Hyphens.Auto,
    )
