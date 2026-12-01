package io.github.hazymorning.zuhause.design.palette

/** Contrast targets and the solver's steps (foundations 9.6.1). Ratios are WCAG 2.2. */
public object Contrast {
    /** Text: the 4.5:1 of WCAG plus 0.1 for 8-bit rounding and blending. */
    public val text: Float = 4.6f

    /** Large text, essential icons, outlines and the hold track: 3:1 plus 0.1. */
    public val nonText: Float = 3.1f

    /** The lightness step of the role solver. */
    public val solverStep: Float = 0.005f

    /** Bisection steps of the chroma when a colour is brought into the sRGB gamut. */
    public val gamutSteps: Int = 24

    /** Bisection steps of the wash alpha over a backdrop image (foundations 9.6.6). */
    public val washSteps: Int = 12

    /** Bisection steps of the name veil's alpha during the room transition (foundations 12.4.3). */
    public val veilSteps: Int = 10

    /** A linear sRGB channel this far outside [0, 1] still counts as in gamut, against floating-point error. */
    public val gamutTolerance: Double = 1e-4

    /** The OKLCH chroma that 8-bit rounding alone can move; chroma comparisons between rounded colours allow it. */
    public val chromaRounding: Double = 0.002
}

/** WCAG 2.2 relative luminance of an opaque sRGB colour. */
internal fun luminance(argb: Int): Double =
    RED_WEIGHT * linear(red(argb)) + GREEN_WEIGHT * linear(green(argb)) + BLUE_WEIGHT * linear(blue(argb))

internal fun contrastOfLuminance(first: Double, second: Double): Double =
    (maxOf(a = first, b = second) + FLARE) / (minOf(a = first, b = second) + FLARE)

internal fun contrast(first: Int, second: Int): Double =
    contrastOfLuminance(first = luminance(first), second = luminance(second))

/** The lowest contrast of [luminance] against any luminance in [range]. */
internal fun contrastAgainst(luminance: Double, range: ClosedFloatingPointRange<Float>): Double =
    when {
        luminance < range.start -> contrastOfLuminance(first = luminance, second = range.start.toDouble())
        luminance > range.endInclusive -> contrastOfLuminance(first = luminance, second = range.endInclusive.toDouble())
        else -> 1.0
    }

/**
 * Moves the lightness of [solve] from its start by `Contrast.solverStep` towards its bound until
 * the colour holds [target] against every one of [backgrounds] and every luminance in [range].
 */
internal fun solveLightness(
    solve: Solve,
    backgrounds: List<Int>,
    target: Float,
    range: ClosedFloatingPointRange<Float>? = null,
): Int {
    val step = if (solve.bound < solve.start) -Contrast.solverStep else Contrast.solverStep
    var count = 0
    while (true) {
        val lightness = solve.start + step * count
        val colour = oklch(lightness = lightness, chroma = solve.chroma, hue = solve.hue)
        val atBound = (solve.bound - lightness) / step < BOUND_TOLERANCE
        val y = luminance(colour)
        val holds =
            backgrounds.all { contrastOfLuminance(first = y, second = luminance(it)) >= target } &&
                (range == null || contrastAgainst(luminance = y, range = range) >= target)
        if (holds || atBound) return colour
        count++
    }
}

internal const val RED_WEIGHT = 0.2126
internal const val GREEN_WEIGHT = 0.7152
internal const val BLUE_WEIGHT = 0.0722
private const val FLARE = 0.05

// Less than a thousandth of a step from the bound counts as at the bound, against float error.
private const val BOUND_TOLERANCE = 1e-3f
