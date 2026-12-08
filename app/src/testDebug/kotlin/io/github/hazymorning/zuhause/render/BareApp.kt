package io.github.hazymorning.zuhause.render

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.AppState

/**
 * An app that is never started, which holds [state] and sends nothing, for a specimen that shows a page of the app's
 * own. It keeps its files where the test's application keeps them, so that a block that reads a file of its own, such
 * as the hints' row in Settings, finds none rather than no place for it.
 */
@Composable
internal fun rememberBareApp(state: AppState): App {
    val context = LocalContext.current.applicationContext
    return remember(state, context) {
        App().apply {
            attachBaseContext.invoke(this, context)
            reduce { state }
        }
    }
}

// The hook through which Android gives an application its context, which only Android calls.
private val attachBaseContext =
    ContextWrapper::class.java.getDeclaredMethod("attachBaseContext", Context::class.java).apply { isAccessible = true }
