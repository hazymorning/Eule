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
 * The type scale, all in Geologica, upright and with its soft ends (no sharpness): five sizes and three weights,
 * nothing else, so that a screen reads as one. Size tells a text's level, weight what heads something and what a
 * control is set to, colour what is secondary:
 *
 * - [display], a screen's title;
 * - [title], what heads a sheet or a section of a page;
 * - [cardTitle], a room's name on its card, a step under a title;
 * - [heading], [value] and [body], everything else that is read or touched, a name strong, the value a control or a
 *   row is set to a step over the rest, which is regular: a row, a label, a key, a tab, a field, a subtitle, running
 *   text;
 * - [label], only the line under a name, such as a card's state or a row's room, a time, a hint under a field, and the
 *   figures along a graph.
 *
 * What heads something is set at [STRONG], a little short of bold, a value at [MEDIUM], everything else at [REGULAR], a
 * little over regular, so that a label and its value read as two levels, "Brightness" quiet and regular, "60 %" in the
 * first ink and a step heavier. The badge's figures ([small]) are part of its mark, not text to read. The large titles
 * run a little tighter, their words a little further apart (see [wordSpacing]). Figures are tabular throughout, so a
 * value that moves under a finger, a temperature, a percentage, a slider's value, does not shift its neighbours. Sizes
 * are sp, so the phone's font scale applies.
 *
 * What heads something, a title or a name, breaks its lines as a heading does, into lines of about one length; running
 * text and labels break as paragraphs do. Every text breaks between whole words, a name in a list's row or a line of
 * running text alike: "Deckenlampe / rechts", never "Deckenlam- / pe rechts". Only a word wider than its line is
 * hyphenated, where [Text] lays it out ("Wohnzimmer- / deckenleuchte"), rather than cut at any letter.
 */
public object TextStyles {
    /** A screen's title and a room's name on its picture at the top of the room. */
    public val display: TextStyle = style(size = 30f, weight = STRONG, tracking = TITLE_TRACKING, height = 1.1f)

    /**
     * What heads a sheet or a section of a page, a step under a screen's title: a sheet's title, a section's, a room's
     * name in the bar it has gone up under, the title of what plays.
     */
    public val title: TextStyle = style(size = 20f, weight = STRONG, tracking = TITLE_TRACKING, height = 1.2f)

    /**
     * A room's name on its card in Home's row of rooms: a step under a section's title over the row, so that the
     * names of a row of rooms stay quieter than what heads it.
     */
    public val cardTitle: TextStyle = style(size = 18f, weight = STRONG, tracking = TITLE_TRACKING, height = 1.2f)

    /** A name that heads its tile, card or row: a device, a room, what is playing. */
    public val heading: TextStyle = style(size = 15f, weight = STRONG, tracking = -0.01f, height = 1.25f)

    /**
     * Everything else that is read or touched: a row, what a control sets, the words of a key, a tab or a field, a
     * subtitle and running text.
     */
    public val body: TextStyle = style(size = 15f, weight = REGULAR, height = 1.4f)

    /**
     * The value a control or a row is set to, at its end, as large as the label at its start ([body]) and a step
     * heavier: a slider's "60 %", a menu's "Balanced", a row's "Living Room".
     */
    public val value: TextStyle = style(size = 15f, weight = MEDIUM, height = 1.4f)

    /**
     * Only the line under a name: a card's state, a row's room, a time, a hint or an error under a field; and the
     * figures along a graph or a track's time.
     */
    public val label: TextStyle = style(size = 13f, weight = REGULAR, height = 1.3f)

    /** The figures of a badge on a tab's icon, part of its mark: no text to read is set this small. */
    public val small: TextStyle = style(size = 11f, weight = REGULAR, tracking = 0.01f, height = 1.3f)
}

/**
 * How much wider than its letters' tracking a space of a text in [style] stands: a large title's words keep apart, as
 * in "Kleines Bad", where its tight tracking would draw them together. Other texts keep their spaces as they are.
 */
internal fun wordSpacing(style: TextStyle): TextUnit =
    if (style.fontSize.isSp && style.fontSize.value >= LARGE_TITLE) WORD_SPACING.em else TextUnit.Unspecified

private const val REGULAR = 420
private const val MEDIUM = 520
private const val STRONG = 630
private const val TITLE_TRACKING = -0.025f
private const val WORD_SPACING = 0.04f

// The smallest size of a large title, a room's name on its card.
private const val LARGE_TITLE = 18f

private val geologica: Map<Int, FontFamily> =
    listOf(REGULAR, MEDIUM, STRONG).associateWith { weight ->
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
