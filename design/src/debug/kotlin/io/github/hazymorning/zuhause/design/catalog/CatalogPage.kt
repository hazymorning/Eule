package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.style.TextOverflow
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.ScaledTextStyles
import io.github.hazymorning.zuhause.design.Spacing

/**
 * One state of a catalog entry on one backdrop, as tall as its content and as wide as the window.
 * The render harness shows it inside `AppTheme`.
 */
@Composable
public fun CatalogPage(entry: CatalogEntry, state: String, backdrop: CatalogBackdrop, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind { backdrop.draw(this, palette) }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = Spacing.screenMargin, vertical = Spacing.s6),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        Note("${entry.name} · $state · ${backdrop.key}")
        entry.states.getValue(state)()
    }
}

/**
 * A catalog annotation: a token's name and value. Annotations keep font scale 1, so that a page
 * scales only what it shows and stays short at font scale 2.
 */
@Composable
internal fun Note(text: String, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    val muted = AppTheme.palette.onSurfaceMuted
    BasicText(
        text = text,
        modifier = modifier,
        style = annotationStyles.small,
        color = { muted },
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

private val annotationStyles = ScaledTextStyles(fontScale = 1f)
