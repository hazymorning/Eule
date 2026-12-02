package io.github.hazymorning.zuhause.design.theme

/** Opacities that are part of the design, not of a colour. */
public object Alphas {
    /** A device that cannot be reached: its icon, action and card face recede. */
    public val offline: Float = 0.6f

    /** The chevron of a detail card. */
    public val chevron: Float = 0.45f

    /** The handle of a sheet. */
    public val handle: Float = 0.2f

    /** Selected text behind its handles. */
    public val textSelection: Float = 0.3f

    /** A control that does nothing right now. */
    public val disabled: Float = 0.38f

    /** A card or room that is hidden, as edit mode shows it so that it can be shown again. */
    public val hidden: Float = 0.45f

    /** The round buttons and labels on a room picture: enough for white text on a white picture. */
    public val photoControl: Float = 0.6f

    public val textShadow: Float = 0.35f

    /** The photo scrim where text may begin, and at the foot of the picture. */
    public val scrimText: Float = 0.6f
    public val scrimFoot: Float = 0.76f
}
