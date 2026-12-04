package io.github.hazymorning.zuhause.card

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.layout.SizeRules

private val smallOrWide = setOf(CardSize.Small, CardSize.Wide)

/**
 * The size each card type is generated in and the sizes it may take (components 3.1: Large only where it shows more).
 * Small is a card two to a row, Wide one across the row; a speaker or TV across the row is the player card, Wide
 * without its volume and Large with it, which it starts with. A camera's card starts small, a glance at its still
 * that its sheet shows larger (layout decision S5 had it wide).
 */
val sizeRules: SizeRules =
    SizeRules(
        generated = CardType.entries.associateWith { if (it == CardType.Media) CardSize.Large else CardSize.Small },
        allowed = CardType.entries.associateWith { if (it.mayBeLarge) CardSize.entries.toSet() else smallOrWide },
    )

private val CardType.mayBeLarge: Boolean
    get() =
        when (this) {
            CardType.Light, CardType.Climate, CardType.Media, CardType.Camera -> true
            CardType.Switch, CardType.Cover, CardType.Scene, CardType.Sensor -> false
            CardType.Detector, CardType.Lock, CardType.Vacuum, CardType.Generic -> false
        }
