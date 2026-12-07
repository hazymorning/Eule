package io.github.hazymorning.zuhause.feature

import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.HomeAssistantClient
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.KSerializer
import kotlin.reflect.KClass

/**
 * The app as its blocks see it: the state they show, which changes with the home and its layout, and the one way they
 * change the layout; the home's server, for what a block follows or asks of it beyond the home; and what a block keeps,
 * for as long as the app runs or across its starts.
 */
public interface Host {
    public val state: StateFlow<HomeState>

    /** Applies [step] to the layout as one edit step, which Undo takes back as a whole. */
    public fun change(step: List<LayoutChange>)

    /**
     * The client of the home's server, for what a block follows or asks of it beyond the home, such as who is signed in
     * or the home's notifications. It is there from the first time [HomeState.home] is.
     */
    public val client: HomeAssistantClient

    /** Where a block's work runs on after the screen that started it, for as long as the app runs. */
    public val scope: CoroutineScope

    /** A value a block keeps across the app's starts, under [name], in a file of the app's own. */
    public fun <T : Any> stored(name: String, serializer: KSerializer<T>): Stored<T>

    /**
     * What a block keeps for as long as the app runs, the same for all its parts, such as what it follows of the server
     * for every place it shows: [make] makes it the first time a part asks for [type].
     */
    public fun <T : Any> kept(type: KClass<T>, make: () -> T): T
}

/** A value a block keeps in a file ([Host.stored]), read and written whole, never on the main thread. */
public interface Stored<T : Any> {
    /** The value kept; null while none is, or where it cannot be read. */
    public suspend fun read(): T?

    /** Keeps [value] in place of the one before, and says whether it did; where it did not, the one before stays. */
    public suspend fun write(value: T): Boolean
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
