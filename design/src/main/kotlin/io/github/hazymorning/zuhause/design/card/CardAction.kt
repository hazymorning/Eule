package io.github.hazymorning.zuhause.design.card

import io.github.hazymorning.zuhause.design.icon.Glyph

/**
 * What a device does at once, besides what its card opens: the action TalkBack offers on a card, such as turning a
 * light on, and a player's steps back and on beside its play.
 */
public sealed interface CardAction {
    /** An action that runs at a tap: on and off, start a scene, play, a step on; its [glyph] where it is a button. */
    public data class Tap(public val glyph: Glyph, public val description: String, public val onTap: () -> Unit) :
        CardAction
}
