package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/**
 * How urgent what Home's head tells is, where it is more than the weather: a [Warning] worth a look, such as a window
 * open before the rain, or a [Critical] alarm, such as smoke. Its glyph takes the ink of the urgency, orange
 * ([Colours.caution]) or red ([Colours.warning]), on a pale face of the same hue, [light] in the light theme and [dark]
 * in the dark one ([Colours.urgent]).
 */
public enum class Urgency(internal val light: Color, internal val dark: Color) {
    Warning(Palette.cautionDisc, Palette.cautionDiscDark),
    Critical(Palette.warningDisc, Palette.warningDiscDark),
}
