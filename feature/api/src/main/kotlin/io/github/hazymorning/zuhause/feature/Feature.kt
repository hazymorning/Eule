package io.github.hazymorning.zuhause.feature

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.layout.LayoutChange

/**
 * A building block of the app, such as the bundles of speakers: what it adds to the app's places, each of them nothing
 * unless it says otherwise. The app holds its blocks in one list and shows each block's part where it belongs, in the
 * order of that list where several have one. A block knows the home, its layout and the design, and the app only as
 * the [Host] it is given; it never knows another block.
 */
public interface Feature {
    /**
     * How the block shows the client's home everywhere, as the user's [changes] to the layout say, such as a bundle of
     * players standing in for its members; null leaves the home as it is.
     */
    public fun view(changes: List<LayoutChange>): HomeView? = null

    /** The pages a step down that the block adds, each under a type of key of its own. */
    public val pages: List<Page<*>> get() = emptyList()

    /** The sheets that the block adds, each under a type of key of its own. */
    public val sheets: List<BlockSheet<*>> get() = emptyList()

    /** Its row among those of Settings that set the app up, which opens its page. */
    public val setUp: Slot? get() = null

    /**
     * What it shows at the end of Home's head, beside the home's name and the day, such as what is going on now; Home
     * shows the first block's that has one.
     */
    public val homeHead: Slot? get() = null

    /**
     * Its rows in a player's edit sheet, among those that hold everywhere, such as one that opens its page for that
     * player; none where it has nothing to offer there.
     */
    public val playerRows: PlayerRows? get() = null
}

/**
 * How a block shows the client's home everywhere ([Feature.view]). It equals another that shows the home the same way:
 * the app shows the home anew only when the way changes.
 */
public interface HomeView {
    public fun show(home: Home): Home
}

/** A block's part in one of the app's places: it reads and changes the home through the [Host], and opens [Pages]. */
public typealias Slot = @Composable (host: Host, pages: Pages) -> Unit

/** A block's rows in a player's edit sheet, for the [player] the sheet edits, each a row of a settings group. */
public typealias PlayerRows = @Composable (host: Host, pages: Pages, player: ControlId) -> List<@Composable () -> Unit>
