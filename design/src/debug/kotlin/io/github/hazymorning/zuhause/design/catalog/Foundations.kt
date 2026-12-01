package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.runtime.Composable

// Foundations show tokens, which do not change with the backdrop: one backdrop is enough.
private val foundationBackdrop = listOf(CatalogBackdrop.GeneratedNeutral)

internal val typeRamp =
    CatalogEntry(
        name = "typeRamp",
        states = mapOf("ramp" to @Composable { TypeRamp() }),
        backdrops = foundationBackdrop,
    )

internal val spacingScale =
    CatalogEntry(
        name = "spacing",
        states = mapOf("scale" to @Composable { SpacingScale() }),
        backdrops = foundationBackdrop,
    )

internal val radiusSet =
    CatalogEntry(
        name = "radii",
        states = mapOf("set" to @Composable { RadiusSet() }),
        backdrops = foundationBackdrop,
    )

internal val iconSet =
    CatalogEntry(
        name = "icons",
        states = mapOf("set" to @Composable { IconGrid() }, "sizes" to @Composable { IconSizeTable() }),
        backdrops = foundationBackdrop,
    )

internal val colourRoles =
    CatalogEntry(
        name = "colourRoles",
        states = mapOf("roles" to @Composable { ColourRoleList() }),
        backdrops = foundationBackdrop,
    )

internal val backdropSet =
    CatalogEntry(
        name = "backdrops",
        states = mapOf("set" to @Composable { BackdropGrid() }),
        backdrops = foundationBackdrop,
    )
