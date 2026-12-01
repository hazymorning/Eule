package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.runtime.Composable

/**
 * One component (or foundation) in the catalog: each state draws it in every size the state needs,
 * and the catalog repeats every state on each of [backdrops], in both themes, at every font scale and
 * phone the render harness asks for.
 */
public data class CatalogEntry(
    public val name: String,
    public val states: Map<String, @Composable () -> Unit>,
    public val backdrops: List<CatalogBackdrop> = CatalogBackdrop.entries,
    /** Also on the photo backdrops the render harness is given, which the palette entries need. */
    public val photos: Boolean = false,
)
