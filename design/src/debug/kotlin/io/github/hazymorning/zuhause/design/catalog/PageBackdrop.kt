package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.runtime.staticCompositionLocalOf

/** The backdrop of the catalog page a state is drawn on, and what its prepare step found. */
internal data class PageBackdrop(val backdrop: CatalogBackdrop, val prepared: PreparedBackdrop?)

internal val LocalPageBackdrop = staticCompositionLocalOf<PageBackdrop> { error("Outside a catalog page") }
