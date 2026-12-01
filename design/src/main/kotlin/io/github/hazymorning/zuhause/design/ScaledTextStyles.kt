package io.github.hazymorning.zuhause.design

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList
import java.util.Locale

/** Every text style at one font scale, hyphenated by the patterns of [locales] (foundations 2.3). */
@Immutable
internal data class ScaledTextStyles(val fontScale: Float, val locales: LocaleList) {
    val numeralXl: TextStyle = numeralXlSpec.scaled(fontScale, locales)
    val numeralL: TextStyle = numeralLSpec.scaled(fontScale, locales)
    val headingL: TextStyle = headingLSpec.scaled(fontScale, locales)
    val headingM: TextStyle = headingMSpec.scaled(fontScale, locales)
    val headingS: TextStyle = headingSSpec.scaled(fontScale, locales)
    val numeralM: TextStyle = numeralMSpec.scaled(fontScale, locales)
    val strong: TextStyle = strongSpec.scaled(fontScale, locales)
    val body: TextStyle = bodySpec.scaled(fontScale, locales)
    val support: TextStyle = supportSpec.scaled(fontScale, locales)
    val supportStrong: TextStyle = supportStrongSpec.scaled(fontScale, locales)
    val section: TextStyle = sectionSpec.scaled(fontScale, locales)
    val small: TextStyle = smallSpec.scaled(fontScale, locales)
}

internal val LocalTextStyles =
    staticCompositionLocalOf {
        ScaledTextStyles(fontScale = 1f, locales = LocaleList(Locale.getDefault().toLanguageTag()))
    }
