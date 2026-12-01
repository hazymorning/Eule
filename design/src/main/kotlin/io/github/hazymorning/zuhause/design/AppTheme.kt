package io.github.hazymorning.zuhause.design

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import io.github.hazymorning.zuhause.design.component.PressIndication
import io.github.hazymorning.zuhause.design.palette.Palette
import io.github.hazymorning.zuhause.design.palette.PlaceholderPalettes

/**
 * Provides the palette of the current theme, the text styles scaled for the phone's font scale and
 * a density whose font scale is 1, so that only the text styles scale text (foundations 2.4).
 * Presses show as [PressIndication], never as a ripple (foundations 1.3).
 * Material 3 runs underneath, filled from the palette, for what the platform draws.
 */
@Composable
public fun AppTheme(content: @Composable () -> Unit) {
    val isDarkTheme = isSystemInDarkTheme()
    val palette = if (isDarkTheme) PlaceholderPalettes.dark else PlaceholderPalettes.light
    val density = LocalDensity.current
    val textStyles = remember(density.fontScale) { ScaledTextStyles(fontScale = density.fontScale) }
    val sheetScrim = if (isDarkTheme) Scrims.sheetDark else Scrims.sheetLight
    MaterialTheme(colorScheme = palette.colorScheme(isDarkTheme, sheetScrim)) {
        CompositionLocalProvider(
            LocalIsDarkTheme provides isDarkTheme,
            LocalIndication provides PressIndication,
            LocalRippleConfiguration provides null,
            LocalPalette provides palette,
            LocalTextStyles provides textStyles,
            LocalDensity provides Density(density = density.density, fontScale = 1f),
            LocalTextSelectionColors provides
                TextSelectionColors(
                    handleColor = palette.selection,
                    backgroundColor = palette.selection.copy(alpha = Alphas.textSelection),
                ),
            content = content,
        )
    }
}

public object AppTheme {
    public val palette: Palette
        @Composable @ReadOnlyComposable
        get() = LocalPalette.current
}

private fun Palette.colorScheme(isDarkTheme: Boolean, scrim: Color): ColorScheme {
    val scheme = if (isDarkTheme) darkColorScheme() else lightColorScheme()
    return scheme.copy(
        primary = action,
        surfaceTint = action,
        onPrimary = onAction,
        background = backdropBottom,
        onBackground = onSurface,
        onSurface = onSurface,
        surface = surfaceSheet,
        surfaceContainerLow = surfaceSheet,
        surfaceContainer = surfaceSheet,
        surfaceContainerHigh = surfaceSheet,
        surfaceContainerHighest = surfaceSheet,
        onSurfaceVariant = onSurfaceMuted,
        outline = outline,
        outlineVariant = hairline,
        error = warning,
        scrim = scrim,
    )
}

private val LocalPalette = staticCompositionLocalOf<Palette> { error("AppTheme is missing") }

private val LocalIsDarkTheme = staticCompositionLocalOf { false }

/** The value of the current theme. */
@Composable
@ReadOnlyComposable
internal fun <T> perTheme(light: T, dark: T): T = if (LocalIsDarkTheme.current) dark else light
