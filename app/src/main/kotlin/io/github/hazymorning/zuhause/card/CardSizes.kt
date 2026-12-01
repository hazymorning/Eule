package io.github.hazymorning.zuhause.card

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.layout.SizeRules
import io.github.hazymorning.zuhause.design.component.CardSize as DesignCardSize

private val smallOrWide = setOf(CardSize.Small, CardSize.Wide)

/**
 * The size each card type is generated in (layout decision S5: Wide for media and cameras) and the sizes it may take
 * (components 3.1: Large only where it shows more).
 */
val sizeRules: SizeRules =
    SizeRules(
        generated = CardType.entries.associateWith { if (it.isWideAtFirst) CardSize.Wide else CardSize.Small },
        allowed = CardType.entries.associateWith { if (it.mayBeLarge) CardSize.entries.toSet() else smallOrWide },
    )

private val CardType.isWideAtFirst: Boolean get() = this == CardType.Media || this == CardType.Camera

private val CardType.mayBeLarge: Boolean
    get() =
        when (this) {
            CardType.Light, CardType.Climate, CardType.Media, CardType.Camera -> true
            CardType.Switch, CardType.Cover, CardType.Scene, CardType.Sensor -> false
            CardType.Detector, CardType.Lock, CardType.Generic -> false
        }

/** The size a card is drawn in; `:layout` stores it (decisions.md, "CardSize is declared twice"). */
val CardSize.drawn: DesignCardSize
    get() =
        when (this) {
            CardSize.Small -> DesignCardSize.Small
            CardSize.Wide -> DesignCardSize.Wide
            CardSize.Large -> DesignCardSize.Large
        }
