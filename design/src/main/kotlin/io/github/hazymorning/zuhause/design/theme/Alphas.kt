package io.github.hazymorning.zuhause.design.theme

/** Opacities that are part of the design, not of a colour. */
public object Alphas {
    /**
     * How much of the docked player's face is its tone, the rest what scrolls under it, blurred: a little, so that the
     * player reads as a layer of its own while its words stay clear.
     */
    public val dock: Float = 0.8f

    /** A device that cannot be reached: its tile recedes. */
    public val offline: Float = 0.55f

    /** Selected text behind its handles. */
    public val textSelection: Float = 0.3f

    /** A control that does nothing right now. */
    public val disabled: Float = 0.38f

    /** A tile or room that is hidden, as edit mode shows it so that it can be shown again. */
    public val hidden: Float = 0.45f

    /** The text under a room's name on a picture: as far back from the name as the second ink is from the first. */
    public val onPhotoSecondary: Float = 0.68f

    /** The darkening at the foot of a room card's picture, under its text, and at the top of a room. */
    public val scrimFoot: Float = 0.84f
    public val scrimTop: Float = 0.48f
}
