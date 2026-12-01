package io.github.hazymorning.zuhause.design.palette

/** The roles that follow the seed (foundations 9.6.4), as 8-bit ARGB: all the prepare step needs. */
internal data class BackdropRoles(
    val backdropTop: Int,
    val backdropBottom: Int,
    val roomFaceStart: Int,
    val roomFaceEnd: Int,
    val surface: Int,
    val surfacePressed: Int,
    val surfaceSheet: Int,
    val surfaceField: Int,
    val surfaceDisabled: Int,
    val onSurface: Int,
    val onSurfaceMuted: Int,
    val outline: Int,
    val coverBand: Int,
)

/** The backdrop roles of [seed]; `onSurfaceMuted` also holds against [imageRange] when there is one. */
internal fun backdropRoles(seed: Seed, theme: Theme, imageRange: ClosedFloatingPointRange<Float>?): BackdropRoles {
    val context = ToneContext(theme = theme, scale = seed.chroma, hue = seed.hue)
    val backdropTop = backdropTopTone.colour(context)
    val backdropBottom = backdropBottomTone.colour(context)
    val roomFaceStart = roomFaceStartTone.colour(context)
    val roomFaceEnd = roomFaceEndTone.colour(context)
    val surface = surfaceTone.colour(context)
    val surfacePressed = surfacePressedTone.colour(context)
    val surfaceSheet = surfaceSheetTone.colour(context)
    val surfaceField = surfaceFieldTone.colour(context)
    val surfaceDisabled = surfaceDisabledTone.colour(context)
    val surfaces = listOf(surface, surfacePressed, surfaceSheet, surfaceField, surfaceDisabled)
    return BackdropRoles(
        backdropTop = backdropTop,
        backdropBottom = backdropBottom,
        roomFaceStart = roomFaceStart,
        roomFaceEnd = roomFaceEnd,
        surface = surface,
        surfacePressed = surfacePressed,
        surfaceSheet = surfaceSheet,
        surfaceField = surfaceField,
        surfaceDisabled = surfaceDisabled,
        onSurface = onSurfaceTone.colour(context),
        onSurfaceMuted =
        onSurfaceMutedTone.solved(
            context = context,
            backgrounds = surfaces + listOf(backdropTop, backdropBottom, roomFaceStart, roomFaceEnd),
            target = Contrast.text,
            range = imageRange,
        ),
        outline =
        outlineTone.solved(
            context = context,
            backgrounds = listOf(surface, surfaceSheet, surfaceField, backdropTop, backdropBottom),
            target = Contrast.nonText,
        ),
        // A fixed chroma at the seed's hue: the seed's chroma does not scale it.
        coverBand = coverBandTone.colour(ToneContext(theme = theme, scale = 1f, hue = seed.hue)),
    )
}

// The table of foundations 9.6.4; chroma is a multiple of the seed's chroma.
private val backdropTopTone =
    Tone(
        light = Shade(lightness = 0.935f, chroma = 0.55f),
        dark = Shade(lightness = 0.275f, chroma = 0.50f),
    )
private val backdropBottomTone =
    Tone(
        light = Shade(lightness = 0.90f, chroma = 0.75f),
        dark = Shade(lightness = 0.215f, chroma = 0.55f),
    )
private val surfaceTone =
    Tone(
        light = Shade(lightness = 0.85f, chroma = 0.70f),
        dark = Shade(lightness = 0.325f, chroma = 0.45f),
    )
private val surfacePressedTone =
    Tone(
        light = Shade(lightness = 0.805f, chroma = 0.75f),
        dark = Shade(lightness = 0.375f, chroma = 0.50f),
    )
private val surfaceSheetTone =
    Tone(
        light = Shade(lightness = 0.97f, chroma = 0.30f),
        dark = Shade(lightness = 0.255f, chroma = 0.40f),
    )
private val surfaceFieldTone =
    Tone(
        light = Shade(lightness = 0.915f, chroma = 0.45f),
        dark = Shade(lightness = 0.33f, chroma = 0.40f),
    )
private val surfaceDisabledTone =
    Tone(
        light = Shade(lightness = 0.875f, chroma = 0.35f),
        dark = Shade(lightness = 0.30f, chroma = 0.30f),
    )
private val roomFaceStartTone =
    Tone(
        light = Shade(lightness = 0.85f, chroma = 1.0f),
        dark = Shade(lightness = 0.43f, chroma = 0.85f),
    )
private val roomFaceEndTone =
    Tone(
        light = Shade(lightness = 0.79f, chroma = 1.1f),
        dark = Shade(lightness = 0.355f, chroma = 0.85f),
    )
private val onSurfaceTone =
    Tone(
        light = Shade(lightness = 0.20f, chroma = 0.5f, chromaLimit = 0.03f),
        dark = Shade(lightness = 0.97f, chroma = 0.3f, chromaLimit = 0.012f),
    )
private val onSurfaceMutedTone =
    Tone(
        light = Shade(lightness = 0.46f, chroma = 0.6f, chromaLimit = 0.03f, bound = 0.34f),
        dark = Shade(lightness = 0.80f, chroma = 0.4f, chromaLimit = 0.02f, bound = 0.88f),
    )
private val outlineTone =
    Tone(
        light = Shade(lightness = 0.60f, chroma = 0.3f),
        dark = Shade(lightness = 0.60f, chroma = 0.3f, bound = 1f),
    )
private val coverBandTone =
    Tone(
        light = Shade(lightness = 0.885f, chroma = 0.008f),
        dark = Shade(lightness = 0.84f, chroma = 0.008f),
    )
