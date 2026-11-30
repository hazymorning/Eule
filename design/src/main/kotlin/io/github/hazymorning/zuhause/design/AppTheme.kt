package io.github.hazymorning.zuhause.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.hazymorning.zuhause.design.palette.Palette
import io.github.hazymorning.zuhause.design.palette.darkPalette
import io.github.hazymorning.zuhause.design.palette.lightPalette

@Composable
public fun AppTheme(content: @Composable () -> Unit) {
    val palette = if (isSystemInDarkTheme()) darkPalette else lightPalette
    CompositionLocalProvider(LocalPalette provides palette, content = content)
}

public object AppTheme {
    public val palette: Palette
        @Composable
        @ReadOnlyComposable
        get() = LocalPalette.current
}

private val LocalPalette = staticCompositionLocalOf<Palette> { error("AppTheme is missing") }
