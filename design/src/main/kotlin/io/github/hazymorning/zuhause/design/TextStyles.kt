package io.github.hazymorning.zuhause.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle

/**
 * The text styles, scaled for the phone's font scale by [AppTheme] (foundations 2.4): each style
 * grows with the font scale up to its own maximum, so the same text looks the same on every
 * Android version.
 */
public object TextStyles {
    public val numeralXl: TextStyle
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current.numeralXl

    public val numeralL: TextStyle
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current.numeralL

    public val headingL: TextStyle
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current.headingL

    public val headingM: TextStyle
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current.headingM

    public val headingS: TextStyle
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current.headingS

    public val numeralM: TextStyle
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current.numeralM

    public val strong: TextStyle
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current.strong

    public val body: TextStyle
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current.body

    public val support: TextStyle
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current.support

    public val supportStrong: TextStyle
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current.supportStrong

    public val section: TextStyle
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current.section

    public val small: TextStyle
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current.small

    /** The unit after a sensor value ("640 ppm"), on the value's baseline. */
    public val sizeNumeralUnit: TextStyle
        @Composable @ReadOnlyComposable
        get() = support

    /** The phone's font scale f, which the styles above already include. */
    public val fontScale: Float
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current.fontScale

    /** From this font scale on, every card grid has one column. */
    public val scaleOneColumn: Float = 1.5f

    /** From this font scale on, the status line shows at most two parts. */
    public val scaleFewerStatusParts: Float = 1.3f

    /** From this font scale on, the weather block drops the forecast days. */
    public val scaleNoForecast: Float = 1.5f
}
