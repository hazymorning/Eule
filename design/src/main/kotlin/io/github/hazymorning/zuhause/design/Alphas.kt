package io.github.hazymorning.zuhause.design

public object Alphas {
    public val ghost: Float = 0.55f
    public val handle: Float = 0.10f
    public val hairlineLight: Float = 0.14f
    public val hairlineDark: Float = 0.16f
    public val ringTrack: Float = 0.25f
    public val grip: Float = 0.50f
    public val coverEdge: Float = 0.18f
    public val onImageMuted: Float = 0.94f
    public val textSelection: Float = 0.30f

    /**
     * A button or row that cannot act for a reason of its own (an empty name, nothing to undo, a
     * climate limit, no changes to reset). Never for a lost connection: that uses the disabled roles.
     */
    public val disabledControl: Float = 0.38f

    public val unavailableImage: Float = 0.55f
    public val pressedOverlay: Float = 0.12f
    public val handlePressed: Float = 0.20f
    public val knob: Float = 0.55f
    public val coverEdgeSheet: Float = 0.35f
    public val roomCardPressed: Float = 0.08f
    public val roomCardPressedImage: Float = 0.12f
}
