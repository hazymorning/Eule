package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Spacing

private const val COLUMNS = 3

@Composable
internal fun RadiusSet() {
    val radii =
        listOf(
            "card" to Radii.card,
            "roomCard" to Radii.roomCard,
            "roomTile" to Radii.roomTile,
            "sheet" to Radii.sheet,
            "slab" to Radii.slab,
            "field" to Radii.field,
            "artSmall" to Radii.artSmall,
            "artLarge" to Radii.artLarge,
            "artSheet" to Radii.artSheet,
            "silhouette" to Radii.silhouette,
            "button" to Radii.button,
            "buttonLarge" to Radii.buttonLarge,
        ).map { (name, radius) -> Triple(name, RoundedCornerShape(radius), radius.notation()) } +
            Triple("full", RoundedCornerShape(Radii.full), "50 %")
    val surface = AppTheme.palette.surface
    radii.chunked(COLUMNS).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
            row.forEach { (name, shape, value) ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                    Box(Modifier.size(Spacing.s24).background(surface, shape))
                    Note("$name · $value")
                }
            }
            repeat(COLUMNS - row.size) { Box(Modifier.weight(1f)) }
        }
    }
}
