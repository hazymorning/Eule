package io.github.hazymorning.zuhause.design.palette

import androidx.compose.runtime.Immutable

/** What fills the screen behind Home or a room: a generated backdrop or a [BackdropImage]. */
public sealed interface Backdrop {
    public val seed: Seed

    /** The calm backdrop of a room without an image: its opaque wash. */
    @Immutable
    public data class Generated(override val seed: Seed) : Backdrop
}
