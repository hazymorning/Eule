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
 * The type scale, all in Geologica, upright and with its soft ends (no sharpness): five sizes for what is read, and
 * one more for the figures of a badge, in two weights of its variable weight. What heads something is set at [STRONG],
 * a little short of bold, everything else at [REGULAR], a little over regular; size sets a text's level and colour what
 * is secondary in it, so no third weight is needed. The
 * large titles run a little tighter, their words a little further apart (see [wordSpacing]). Figures are tabular
 * throughout, so a value that moves under a finger, a temperature, a percentage, a slider's value, does not shift its
 * neighbours. Sizes are sp, so the phone's font scale applies.
 *
 * What heads something, a title or a name, breaks its lines as a heading does, into lines of about one length; running
 * text and labels break as paragraphs do. Every text breaks between whole words, a name in a list's row or a line of
 * running text alike: "Deckenlampe / rechts", never "Deckenlam- / pe rechts". Only a word wider than its line is
 * hyphenated, where [Text] lays it out ("Wohnzimmer- / deckenleuchte"), rather than cut at any letter.
 */
public object TextStyles {
    /** A screen's title and a room's name on its picture. */
    public val display: TextStyle = style(size = 30f, weight = STRONG, tracking = TITLE_TRACKING, height = 1.1f)

    /**
     * A sheet's title, the largest on it: a step under a screen's, as a sheet is a part of the screen, and a step over
     * a section's. Also a page's title or a room's name in the bar it has gone up under, and the one value a sheet's
     * control is set to, between its minus and its plus.
     */
    public val headline: TextStyle = style(size = 24f, weight = STRONG, tracking = TITLE_TRACKING, height = 1.15f)

    /** A section's title and a room's name on its card. */
    public val title: TextStyle = style(size = 18f, weight = STRONG, tracking = TITLE_TRACKING, height = 1.2f)

    /** A name that heads its tile, card or row: a device, a room, what is playing. */
    public val heading: TextStyle = style(size = 15f, weight = STRONG, tracking = -0.01f, height = 1.25f)

    /** Running text, a subtitle and a row of a list. */
    public val body: TextStyle = style(size = 15f, weight = REGULAR, height = 1.4f)

    /**
     * A state line, a value, a key, a link or a note: "Off", "75 %", "All off"; and what labels a figure: a graph's
     * axis, a reading's name, the remote's VOL and CH.
     */
    public val label: TextStyle = style(size = 13f, weight = REGULAR, height = 1.3f)

    /** The figures of a badge on a tab's icon, and nothing else: no text to read is set this small. */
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
private const val LARGE_TITLE = 18f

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
        hyphens = Hyphens.None,
    )
