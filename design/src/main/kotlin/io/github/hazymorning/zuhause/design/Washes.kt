package io.github.hazymorning.zuhause.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

/**
 * The wash over a backdrop image (foundations 8.4, 8.5): the floors of its alpha over the soft layer,
 * linear from top to bottom, and the wash ramp over the sharp top of a room.
 */
public object Washes {
    internal val roomTopLight = 0.76f
    internal val roomTopDark = 0.80f
    internal val roomBottomLight = 0.82f
    internal val roomBottomDark = 0.82f
    internal val homeTopLight = 0.60f
    internal val homeTopDark = 0.62f
    internal val homeBottomLight = 0.70f
    internal val homeBottomDark = 0.70f

    /** Floor of the wash alpha at the top of a room's soft layer. */
    public val roomTop: Float
        @Composable @ReadOnlyComposable
        get() = perTheme(light = roomTopLight, dark = roomTopDark)

    /** Floor at the bottom of a room's soft layer. */
    public val roomBottom: Float
        @Composable @ReadOnlyComposable
        get() = perTheme(light = roomBottomLight, dark = roomBottomDark)

    public val homeTop: Float
        @Composable @ReadOnlyComposable
        get() = perTheme(light = homeTopLight, dark = homeTopDark)

    public val homeBottom: Float
        @Composable @ReadOnlyComposable
        get() = perTheme(light = homeBottomLight, dark = homeBottomDark)

    /** The wash ramp fades in over the sharp top of a room from this fraction of `Scrims.roomTopHeight`. */
    public val roomTopRampStart: Float = 0.28f

    /** The wash ramp reaches its solved end alpha here and stays flat after it. */
    public val roomTopRampEnd: Float = 0.62f

    /** The step of the upward search for the ramp's solved end alpha. */
    public val roomTopRampStep: Float = 0.01f
}
