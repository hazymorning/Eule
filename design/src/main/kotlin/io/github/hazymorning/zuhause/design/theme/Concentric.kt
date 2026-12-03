package io.github.hazymorning.zuhause.design.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp

/**
 * Draws [content] inside a rounded shape of [radius] whose content starts [inset] in from its edge, so that what is
 * rounded in it can follow its corner with [concentric].
 */
@Composable
public fun Enclosed(radius: Dp, inset: Dp, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalEnclosure provides Enclosure(radius, inset), content = content)
}

/**
 * The radius of a rounded shape whose own radius is [own], inside the rounded shape [Enclosed] gives: the outer radius
 * less the inset between them, so that its corner runs parallel to the outer one around the same centre, as long as
 * that is at least [own]. Where the inset takes up most of the outer radius, the difference would leave a corner far
 * sharper than the shape's own, such as 14 dp for a block 20 dp into a sheet of 34 dp, and the shape keeps [own]: the
 * minimum of Apple's concentric corners, set to the shape's own radius. On the page nothing holds the shape, and it
 * keeps [own]. Circles and capsules keep their shape, as their radius is half their height.
 */
@Composable
@ReadOnlyComposable
public fun concentric(own: Dp): Dp {
    val around = LocalEnclosure.current ?: return own
    return maxOf(around.radius - around.inset, own)
}

// The rounded shape around what is drawn now, as [Enclosed] gave it.
@Immutable
private class Enclosure(val radius: Dp, val inset: Dp)

private val LocalEnclosure = staticCompositionLocalOf<Enclosure?> { null }
