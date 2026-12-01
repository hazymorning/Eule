package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing

/**
 * A panel that rises over a screen (components 7.1), as tall as its content and at most the window
 * less `Sizes.sheetTopOffset`; longer content scrolls inside. The back gesture, a swipe down or a tap
 * on the scrim call [onDismiss]. Its content is one of the named sheets (`LightSheet`,
 * `CardEditSheet`, …).
 */
@Composable
public fun Sheet(onDismiss: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    SheetModal(onDismiss = onDismiss, modifier = modifier) { SheetBody(maxHeight = it, content = content) }
}

/**
 * A sheet that replaces itself in place (Card edit → room picker → new room): when [shown] changes,
 * the old content fades out, the new fades in and the height follows (foundations 12.5). It never
 * stacks a second sheet.
 */
@Composable
public fun <T> Sheet(
    shown: T,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    Sheet(onDismiss = onDismiss, modifier = modifier) {
        AnimatedContent(
            targetState = shown,
            transitionSpec = {
                fadeIn(Motion.fade()) togetherWith fadeOut(Motion.fade()) using
                    SizeTransform(clip = false) { _, _ -> Motion.sheet() }
            },
            label = "sheet",
        ) { page -> Column { content(page) } }
    }
}

/**
 * The modal around a sheet: Material's bottom sheet, fully expanded, in `surfaceSheet` with
 * `Radii.sheet` top corners, no elevation, the sheet scrim and our grip. [content] gets the most
 * its body may take below the grip.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SheetModal(onDismiss: () -> Unit, modifier: Modifier, content: @Composable (Dp) -> Unit) {
    val palette = AppTheme.palette
    val windowHeight =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        shape = sheetShape,
        containerColor = palette.surfaceSheet,
        contentColor = palette.onSurface,
        tonalElevation = 0.dp,
        scrimColor = Scrims.sheet,
        dragHandle = { SheetGrip() },
        contentWindowInsets = { WindowInsets(0) },
    ) {
        content(windowHeight - Sizes.sheetTopOffset - Sizes.sheetGripArea)
    }
}

/**
 * What a sheet shows below its grip: [content] with the screen margin at the sides and
 * `Spacing.sheetBottom` above the navigation bar, scrolling when taller than [maxHeight]. Buttons in
 * it take the sheet's fills.
 */
@Composable
internal fun SheetBody(maxHeight: Dp, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalControlLevel provides ControlLevel.Sheet) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .animateContentSize(Motion.sheet())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenMargin)
                .padding(bottom = Spacing.sheetBottom)
                .windowInsetsPadding(WindowInsets.navigationBars),
            content = content,
        )
    }
}

/** The grip at the top of every sheet: 40 × 4 dp in muted, centred in a 28 dp area. */
@Composable
internal fun SheetGrip() {
    val colour = AppTheme.palette.onSurfaceMuted.copy(alpha = Alphas.grip)
    Box(
        Modifier
            .fillMaxWidth()
            .height(Sizes.sheetGripArea)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(Sizes.sheetGrip).background(colour, RoundedCornerShape(Radii.full)))
    }
}

internal val sheetShape = RoundedCornerShape(topStart = Radii.sheet, topEnd = Radii.sheet)
