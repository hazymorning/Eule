package io.github.hazymorning.zuhause.feature

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.cardShowing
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

/**
 * A sheet that a block adds ([Feature.sheets]), under keys of [type], which [serializer] keeps across the process's
 * death. It opens over the screen in view as the app's own sheets do, in place of any other ([Pages.sheet]); [content]
 * shows it for its key as a sheet of the design, which calls `onClose` once it is gone.
 */
public class BlockSheet<K : NavKey>(
    public val type: KClass<K>,
    public val serializer: KSerializer<K>,
    public val content: @Composable (key: K, host: Host, pages: Pages, onClose: () -> Unit) -> Unit,
)

/**
 * The pages over the tabs as a block reaches them, [open] putting one on top and [close] taking one away; and the
 * sheets, which open over the screen in view one at a time, each in place of the one before: the app's own and the
 * blocks'.
 */
public interface Pages {
    public fun open(key: NavKey)

    public fun close(key: NavKey)

    /** Opens the sheet of [card], as a tap on it does; [cardShowing] finds the card that tells of a control. */
    public fun details(card: CardKey)

    /** Opens the weather's sheet: now, the hours ahead and the days ahead. */
    public fun weather()

    /** Opens the sheet of a block that [key] is a key of ([Feature.sheets]). */
    public fun sheet(key: NavKey)
}
