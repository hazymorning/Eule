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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.hazymorning.zuhause.design.R

/**
 * The type scale, all in Geologica, upright and with its soft ends (no sharpness): five sizes, two weights of its
 * variable weight. What heads something is set at [STRONG], a little short of bold, everything else at [REGULAR], a
 * little over regular; size sets a text's level and colour what is secondary in it, so no third weight is needed. The
 * large titles run a little tighter, their words a little further apart (see [wordSpacing]). Figures are tabular
 * throughout, so a value that moves under a finger, a temperature, a percentage, a slider's value, does not shift its
 * neighbours. Sizes are sp, so the phone's font scale applies.
 *
 * What heads something, a title or a name, breaks its lines as a heading does, into lines of about one length, and
 * between whole words: "Deckenlampe / rechts", never "Deckenlam- / pe rechts". Only a word wider than its line is
 * hyphenated, where [Text] lays it out ("Wohnzimmer- / deckenleuchte"), rather than cut at any letter. Running text
 * and labels break as paragraphs do and hyphenate where that fills their lines better.
 */
public object TextStyles {
    /** A screen's title, a room's name on its picture, and the large value of a sheet or of the weather. */
    public val display: TextStyle = style(size = 30f, weight = STRONG, tracking = TITLE_TRACKING, height = 1.1f)

    /** A sheet's title and a room's name on its card. */
    public val title: TextStyle = style(size = 20f, weight = STRONG, tracking = TITLE_TRACKING, height = 1.2f)

    /**
     * A section's title, and a name that heads its tile, card or row: a device, a room, what is playing; and a
     * thermostat's target on its tile, as large as the tile's name.
     */
    public val heading: TextStyle = style(size = 15f, weight = STRONG, tracking = -0.01f, height = 1.25f)

    /** Running text, a subtitle and a row of a list. */
    public val body: TextStyle = style(size = 15f, weight = REGULAR, height = 1.4f)

    /** A state line, a value, a key, a link or a note: "Off", "75 %", "All off". */
    public val label: TextStyle = style(size = 13f, weight = REGULAR, height = 1.3f)

    /** A scale's ends, a graph's axis and the remote's VOL and CH. */
    public val small: TextStyle = style(size = 11f, weight = REGULAR, tracking = 0.01f, height = 1.3f)
}

/**
 * How much wider than its letters' tracking a space of a text in [style] stands: a large title's words keep apart, as
 * in "Kleines Bad", where its tight tracking would draw them together. Other texts keep their spaces as they are.
 */
internal fun wordSpacing(style: TextStyle): TextUnit =
    if (style.fontSize.isSp && style.fontSize.value >= LARGE_TITLE) WORD_SPACING.em else TextUnit.Unspecified

private const val REGULAR = 420
private const val STRONG = 630
private const val TITLE_TRACKING = -0.025f
private const val WORD_SPACING = 0.04f

// The smallest size of a large title, the title's.
private const val LARGE_TITLE = 20f

/**
 * How tall Geologica's capitals stand over its baseline, as a share of its size: 1 400 of its 2 000 units. What sets a
 * line's capitals, not its line box, against a margin measures with it, so that the margin reads as large as it is.
 */
internal const val CAP_HEIGHT: Float = 0.7f

private val geologica: Map<Int, FontFamily> =
    listOf(REGULAR, STRONG).associateWith { weight ->
        FontFamily(
            Font(
                resId = R.font.geologica,
                weight = FontWeight(weight),
                variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
            ),
        )
    }

private fun style(size: Float, weight: Int, tracking: Float = 0f, height: Float) =
    TextStyle(
        fontFamily = geologica.getValue(weight),
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = (size * height).sp,
        letterSpacing = tracking.em,
        fontFeatureSettings = "tnum",
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineBreak = if (weight == STRONG) LineBreak.Heading else LineBreak.Paragraph,
        hyphens = if (weight == STRONG) Hyphens.None else Hyphens.Auto,
    )
