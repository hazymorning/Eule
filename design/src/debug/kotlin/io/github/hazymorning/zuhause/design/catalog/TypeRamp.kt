package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.TextStyles

private const val LONG_NAME = "Deckenleuchte Kinderzimmer mit Sternhimmel"

@Composable
internal fun TypeRamp() {
    val styles: List<Triple<String, TextStyle, String>> =
        listOf(
            Triple("numeralXl", TextStyles.numeralXl, "21.5°"),
            Triple("numeralL", TextStyles.numeralL, "75% 21.3°"),
            Triple("headingL", TextStyles.headingL, "Living Room"),
            Triple("headingM", TextStyles.headingM, "4 lights on · Patio door open"),
            Triple("headingS", TextStyles.headingS, LONG_NAME),
            Triple("numeralM", TextStyles.numeralM, "21.3° −4° 75% 1250 W"),
            Triple("strong", TextStyles.strong, LONG_NAME),
            Triple("body", TextStyles.body, "Good evening. Wohnzimmer · 21,3° · 1 Licht an"),
            Triple("support", TextStyles.support, "On · 75% · Küche · ÄÖÜ äöüß ẞ „Kaffee“ …"),
            Triple("supportStrong", TextStyles.supportStrong, "Didn't respond · Jammed"),
            Triple("section", TextStyles.section, "Favourites · Lights"),
            Triple("small", TextStyles.small, "Tue Wed Thu · Candle · Warm"),
        )
    val onSurface = AppTheme.palette.onSurface
    styles.forEach { (name, style, sample) ->
        Column {
            BasicText(text = sample, style = style, color = { onSurface })
            Note("$name · ${style.notation()}")
        }
    }
    Note("With bold text: fontWeightAdjustment $BOLD_TEXT_ADJUSTMENT")
    styles.forEach { (name, style, sample) ->
        val bold = style.boldText()
        Column {
            BasicText(text = sample, style = bold, color = { onSurface })
            Note("$name · ${bold.notation()}")
        }
    }
}

// The style as Android's bold text setting draws it: the platform's font resolver adds the
// configuration's fontWeightAdjustment to every weight, up to the heaviest weight there is.
private fun TextStyle.boldText(): TextStyle {
    val weight = (fontWeight ?: FontWeight.Normal).weight + BOLD_TEXT_ADJUSTMENT
    return copy(fontWeight = FontWeight(weight.coerceAtMost(FontWeight.Black.weight)))
}

// The fontWeightAdjustment Android sets while bold text is on.
private const val BOLD_TEXT_ADJUSTMENT = 300

private fun TextStyle.notation(): String {
    val figures = if (fontFeatureSettings == "tnum") " · tnum" else ""
    val weight = fontWeight?.weight ?: "–"
    return "${fontSize.value.notation()}/${lineHeight.value.notation()} sp · $weight · " +
        "${letterSpacing.value.notation(digits = 3)} em$figures"
}
