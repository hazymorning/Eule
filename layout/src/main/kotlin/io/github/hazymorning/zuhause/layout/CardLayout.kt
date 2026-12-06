package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId

/**
 * A card. A null [name], [icon] or [image] means automatic: the card type's noun, the icon of its type and kind, no
 * image. [room] is null only for a card added to the favourites alone, and [leftOut] is null once a show brought the
 * card back. [size] is its size on its room's page, [homeSize] on Home, each the generated one until the user gives
 * it another there.
 */
public data class CardLayout(
    public val key: CardKey,
    public val cardType: CardType,
    public val mainControl: ControlId,
    public val controls: List<ControlId>,
    public val includes: List<CardKey>,
    public val room: RoomId?,
    public val generatedRoom: RoomId?,
    public val name: String?,
    public val generatedName: String?,
    public val icon: String?,
    public val image: String?,
    public val size: CardSize,
    public val generatedSize: CardSize,
    public val homeSize: CardSize = HOME_SIZE,
    public val allowedSizes: Set<CardSize>,
    public val leftOut: LeftOutReason?,
    public val isHidden: Boolean,
    public val isPinned: Boolean,
    public val isAdded: Boolean,
)
