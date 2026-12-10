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

    /**
     * How far a slider's fill goes from its track towards the accent, in the light and in the dark theme: far enough to
     * tell the fill from the track at a glance, near enough to the track that the first ink reads on both, as the
     * value stands in the fill. The dark theme's is the smaller, as its accent is light and its ink too.
     */
    public val sliderFillLight: Float = 0.3f
    public val sliderFillDark: Float = 0.22f

    /** What a finger holds over the edit bar, where letting go takes it off its page: the bar shows through it. */
    public val leaving: Float = 0.55f

    /** The text under a room's name on a picture: as far back from the name as the second ink is from the first. */
    public val onPhotoSecondary: Float = 0.68f

    /** The darkening at the foot of a picture with words on it, such as a camera's still, and at the top of a room. */
    public val scrimFoot: Float = 0.84f
    public val scrimTop: Float = 0.48f

    /**
     * How far a room's picture recedes into its card's own face: over all of it, so that the picture is only a quiet
     * ground and the glyph in the card's top corner reads on it, and at its foot, under its name, the more, so that the
     * words stand on the face almost alone. In the light theme the picture is bright with dark words on it, in the
     * dark theme dark with light ones, as every card of the theme.
     */
    public val roomVeil: Float = 0.6f
    public val roomFoot: Float = 0.9f

    /**
     * A line of the mandala at the foot of Settings: faint, so that the lines together are the ground of the app's name
     * over them, as a watermark is; where its light passes, a little stronger ([signOffSheen] more).
     */
    public val signOffArt: Float = 0.14f
    public val signOffSheen: Float = 0.8f
}
