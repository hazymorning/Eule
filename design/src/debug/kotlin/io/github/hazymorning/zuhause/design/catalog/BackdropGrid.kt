package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Spacing

private const val COLUMNS = 2

@Composable
internal fun BackdropGrid() {
    val palette = AppTheme.palette
    CatalogBackdrop.entries.chunked(COLUMNS).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
            row.forEach { backdrop ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(Spacing.s24 + Spacing.s16)
                            .drawBehind { backdrop.draw(this, palette) },
                    )
                    Note(backdrop.key)
                }
            }
        }
    }
}
