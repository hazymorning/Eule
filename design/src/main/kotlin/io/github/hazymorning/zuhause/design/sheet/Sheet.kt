package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Zuhause
import kotlinx.coroutines.launch

/**
 * A modal bottom sheet holding a [SheetFrame]: it rises on a spring, follows a drag down and closes
 * on the close button, the scrim or Back, each calling [onDismiss] once it is gone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun Sheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    pin: Pin? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    val colours = Zuhause.colours
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // The sheet is a window of its own: the emulator scenarios find its controls only if it exposes their tags.
        modifier = modifier.semantics { testTagsAsResourceId = true },
        sheetState = state,
        shape = SheetShape,
        containerColor = colours.surface,
        contentColor = colours.ink,
        scrimColor = FixedColours.sheetScrim,
        dragHandle = null,
    ) {
        SheetFrame(
            title = title,
            subtitle = subtitle,
            pin = pin,
            onClose = { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() } },
            content = content,
        )
    }
}
