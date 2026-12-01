package io.github.hazymorning.zuhause.design.palette

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The colour roles of one backdrop in one theme (foundations 9). The accent roles are the same in
 * every palette of a theme; the warning roles are fixed.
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
