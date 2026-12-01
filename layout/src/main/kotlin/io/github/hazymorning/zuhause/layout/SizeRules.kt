package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType

/** The size each card type is generated in, and the sizes it may take; both come from the design specification. */
public data class SizeRules(
    public val generated: Map<CardType, CardSize>,
    public val allowed: Map<CardType, Set<CardSize>>,
)
