package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.toSize
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.ScaledTextStyles
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.GeneratedBackdrop
import io.github.hazymorning.zuhause.design.component.HomeBackdrop
import io.github.hazymorning.zuhause.design.component.RoomBackdrop
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.design.palette.BackdropPlace
import io.github.hazymorning.zuhause.design.palette.Seed

/**
 * One state of a catalog entry on one backdrop, as tall as its content and as wide as the window,
 * in the backdrop's palette. The page stands for the window: an image backdrop is prepared for the
 * page's size and drawn as Home's soft layer under Home's wash, the lowest wash behind any control.
 * The render harness shows it inside `AppTheme`.
 */
@Composable
public fun CatalogPage(entry: CatalogEntry, state: String, backdrop: CatalogBackdrop, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    var size by remember { mutableStateOf(DpSize.Zero) }
    val prepared =
        remember(backdrop, size) {
            if (size == DpSize.Zero) null else backdrop.prepare(size, PAGE_PIXELS_PER_DP, BackdropPlace.Home)
        }
    // Until the page is measured, an image shows a neutral generated backdrop, as an image that is
    // still being prepared shows a generated one.
    val shown = prepared?.backdrop ?: Backdrop.Generated(Seed(hue = Seed.Home.hue, chroma = 0f))
    AppTheme(backdrop = shown) {
        val measure = Modifier.onSizeChanged { size = with(density) { it.toSize().toDpSize() } }
        Box(modifier.fillMaxWidth().then(measure)) {
            BackdropView(shown, BackdropPlace.Home, Modifier.matchParentSize())
            Column(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = Spacing.screenMargin, vertical = Spacing.s6),
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
            ) {
                Note("${entry.name} · $state · ${backdrop.key}")
                CompositionLocalProvider(LocalPageBackdrop provides PageBackdrop(backdrop, prepared)) {
                    entry.states.getValue(state)()
                }
            }
        }
    }
}

/** [backdrop] as Home or a room draws it. */
@Composable
internal fun BackdropView(backdrop: Backdrop, place: BackdropPlace, modifier: Modifier = Modifier) {
    when {
        backdrop !is BackdropImage -> GeneratedBackdrop(modifier)
        place == BackdropPlace.Home -> HomeBackdrop(backdrop, modifier)
        else -> RoomBackdrop(backdrop, isTopBarFilled = { false }, modifier = modifier)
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

// The annotations are English.
internal val annotationStyles = ScaledTextStyles(fontScale = 1f, locales = LocaleList("en"))

// A page shows an image only as its soft layer, so one pixel per dp is detail enough.
private const val PAGE_PIXELS_PER_DP = 1f
