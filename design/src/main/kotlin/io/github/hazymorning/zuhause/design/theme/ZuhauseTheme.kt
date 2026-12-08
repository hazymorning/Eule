package io.github.hazymorning.zuhause.design.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp

/**
 * Provides the colours of the system theme with [accent], the type scale and the [corners]. The density follows
 * the phone again, font scale included, also where an outer theme had fixed the font scale at 1.
 * A theme inside another keeps the outer one's accent and corners unless given its own.
 */
@Composable
public fun ZuhauseTheme(
    accent: Accent = LocalAccent.current,
    isDark: Boolean = isSystemInDarkTheme(),
    corners: Corners = LocalCorners.current,
    content: @Composable () -> Unit,
) {
    val colours = remember(isDark, accent) { Colours.forTheme(isDark = isDark, accent = accent) }
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = remember(configuration) { Density(context) }
    val selection =
        remember(colours) {
            TextSelectionColors(
                handleColor = colours.accent,
                backgroundColor = colours.accent.copy(alpha = Alphas.textSelection),
            )
        }
    CompositionLocalProvider(
        LocalColours provides colours,
        LocalAccent provides accent,
        LocalCorners provides corners,
        LocalDensity provides density,
        LocalTextSelectionColors provides selection,
        content = content,
    )
}

public object Zuhause {
    public val colours: Colours
        @Composable @ReadOnlyComposable
        get() = LocalColours.current

    /** The accent of the theme around: the one chosen in Settings, or the one a player has taken from its cover. */
    public val accent: Accent
        @Composable @ReadOnlyComposable
        get() = LocalAccent.current

    /**
     * The face of a control where it lies: [Colours.control] on the page and on a tile that is off, and
     * [Colours.controlOnSurface] on a face that is on or floats over the content ([OnSurface]), such as a sheet.
     */
    public val controlFace: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsOnSurface.current) colours.controlOnSurface else colours.control

    /**
     * Whether what is drawn lies on a face that is on or floats over the content ([OnSurface]), such as a sheet, where
     * nothing is lifted further: a block there lies flat ([block]).
     */
    public val isOnSurface: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalIsOnSurface.current

    /**
     * The face of a tile or card that is on where it lies: [Colours.surfaceOn], raised off the page; on a sheet
     * ([OnSurface]), where it lies flat, the page's tone in the light theme, as the sheet itself is that white.
     */
    public val onFace: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsOnSurface.current && !colours.isDark) colours.bg else colours.surfaceOn

    /**
     * The corner of a block where it lies, such as a group of rows, a button across the width or a camera's still: a
     * card's on a page ([Radii.card]), and a control's in a sheet ([InSheet]), where it stands the sheet's margin in
     * from its edge as the close button does, so that its corner runs parallel to the sheet's.
     */
    public val blockCorner: Dp
        @Composable @ReadOnlyComposable
        get() = if (LocalIsInSheet.current) Radii.control else Radii.card

    public val type: TextStyles = TextStyles
}

/**
 * Lays [content] on a face that is on or floats over the content, such as a sheet, the docked player or a tile that is
 * on, while [isOn]; its controls take [Colours.controlOnSurface] there ([Zuhause.controlFace]).
 */
@Composable
public fun OnSurface(isOn: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalIsOnSurface provides isOn, content = content)
}

/** Lays [content] in a sheet, where a block has a control's corners ([Zuhause.blockCorner]). */
@Composable
internal fun InSheet(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalIsInSheet provides true, content = content)
}

private val LocalColours = staticCompositionLocalOf { Colours.forTheme(isDark = false, accent = Accent.Default) }

private val LocalAccent = staticCompositionLocalOf { Accent.Default }

private val LocalIsOnSurface = compositionLocalOf { false }

private val LocalIsInSheet = staticCompositionLocalOf { false }
