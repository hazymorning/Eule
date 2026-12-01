package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The only text in the app: a `TextStyles` token in a `Palette` role, cut with "…" after [maxLines].
 * [nameLocale] is the language a name is hyphenated in (`AppTheme.nameLocale`); UI copy leaves it
 * null and keeps the app locale.
 */
@Composable
public fun AppText(
    text: String,
    style: TextStyle,
    colour: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    nameLocale: Locale? = null,
) {
    AppText(
        text = text,
        style = style,
        colour = { colour },
        modifier = modifier,
        maxLines = maxLines,
        nameLocale = nameLocale,
    )
}

/**
 * As above, with a colour read in the draw phase, so that an animated colour recomposes nothing.
 * [onTextLayout] gets the laid-out text, for a component that places something after its last glyph.
 *
 * Words are split only as a last resort (foundations 2.3): the text is laid out without hyphenation,
 * and only when a line then ends between two letters (a word wider than its line) it is laid out
 * again with hyphenation, and that layout is drawn.
 */
@Composable
public fun AppText(
    text: String,
    style: TextStyle,
    colour: ColorProducer,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    nameLocale: Locale? = null,
    onTextLayout: (TextLayoutResult) -> Unit = {},
) {
    val measurer = rememberTextMeasurer(cacheSize = MEASURE_CACHE)
    val shown =
        remember(style, nameLocale) {
            if (nameLocale == null) style else style.copy(localeList = LocaleList(nameLocale.toLanguageTag()))
        }
    val policy =
        remember(measurer, text, shown, maxLines, onTextLayout) {
            TextPolicy(
                laidOut = { constraints ->
                    laidOut(measurer = measurer, text = text, style = shown, maxLines = maxLines, width = constraints)
                },
                onLayout = onTextLayout,
            )
        }
    Layout(
        modifier =
        modifier
            .semantics { this.text = AnnotatedString(text) }
            .drawBehind { policy.drawn?.let { drawText(textLayoutResult = it, color = colour()) } },
        measurePolicy = policy,
    )
}

private class TextPolicy(
    private val laidOut: (Constraints) -> TextLayoutResult,
    private val onLayout: (TextLayoutResult) -> Unit,
) : MeasurePolicy {
    /** The layout the text is drawn from: written at measure time, read at draw time, which follows it. */
    var drawn: TextLayoutResult? = null
        private set

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val result = laidOut(constraints)
        drawn = result
        onLayout(result)
        val baselines: Map<AlignmentLine, Int> =
            mapOf(FirstBaseline to result.firstBaseline.roundToInt(), LastBaseline to result.lastBaseline.roundToInt())
        return layout(
            width = constraints.constrainWidth(result.size.width),
            height = constraints.constrainHeight(result.size.height),
            alignmentLines = baselines,
        ) {}
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        ceil(laidOut(Constraints()).multiParagraph.intrinsics.minIntrinsicWidth).toInt()

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        ceil(laidOut(Constraints()).multiParagraph.intrinsics.maxIntrinsicWidth).toInt()

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        laidOut(Constraints(maxWidth = width)).size.height

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        laidOut(Constraints(maxWidth = width)).size.height
}

private fun laidOut(
    measurer: TextMeasurer,
    text: String,
    style: TextStyle,
    maxLines: Int,
    width: Constraints,
): TextLayoutResult {
    fun measure(hyphens: Hyphens) =
        measurer.measure(
            text = text,
            style = style.copy(hyphens = hyphens),
            overflow = TextOverflow.Ellipsis,
            // One line is cut where it overflows, not wrapped first and cut after its last whole word.
            softWrap = maxLines > 1,
            maxLines = maxLines,
            constraints = Constraints(maxWidth = width.maxWidth),
        )
    val plain = measure(Hyphens.None)
    return if (plain.splitsWord(text)) measure(Hyphens.Auto) else plain
}

// A line that ends between two letters: a word wider than its line was broken without a hyphen.
private fun TextLayoutResult.splitsWord(text: String): Boolean =
    (0 until lineCount - 1).any { line ->
        val end = getLineEnd(lineIndex = line)
        end in 1 until text.length && text[end - 1].isLetter() && text[end].isLetter()
    }

private const val MEASURE_CACHE = 4
