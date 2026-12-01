package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * A sheet whose top edge stays `Sizes.sheetTopOffset` below the window top (components 7.2), for Add
 * card and the crop. Its content ([AddCardSheet], [CropSheet]) holds a fixed head with a close
 * button and scrolls itself under it.
 */
@Composable
public fun FullHeightSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    SheetModal(
        onDismiss = onDismiss,
        modifier = modifier,
    ) { height -> FullHeightBody(height = height, content = content) }
}

/** The body of a full-height sheet: [height] high, the screen margin at the sides. */
@Composable
internal fun FullHeightBody(height: Dp, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalControlLevel provides ControlLevel.Sheet) {
        Column(
            Modifier
                .fillMaxWidth()
                .height(height)
                .padding(horizontal = Spacing.screenMargin)
                .windowInsetsPadding(WindowInsets.navigationBars),
            content = content,
        )
    }
}

/** The fixed head of a full-height sheet: [title] over an optional [subLine], and a close button. */
@Composable
internal fun FullHeightHead(title: String, subLine: String?, onClose: () -> Unit) {
    val palette = AppTheme.palette
    Row(Modifier.fillMaxWidth().padding(bottom = Spacing.s2), verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {
                    heading()
                    paneTitle = title
                },
        ) {
            AppText(text = title, style = TextStyles.headingS, colour = palette.onSurface, maxLines = 2)
            if (subLine != null) {
                AppText(text = subLine, style = TextStyles.support, colour = palette.onSurfaceMuted, maxLines = 1)
            }
        }
        Spacer(Modifier.width(Spacing.s2))
        IconButton(
            icon = R.drawable.icon_close,
            description = stringResource(R.string.app_close_description),
            onTap = onClose,
            hasDisc = true,
        )
    }
}
