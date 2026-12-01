package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.palette.BackdropPlace

private const val COLUMNS = 2

/** Every catalog backdrop as a tile of Home's backdrop, each in its own palette. */
@Composable
internal fun BackdropGrid() {
    CatalogBackdrop.entries.chunked(COLUMNS).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
            row.forEach { backdrop -> BackdropTile(backdrop, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun BackdropTile(backdrop: CatalogBackdrop, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.height(tileHeight)) {
        val window = DpSize(width = maxWidth, height = tileHeight)
        val prepared =
            remember(backdrop, window) {
                backdrop.prepare(window = window, pixelsPerDp = 1f, place = BackdropPlace.Home)
            }
        AppTheme(backdrop = prepared.backdrop) {
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.BottomStart) {
                BackdropView(prepared.backdrop, BackdropPlace.Home, Modifier.matchParentSize())
                Note(backdrop.key, Modifier.padding(Spacing.s2))
            }
        }
    }
}

private val tileHeight = Spacing.s24 + Spacing.s16
