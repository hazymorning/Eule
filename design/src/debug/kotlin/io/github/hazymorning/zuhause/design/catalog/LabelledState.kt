package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.runtime.Composable

/** One labelled state of a component on a catalog page. */
internal data class LabelledState(val label: String, val content: @Composable () -> Unit)
