package io.github.hazymorning.zuhause.design.theme

/** Opacities that are part of the design, not of a colour. */
public object Alphas {
    /**
     * How much of the docked player's face is its tone, the rest what scrolls under it, blurred: a little, so that the
     * player reads as a layer of its own while its words stay clear.
     */
    public val dock: Float = 0.8f

    /**
     * The line that joins the forecast's days by their highs, in the tertiary ink: half of it, so that the line lies
     * quietly under the highs it joins.
     */
    public val forecastLine: Float = 0.5f

    /**
     * How much of the sheets' scrim dims the screen beneath a page that a pull down takes back, while the page has
     * barely moved: enough that the page reads as lifted off it, and it clears as the page goes.
     */
    public val beneath: Float = 0.5f

    /** A device that cannot be reached: its tile recedes. */
    public val offline: Float = 0.55f

    /** Selected text behind its handles. */
    public val textSelection: Float = 0.3f

    /** A control that does nothing right now. */
    public val disabled: Float = 0.38f

    /** A slider's fill while what it sets is off or idle, in the third ink: there, but quiet. */
    public val idleFill: Float = 0.45f

    /** The red of an alarm breathing over Home's head, at its strongest; where the phone removes animations, always. */
    public val pulse: Float = 0.3f

    /** The ring that fills around the disc of Home's head until it turns, in the ink of the glyph on the disc. */
    public val cycleRing: Float = 0.6f

    /** The words of Home's head dragged sideways fade no further than this. */
    public val dragLeast: Float = 0.2f

    /** What a finger holds over the edit bar, where letting go takes it off its page: the bar shows through it. */
    public val leaving: Float = 0.55f

    /** The text under a room's name on a picture: as far back from the name as the second ink is from the first. */
    public val onPhotoSecondary: Float = 0.68f

    /** The darkening at the foot of a room card's picture, under its text, and at the top of a room. */
    public val scrimFoot: Float = 0.84f
    public val scrimTop: Float = 0.48f

    /**
     * A line of the mandala at the foot of Settings: faint, so that the lines together are the ground of the app's name
     * over them, as a watermark is; where its light passes, a little stronger ([signOffSheen] more).
     */
    public val signOffArt: Float = 0.14f
    public val signOffSheen: Float = 0.8f
}
