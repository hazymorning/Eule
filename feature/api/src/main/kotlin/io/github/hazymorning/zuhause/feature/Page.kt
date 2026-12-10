package io.github.hazymorning.zuhause.feature

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.KSerializer
import kotlin.reflect.KClass

/**
 * A page a step down that a block adds ([Feature.pages]), under keys of [type], which [serializer] keeps across the
 * process's death. It slides in over its tab as the app's own pages a step down do, and as they do it goes back on a
 * pull down, a list of the design's that closes; [content] shows it for its key.
 */
public class Page<K : NavKey>(
    public val type: KClass<K>,
    public val serializer: KSerializer<K>,
    public val content: @Composable (key: K, host: Host, pages: Pages) -> Unit,
)

/** The pages over the tabs as a block reaches them: [open] puts one on top, [close] takes one away. */
public interface Pages {
    public fun open(key: NavKey)

    public fun close(key: NavKey)
}
