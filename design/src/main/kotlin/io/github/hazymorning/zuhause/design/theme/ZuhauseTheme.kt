package io.github.hazymorning.zuhause.design.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/**
 * Provides the colours of the system theme with [accent] and the type scale. The density follows
 * the phone again, font scale included, also where an outer theme had fixed the font scale at 1.
 * A theme inside another keeps the outer one's accent unless given its own. Material's sheet moves
 * on [SheetMotion].
 */
@Composable
public fun ZuhauseTheme(
    accent: Accent = LocalAccent.current,
    isDark: Boolean = isSystemInDarkTheme(),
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
    MaterialTheme(motionScheme = SheetMotion) {
        CompositionLocalProvider(
            LocalColours provides colours,
            LocalAccent provides accent,
            LocalDensity provides density,
            LocalTextSelectionColors provides selection,
            content = content,
        )
    }
}

public object Zuhause {
    public val colours: Colours
        @Composable @ReadOnlyComposable
        get() = LocalColours.current

    public val type: TextStyles = TextStyles
}

private val LocalColours = staticCompositionLocalOf { Colours.forTheme(isDark = false, accent = Accent.NordicMoss) }

private val LocalAccent = staticCompositionLocalOf { Accent.NordicMoss }
