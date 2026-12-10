package io.github.hazymorning.zuhause.feature

import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord
import kotlinx.coroutines.flow.StateFlow

/**
 * The app as its blocks see it: the state they show, which changes with the home and its layout, and the one way they
 * change the layout.
 */
public interface Host {
    public val state: StateFlow<HomeState>

    /** Applies [step] to the layout as one edit step, which Undo takes back as a whole. */
    public fun change(step: List<LayoutChange>)
}

/** What the blocks read: the home as the app shows it, the layout it is shown in, and the user's changes to that. */
public interface HomeState {
    /** The client's home while signed in, as the blocks show it ([Feature.view]). */
    public val home: Home?

    /** The home's layout: self-setup's, with the user's [changes]. */
    public val layout: HomeLayout?

    /** The user's changes to the layout, with the steps Undo takes back. */
    public val changes: LayoutChangeRecord
}
