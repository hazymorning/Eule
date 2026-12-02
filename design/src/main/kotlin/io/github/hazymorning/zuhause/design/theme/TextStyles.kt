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
 * The type scale: Plus Jakarta Sans for titles and names, DM Sans with tabular figures for text and
 * values. Sizes are sp, so the phone's font scale applies.
 */
public object TextStyles {
    /** The weather card's temperature. */
    public val temperature: TextStyle = display(size = 36f, weight = 500, tracking = -0.035f, height = 1f)
    public val greeting: TextStyle = display(size = 27f, weight = 600, tracking = -0.028f, height = 1.1f)

    /** A room's name on its hero. */
    public val hero: TextStyle = display(size = 26f, weight = 600, tracking = -0.028f, height = 1.1f)

    /** Screen headers, sheet titles and room cards. */
    public val title: TextStyle = display(size = 19f, weight = 600, tracking = -0.02f, height = 1.2f)

    /** The large target value between a stepper's buttons. */
    public val target: TextStyle = display(size = 32f, weight = 500, tracking = -0.03f, height = 1.15f)

    /** A room's name on a tile of the rooms grid. */
    public val tile: TextStyle = display(size = 16f, weight = 600, tracking = -0.015f, height = 1.2f)

    /** Device names, card titles and the now-playing title. */
    public val name: TextStyle = display(size = 13.5f, weight = 500, tracking = -0.01f, height = 1.3f)

    /** A media card's title. */
    public val nameLarge: TextStyle = display(size = 14f, weight = 500, tracking = -0.01f, height = 1.3f)
    public val section: TextStyle = display(size = 12.5f, weight = 500, tracking = 0.01f, height = 1.25f)
    public val stat: TextStyle = display(size = 16f, weight = 500, tracking = -0.01f, height = 1.25f)

    /** The label of a large block button, such as a light sheet's on bar. */
    public val block: TextStyle = display(size = 15f, weight = 500, tracking = -0.01f, height = 1.3f)
    public val key: TextStyle = display(size = 13f, weight = 600, tracking = 0f, height = 1.3f)

    /** Running text. */
    public val body: TextStyle = text(size = 13f, weight = 400, height = 1.45f)

    /** The greeting's briefing: two lines of even length. */
    public val briefing: TextStyle = body.merge(TextStyle(lineBreak = LineBreak.Heading))

    /** A card's status line and measured values. */
    public val status: TextStyle = text(size = 12f, weight = 400, height = 1.3f)
    public val label: TextStyle = text(size = 12.5f, weight = 400, height = 1.4f)
    public val value: TextStyle = text(size = 12.5f, weight = 500, height = 1.4f)
    public val row: TextStyle = text(size = 13.5f, weight = 400, height = 1.4f)
    public val rowStrong: TextStyle = text(size = 13.5f, weight = 600, height = 1.4f)
    public val subtitle: TextStyle = text(size = 12.5f, weight = 400, height = 1.35f)
    public val chip: TextStyle = text(size = 12.5f, weight = 500, height = 1.3f)
    public val small: TextStyle = text(size = 11.5f, weight = 400, height = 1.35f)
    public val sliderValue: TextStyle = text(size = 11.5f, weight = 500, height = 1.3f)
    public val overline: TextStyle = text(size = 11f, weight = 500, height = 1.35f)
    public val hint: TextStyle = text(size = 11f, weight = 400, height = 1.35f)
}

internal fun display(size: Float, weight: Int, tracking: Float, height: Float): TextStyle =
    TextStyle(
        fontFamily =
        FontFamily(
            Font(
                resId = R.font.plus_jakarta_sans,
                weight = FontWeight(weight),
                variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
            ),
        ),
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = (size * height).sp,
        letterSpacing = tracking.em,
        fontFeatureSettings = TABULAR,
    ).common()

// DM Sans follows its optical size axis, as the browser does when it renders the reference.
internal fun text(size: Float, weight: Int, height: Float): TextStyle =
    TextStyle(
        fontFamily =
        FontFamily(
            Font(
                resId = R.font.dm_sans,
                weight = FontWeight(weight),
                variationSettings =
                FontVariation.Settings(FontVariation.weight(weight), FontVariation.opticalSizing(size.sp)),
            ),
        ),
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = (size * height).sp,
        fontFeatureSettings = TABULAR,
    ).common()

internal fun TextStyle.common(): TextStyle =
    merge(
        TextStyle(
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineBreak = LineBreak.Paragraph,
            hyphens = Hyphens.Auto,
        ),
    )

private const val TABULAR = "tnum"
