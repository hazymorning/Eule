package io.github.hazymorning.zuhause

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.navigation.BarOverlay
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A sub view: its sections scroll under the frosted [header], which stays at the top. [contentPadding] keeps the
 * last section clear of what floats at the bottom. On a tab, a tap on the tab takes it back to the top.
 *
 * The header is a slot like any other; the list's items are the trailing lambda, as LazyColumn has them.
 */
@Suppress("ComposableLambdaParameterNaming", "ComposableLambdaParameterPosition")
@Composable
fun HeaderList(
    header: @Composable () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    val list = rememberLazyListState()
    ScrollsToTop(list)
    BarOverlay(bar = header, modifier = modifier.fillMaxSize().background(Zuhause.colours.canvas)) { padding ->
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            contentPadding =
            PaddingValues(
                top = padding.calculateTopPadding() + Spacing.section,
                bottom = contentPadding.calculateBottomPadding() + Spacing.section,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
            content = content,
        )
    }
}
