package io.github.hazymorning.zuhause.design.card

import io.github.hazymorning.zuhause.design.icon.Glyph

/** What sits at the right end of a card's top row. */
public sealed interface CardAction {
    /**
     * A round button that runs the card's main action at once: on and off, start a scene. A switch ([isSwitch]), on
     * and off, lets its symbol recede while the device is off; what starts something, such as play, keeps it.
     */
    public data class Tap(
        public val glyph: Glyph,
        public val description: String,
        public val isSwitch: Boolean = false,
        public val onTap: () -> Unit,
    ) : CardAction

    /** A round button that runs only after a hold of about a second: a lock. */
    public data class Hold(public val glyph: Glyph, public val description: String, public val onHeld: () -> Unit) :
        CardAction

    /** A chevron: the card only opens its sheet. */
    public data object Details : CardAction
}
