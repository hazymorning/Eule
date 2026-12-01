package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.hazymorning.zuhause.design.component.LocalNotConnected
import io.github.hazymorning.zuhause.design.component.rememberCardMessage

/** [content] as a details sheet draws its controls while the connection is not Connected (components 8.4). */
@Composable
internal fun NotConnectedHost(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalNotConnected provides rememberCardMessage(), content = content)
}
