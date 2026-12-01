package io.github.hazymorning.zuhause.design.palette

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import io.github.hazymorning.zuhause.design.Alphas
import androidx.compose.ui.graphics.lerp as lerpColour

/**
 * The colour roles of one backdrop in one theme (foundations 9), derived by [paletteOf]. The accent
 * roles are the same in every palette of a theme; the warning roles are fixed.
 */
@Immutable
public data class Palette(
    // Backdrop roles, which change per room.
    public val backdropTop: Color,
    public val backdropBottom: Color,
    public val roomFaceStart: Color,
    public val roomFaceEnd: Color,
    public val surface: Color,
    public val surfacePressed: Color,
    public val surfaceSheet: Color,
    public val surfaceField: Color,
    public val surfaceDisabled: Color,
    public val onSurface: Color,
    public val onSurfaceMuted: Color,
    public val hairline: Color,
    public val outline: Color,
    public val coverBand: Color,
    public val handle: Color,
    // Accent roles, app-wide.
    public val lit: Color,
    public val litFill: Color,
    public val litPressed: Color,
    public val onLit: Color,
    public val accentOnLit: Color,
    public val action: Color,
    public val onAction: Color,
    public val selection: Color,
    public val holdTrack: Color,
    public val holdProgress: Color,
    public val holdTrackOnLit: Color,
    public val holdProgressOnLit: Color,
    internal val accentSwatches: List<Color>,
    // Disabled roles, while the connection is not Connected.
    public val litDisabled: Color,
    public val litFillDisabled: Color,
    public val onLitDisabled: Color,
    public val accentOnLitDisabled: Color,
    // Warning roles, fixed.
    public val warning: Color,
    public val warningOnLit: Color,
    public val warningSurface: Color,
    public val onWarningSurface: Color,
    public val warningOnImage: Color,
)

/** The colour of [accent]'s choice in the accent picker, solved against this palette's sheet. */
public fun Palette.accentSwatch(accent: Accent): Color = accentSwatches[accent.ordinal]

/**
 * The palette of [seed] in [theme] with [accent] (foundations 9.6.4, 9.6.5). [imageRange] is the
 * luminance range of a backdrop image under its wash floor and in its room-top text zone, which
 * `onSurfaceMuted` holds against as well; null for a generated backdrop. Cheap enough for the main
 * thread.
 */
public fun paletteOf(
    seed: Seed,
    theme: Theme,
    accent: Accent,
    imageRange: ClosedFloatingPointRange<Float>? = null,
): Palette {
    val backdrop = backdropRoles(seed = seed, theme = theme, imageRange = imageRange)
    val accentRoles =
        accentRoles(accent = accent, theme = theme, surface = backdrop.surface, coverBand = backdrop.coverBand)
    val warning = warningRoles(theme = theme, backdrop = backdrop, accent = accentRoles)
    val onSurface = Color(backdrop.onSurface)
    return Palette(
        backdropTop = Color(backdrop.backdropTop),
        backdropBottom = Color(backdrop.backdropBottom),
        roomFaceStart = Color(backdrop.roomFaceStart),
        roomFaceEnd = Color(backdrop.roomFaceEnd),
        surface = Color(backdrop.surface),
        surfacePressed = Color(backdrop.surfacePressed),
        surfaceSheet = Color(backdrop.surfaceSheet),
        surfaceField = Color(backdrop.surfaceField),
        surfaceDisabled = Color(backdrop.surfaceDisabled),
        onSurface = onSurface,
        onSurfaceMuted = Color(backdrop.onSurfaceMuted),
        hairline = onSurface.copy(alpha = if (theme == Theme.Light) Alphas.hairlineLight else Alphas.hairlineDark),
        outline = Color(backdrop.outline),
        coverBand = Color(backdrop.coverBand),
        handle = onSurface.copy(alpha = Alphas.handle),
        lit = Color(accentRoles.lit),
        litFill = Color(accentRoles.litFill),
        litPressed = Color(accentRoles.litPressed),
        onLit = Color(accentRoles.onLit),
        accentOnLit = Color(accentRoles.accentOnLit),
        action = Color(accentRoles.action),
        onAction = Color(accentRoles.onAction),
        selection = Color(accentRoles.action),
        holdTrack = Color(accentRoles.holdTrack),
        holdProgress = Color(accentRoles.holdProgress),
        holdTrackOnLit = Color(accentRoles.holdTrackOnLit),
        holdProgressOnLit = Color(accentRoles.holdProgressOnLit),
        accentSwatches =
        Accent.entries.map { choice ->
            Color(accentSwatch(accent = choice, theme = theme, surfaceSheet = backdrop.surfaceSheet))
        },
        litDisabled = Color(accentRoles.litDisabled),
        litFillDisabled = Color(accentRoles.litFillDisabled),
        onLitDisabled = Color(accentRoles.onLitDisabled),
        accentOnLitDisabled = Color(accentRoles.accentOnLitDisabled),
        warning = Color(warning.warning),
        warningOnLit = Color(warning.warningOnLit),
        warningSurface = Color(warning.warningSurface),
        onWarningSurface = Color(warning.onWarningSurface),
        warningOnImage = Color(WARNING_ON_IMAGE),
    )
}

/** Mixes every role in Oklab, as the room transition does from Home's palette to the room's. */
public fun lerp(start: Palette, stop: Palette, fraction: Float): Palette {
    fun mix(role: Palette.() -> Color) = lerpColour(start = start.role(), stop = stop.role(), fraction = fraction)
    return Palette(
        backdropTop = mix { backdropTop },
        backdropBottom = mix { backdropBottom },
        roomFaceStart = mix { roomFaceStart },
        roomFaceEnd = mix { roomFaceEnd },
        surface = mix { surface },
        surfacePressed = mix { surfacePressed },
        surfaceSheet = mix { surfaceSheet },
        surfaceField = mix { surfaceField },
        surfaceDisabled = mix { surfaceDisabled },
        onSurface = mix { onSurface },
        onSurfaceMuted = mix { onSurfaceMuted },
        hairline = mix { hairline },
        outline = mix { outline },
        coverBand = mix { coverBand },
        handle = mix { handle },
        lit = mix { lit },
        litFill = mix { litFill },
        litPressed = mix { litPressed },
        onLit = mix { onLit },
        accentOnLit = mix { accentOnLit },
        action = mix { action },
        onAction = mix { onAction },
        selection = mix { selection },
        holdTrack = mix { holdTrack },
        holdProgress = mix { holdProgress },
        holdTrackOnLit = mix { holdTrackOnLit },
        holdProgressOnLit = mix { holdProgressOnLit },
        accentSwatches = Accent.entries.map { accent -> mix { accentSwatch(accent) } },
        litDisabled = mix { litDisabled },
        litFillDisabled = mix { litFillDisabled },
        onLitDisabled = mix { onLitDisabled },
        accentOnLitDisabled = mix { accentOnLitDisabled },
        warning = mix { warning },
        warningOnLit = mix { warningOnLit },
        warningSurface = mix { warningSurface },
        onWarningSurface = mix { onWarningSurface },
        warningOnImage = mix { warningOnImage },
    )
}
