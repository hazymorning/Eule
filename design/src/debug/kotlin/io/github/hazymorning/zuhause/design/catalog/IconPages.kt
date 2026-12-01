package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.component.Icon

private const val COLUMNS = 2

// Every icon_<name> drawable of :design by name, found by reflection so that a new icon shows up here.
private val icons: List<Pair<String, Int>> =
    R.drawable::class.java.fields
        .asSequence()
        .filter { it.name.startsWith("icon_") && !it.name.startsWith("icon_launcher") }
        .map { it.name.removePrefix("icon_") to it.getInt(null) }
        .sortedBy { it.first }
        .toList()

@Composable
internal fun IconGrid() {
    val onSurface = AppTheme.palette.onSurface
    Note("${icons.size} icons · IconSizes.card · Strokes.icon ${Strokes.icon.value.notation(digits = 2)} dp")
    icons.chunked(COLUMNS).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            row.forEach { (name, icon) ->
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon = icon, size = IconSizes.card, colour = onSurface, description = null)
                    Note(name, maxLines = 1)
                }
            }
            repeat(COLUMNS - row.size) { Box(Modifier.weight(1f)) }
        }
    }
}

@Composable
internal fun IconSizeTable() {
    val sizes =
        listOf(
            "ring" to IconSizes.ring,
            "inline" to IconSizes.inline,
            "card" to IconSizes.card,
            "wide" to IconSizes.wide,
            "large" to IconSizes.large,
            "empty" to IconSizes.empty,
        )
    val samples =
        listOf(
            R.drawable.icon_light_ceiling,
            R.drawable.icon_warning,
            R.drawable.icon_chevron,
            R.drawable.icon_weather_partly_cloudy,
            R.drawable.icon_lock_closed,
            R.drawable.icon_settings,
        )
    val palette = AppTheme.palette
    sizes.forEach { (name, size) ->
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
            Note("$name · ${size.notation()}")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                samples.forEach { Icon(icon = it, size = size, colour = palette.onSurface, description = null) }
            }
        }
    }
    Note("On lit and on surface, at IconSizes.wide")
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        listOf(palette.lit to palette.accentOnLit, palette.surface to palette.onSurface).forEach { (fill, tint) ->
            Box(
                Modifier.size(Spacing.s16).background(fill, RoundedCornerShape(Radii.card)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon = R.drawable.icon_light_ceiling, size = IconSizes.wide, colour = tint, description = null)
            }
        }
    }
}
