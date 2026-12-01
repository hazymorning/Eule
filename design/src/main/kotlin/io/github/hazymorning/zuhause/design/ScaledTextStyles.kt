package io.github.hazymorning.zuhause.design

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle

/** Every text style at one font scale. */
@Immutable
internal data class ScaledTextStyles(val fontScale: Float) {
    val numeralXl: TextStyle = numeralXlSpec.scaled(fontScale)
    val numeralL: TextStyle = numeralLSpec.scaled(fontScale)
    val headingL: TextStyle = headingLSpec.scaled(fontScale)
    val headingM: TextStyle = headingMSpec.scaled(fontScale)
    val headingS: TextStyle = headingSSpec.scaled(fontScale)
    val numeralM: TextStyle = numeralMSpec.scaled(fontScale)
    val strong: TextStyle = strongSpec.scaled(fontScale)
    val body: TextStyle = bodySpec.scaled(fontScale)
    val support: TextStyle = supportSpec.scaled(fontScale)
    val supportStrong: TextStyle = supportStrongSpec.scaled(fontScale)
    val section: TextStyle = sectionSpec.scaled(fontScale)
    val small: TextStyle = smallSpec.scaled(fontScale)
}

internal val LocalTextStyles = staticCompositionLocalOf { ScaledTextStyles(fontScale = 1f) }
