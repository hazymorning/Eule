package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.AppState

/**
 * An app that is never started, which holds [state] and sends nothing, for a specimen that shows a page of the app's
 * own.
 */
@Composable
internal fun rememberBareApp(state: AppState): App = remember(state) { App().apply { reduce { state } } }
