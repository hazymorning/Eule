package io.github.hazymorning.zuhause.design.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * What the screens draw, kept for a face that floats over them to show through itself, blurred, as the docked player
 * does: the screens draw into it by [backdropSource], and the face shows the part that lies under it by
 * [translucentFace]. What the screens draw is kept by reference, not copied, so the face follows them as they scroll.
 */
@Stable
public class Backdrop internal constructor(internal val layer: GraphicsLayer) {
    internal var origin: Offset by mutableStateOf(Offset.Zero)

    // How high the face that shows the screens through itself stands as it shows, in pixels: none while none does.
    internal var seeThrough: Int by mutableIntStateOf(0)

    // How far the sheet open over the screens sets them back, from 0 to 1, read where they draw, so that they follow
    // it frame by frame without composing anew: as far as the sheet is there, less as it is pulled away.
    internal var sheetDepth: () -> Float by mutableStateOf(NoSheet)
}

private val NoSheet: () -> Float = { 0f }

/**
 * Sets what it holds, the screens with their bars, back behind a sheet open over them ([LocalBackdrop]): blurred as
 * far as the sheet is there, so that the sheet stands alone in sharp focus, and sharp again as it is pulled away or
 * closes. From Android 12 on; elsewhere the sheet's scrim alone sets them back.
 */
public fun Modifier.behindSheets(backdrop: Backdrop): Modifier =
    graphicsLayer {
        val radius = backdrop.sheetDepth() * SHEET_BLUR.toPx()
        renderEffect = if (radius < MIN_BLUR) null else BlurEffect(radius, radius, TileMode.Clamp)
    }

/** The sheet whose [depth] the screens under it follow ([behindSheets]) while it is composed, none after it. */
@Composable
internal fun SheetDepth(depth: () -> Float) {
    val backdrop = LocalBackdrop.current ?: return
    DisposableEffect(backdrop, depth) {
        backdrop.sheetDepth = depth
        onDispose { if (backdrop.sheetDepth === depth) backdrop.sheetDepth = NoSheet }
    }
}

/** A [Backdrop] for the screens under the bars, kept while the composition lasts. */
@Composable
public fun rememberBackdrop(): Backdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { Backdrop(layer) }
}

/** The screens' [Backdrop], where a face over them may show them blurred; null where none is kept. */
public val LocalBackdrop: ProvidableCompositionLocal<Backdrop?> = staticCompositionLocalOf { null }

/** Draws what it holds as ever, and keeps it in [backdrop] for a face over it to show. */
public fun Modifier.backdropSource(backdrop: Backdrop): Modifier =
    onGloballyPositioned { backdrop.origin = it.positionInRoot() }
        .drawWithContent {
            backdrop.layer.record { this@drawWithContent.drawContent() }
            drawLayer(backdrop.layer)
        }

/**
 * A face of [tone], [opacity] of it the tone, through which what lies under it shows blurred, where the screens keep a
 * [LocalBackdrop] and the system can blur, from Android 12 on; the screens then keep what scrolls in sight under it
 * ([seeThroughHeight]). Elsewhere the face is the tone alone, solid: what lay under it sharp would fight with the
 * face's own words.
 */
@Composable
public fun Modifier.translucentFace(tone: Color, opacity: Float): Modifier {
    val backdrop = LocalBackdrop.current
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return background(tone)
    val blurred = rememberGraphicsLayer()
    var origin by remember { mutableStateOf(Offset.Zero) }
    val radius = with(LocalDensity.current) { BLUR.toPx() }
    DisposableEffect(backdrop) { onDispose { backdrop.seeThrough = 0 } }
    return onGloballyPositioned { coordinates ->
        origin = coordinates.positionInRoot()
        // As much of the face as shows, as it grows out of the dock or sinks back into it.
        backdrop.seeThrough = coordinates.boundsInRoot().height.roundToInt()
    }
        .drawBehind {
            // What lies around the face is blurred in too, so that its edges blur as its middle does.
            val margin = ceil(radius * 2)
            val shift = origin - backdrop.origin
            blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            blurred.record(IntSize(ceil(size.width + 2 * margin).toInt(), ceil(size.height + 2 * margin).toInt())) {
                translate(left = margin - shift.x, top = margin - shift.y) { drawLayer(backdrop.layer) }
            }
            clipRect { translate(left = -margin, top = -margin) { drawLayer(blurred) } }
            drawRect(tone.copy(alpha = opacity))
        }
}

/**
 * How high the face over the screens' foot that shows them through itself stands as it shows ([translucentFace]), such
 * as the docked player: a list that fades out above what covers its foot keeps what scrolls in sight this much lower,
 * under that face. None where no such face shows.
 */
@Composable
public fun seeThroughHeight(): Dp {
    val backdrop = LocalBackdrop.current ?: return 0.dp
    return with(LocalDensity.current) { backdrop.seeThrough.toDp() }
}

// How far what lies under a translucent face blurs.
private val BLUR = 24.dp

// How far the screens blur behind a sheet that is all there: their shapes and colours stay, their words do not.
private val SHEET_BLUR = 18.dp

// Under this radius in pixels a blur would only soften the screens, so they stay as they are.
private const val MIN_BLUR = 0.5f
