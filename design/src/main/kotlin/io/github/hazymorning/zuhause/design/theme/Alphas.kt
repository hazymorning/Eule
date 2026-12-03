package io.github.hazymorning.zuhause.design.theme

/** Opacities that are part of the design, not of a colour. */
public object Alphas {
    /** A device that cannot be reached: its tile recedes. */
    public val offline: Float = 0.55f

    /** The handle of a sheet. */
    public val handle: Float = 0.35f

    /** Selected text behind its handles. */
    public val textSelection: Float = 0.3f

    /** A control that does nothing right now. */
    public val disabled: Float = 0.38f

    /** A tile or room that is hidden, as edit mode shows it so that it can be shown again. */
    public val hidden: Float = 0.45f

    /** The text under a room's name on a picture. */
    public val onPhotoSecondary: Float = 0.85f

    /** The darkening at the foot of a room card's picture, from where its text sits, and at the top of a room. */
    public val scrimFoot: Float = 0.76f
    public val scrimTop: Float = 0.48f
}
