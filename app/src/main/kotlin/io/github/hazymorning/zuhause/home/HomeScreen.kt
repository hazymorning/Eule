package io.github.hazymorning.zuhause.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.TextStyles

@Composable
fun HomeScreen(homeName: String?, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxSize().background(AppTheme.palette.surface).safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        if (homeName != null) {
            val onSurface = AppTheme.palette.onSurface
            BasicText(homeName, style = TextStyles.body, color = { onSurface })
        }
    }
}
