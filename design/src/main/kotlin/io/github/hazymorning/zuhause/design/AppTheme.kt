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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocaleList
import androidx.compose.ui.unit.Density
import io.github.hazymorning.zuhause.design.component.PressIndication
import io.github.hazymorning.zuhause.design.palette.Accent
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.design.palette.Palette
import io.github.hazymorning.zuhause.design.palette.Seed
import io.github.hazymorning.zuhause.design.palette.Theme
import io.github.hazymorning.zuhause.design.palette.paletteOf
import java.util.Locale

/**
 * Provides the palette of [backdrop] in the current theme with [accent], the text styles scaled for
 * the phone's font scale and a density whose font scale is 1, so that only the text styles scale
 * text (foundations 2.4). Presses show as [PressIndication], never as a ripple (foundations 1.3).
 * Material 3 runs underneath, filled from the palette and moving with [AppMotionScheme], for what
 * the platform draws. Nested around a room, it gives the room its own palette and keeps the accent.
 * [nameLocale] is the language names are hyphenated in (foundations 2.3): the home's language when
 * it is English or German, else null for the app locale; nested calls inherit it.
 */
@Composable
public fun AppTheme(
    backdrop: Backdrop = Backdrop.Generated(Seed.Home),
    accent: Accent = LocalAccent.current,
    nameLocale: Locale? = LocalNameLocale.current,
    content: @Composable () -> Unit,
) {
    val theme = if (isSystemInDarkTheme()) Theme.Dark else Theme.Light
    val palette =
        remember(backdrop, theme, accent) {
            val fit = if (backdrop is BackdropImage) backdrop.fit.getValue(theme) else null
            paletteOf(seed = backdrop.seed, theme = theme, accent = accent, imageRange = fit?.imageRange)
        }
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val fontScale = configuration.fontScale
    val locales = LocalLocaleList.current
    val textStyles = remember(fontScale, locales) { ScaledTextStyles(fontScale = fontScale, locales = locales) }
    val sheetScrim = if (theme == Theme.Dark) Scrims.sheetDark else Scrims.sheetLight
    MaterialTheme(colorScheme = palette.colorScheme(theme, sheetScrim), motionScheme = AppMotionScheme) {
        CompositionLocalProvider(
            LocalTheme provides theme,
            LocalAccent provides accent,
            LocalNameLocale provides nameLocale,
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

    /** The language names are hyphenated in, for `AppText`'s `nameLocale`; null for the app locale. */
    public val nameLocale: Locale?
        @Composable @ReadOnlyComposable
        get() = LocalNameLocale.current
}

private fun Palette.colorScheme(theme: Theme, scrim: Color): ColorScheme {
    val scheme = if (theme == Theme.Dark) darkColorScheme() else lightColorScheme()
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

internal val LocalTheme = staticCompositionLocalOf { Theme.Light }

private val LocalAccent = staticCompositionLocalOf { Accent.Lamp }

private val LocalNameLocale = staticCompositionLocalOf<Locale?> { null }

/** The value of the current theme. */
@Composable
@ReadOnlyComposable
internal fun <T> perTheme(light: T, dark: T): T = if (LocalTheme.current == Theme.Dark) dark else light
