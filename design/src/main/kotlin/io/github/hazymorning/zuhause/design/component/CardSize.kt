package io.github.hazymorning.zuhause.design.component

/** The three sizes a card can take (components 3.1, 3.2). */
public enum class CardSize {
    Small,
    Wide,
    Large,
    ;

    /** This size, or [largest] where a card type allows no larger (components 3.1: such a size renders as Wide). */
    internal fun atMost(largest: CardSize): CardSize = if (this > largest) largest else this
}
