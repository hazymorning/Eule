package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.palette.Accent
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.Seed

// Foundations show tokens, which do not change with the backdrop: the reference backdrop is enough.
private val foundationBackdrop = listOf(CatalogBackdrop.GeneratedSage)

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

internal val strokeSet =
    CatalogEntry(
        name = "strokes",
        states = mapOf("set" to @Composable { StrokeSet() }),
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
        states =
        mapOf(
            "backdropRoles" to @Composable { BackdropRoleList() },
            "accentRoles" to @Composable { AccentRoleList() },
            "warningRoles" to @Composable { WarningRoleList() },
        ),
        photos = true,
    )

// The accent roles barely depend on the backdrop: Home's own backdrop shows every accent.
internal val accents =
    CatalogEntry(
        name = "accents",
        states =
        Accent.entries.associate { accent ->
            accent.name.lowercase() to
                @Composable {
                    val backdrop = LocalPageBackdrop.current.prepared?.backdrop ?: Backdrop.Generated(Seed.Home)
                    AppTheme(backdrop = backdrop, accent = accent) { AccentRoleList() }
                }
        },
        backdrops = listOf(CatalogBackdrop.GeneratedHome),
    )

internal val backdrops =
    CatalogEntry(
        name = "backdrops",
        states =
        mapOf(
            "home" to @Composable { HomeFrame() },
            "room" to @Composable { RoomFrame("Living Room") },
            "roomLongName" to @Composable { RoomFrame("Living Room Floor Lamp by the Bookshelf X") },
            "roomFace" to @Composable { RoomFaceFrame() },
        ),
        photos = true,
    )

internal val backdropSet =
    CatalogEntry(
        name = "backdropSet",
        states = mapOf("set" to @Composable { BackdropGrid() }),
        backdrops = foundationBackdrop,
    )
