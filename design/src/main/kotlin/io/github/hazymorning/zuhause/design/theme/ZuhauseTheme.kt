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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
     * How far the words of a control or a row stand in from its edges: a surface's inset ([Spacing.inset]) on the page,
     * and on a sheet ([InSheet]) its own ([Spacing.sheetInset]), so that they start on the sheet's content line, one
     * line with its title.
     */
    public val inset: Dp
        @Composable @ReadOnlyComposable
        get() = if (LocalIsInSheet.current) Spacing.sheetInset else Spacing.inset

    /**
     * How far words of their own, such as a group's name, a message or a caption, stand in from the margin: not at all
     * on the page, and on a sheet ([InSheet]) as far as the words of its controls ([Spacing.sheetInset]), so that they
     * start on its content line too.
     */
    public val indent: Dp
        @Composable @ReadOnlyComposable
        get() = if (LocalIsInSheet.current) Spacing.sheetInset else 0.dp

    /**
     * The words that name a row, such as a speaker or a server: a heading's on the page, where a name heads its row,
     * and on a sheet ([InSheet]) those of running text, as every word under a sheet's title is, so that its title alone
     * stands strong and the names of its rows stand in one weight.
     */
    public val rowName: TextStyle
        @Composable @ReadOnlyComposable
        get() = if (LocalIsInSheet.current) type.body else type.heading

    public val type: TextStyles = TextStyles
}

/**
 * Lays [content] on a sheet, whose words all start on one line, its content line, [Spacing.sheetInset] in from its
 * margin ([Zuhause.inset], [Zuhause.indent]).
 */
@Composable
public fun InSheet(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalIsInSheet provides true, content = content)
}

/**
 * Lays [content] on a face that is on or floats over the content, such as a sheet, the docked player or a tile that is
 * on, while [isOn]; its controls take [Colours.controlOnSurface] there ([Zuhause.controlFace]).
 */
@Composable
public fun OnSurface(isOn: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalIsOnSurface provides isOn, content = content)
}

private val LocalColours = staticCompositionLocalOf { Colours.forTheme(isDark = false, accent = Accent.Default) }

private val LocalAccent = staticCompositionLocalOf { Accent.Default }

private val LocalIsOnSurface = compositionLocalOf { false }

private val LocalIsInSheet = staticCompositionLocalOf { false }
