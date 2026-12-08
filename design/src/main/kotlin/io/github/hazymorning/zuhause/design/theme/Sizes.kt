package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The sizes of the kit's parts, by part. */
public object Sizes {
    /** Every control's touch target, whatever it shows. */
    public val touch: Dp = 48.dp
    public val hairline: Dp = 1.dp

    /**
     * The stroke of every glyph, whatever its size, so that a small mark and a large icon are drawn by one pen: a
     * little over the stroke a glyph of a tile's size had when it grew with the glyph.
     */
    public val glyphStroke: Dp = 1.4.dp

    /** A device's icon on its tile, and an icon in a list row. */
    public val icon: Dp = 20.dp

    /** The glyph inside a round button, and the mark at a row's end: a chevron, or the check of what is chosen. */
    public val iconSmall: Dp = 15.dp

    /** The glyph inside a head's round button: as much larger than [iconSmall] as [headerButton] is than [button]. */
    public val iconHeader: Dp = 17.dp

    /** A small mark inside a line of words or a small disc, such as the arrows of a low and a high. */
    public val iconMark: Dp = 13.dp

    /** A tab's icon in the bottom navigation, which stands alone: the glyphs' own 24 grid, a step above a tile's icon. */
    public val iconNavigation: Dp = 24.dp

    /** A day's weather in the forecast: the glyphs' own 24 grid, as a tab's, a step above a tile's icon. */
    public val forecastGlyph: Dp = 24.dp

    /**
     * The line that joins the days of the forecast by their highs: how far it rises from the coldest day to the
     * warmest, how fine it is, finer than a graph's own line, as it only joins the highs over it, and the point a day
     * is on it.
     */
    public val forecastRise: Dp = 32.dp
    public val forecastLine: Dp = 1.5.dp
    public val forecastPoint: Dp = 6.dp

    /** An hour of the forecast in its row, at the text's own size: as wide as its hour reads. */
    public val forecastHour: Dp = 40.dp

    /**
     * The disc of what is going on now in Home's head, as tall as the two lines of words beside it, as a card's round
     * action is ([action]); and the glyph on it, in the glyphs' own 24 grid, with as much room around it as a round
     * button gives its glyph.
     */
    public val nowDisc: Dp = 40.dp
    public val nowGlyph: Dp = 24.dp

    /**
     * How Home's head turns from what it tells to the next: the words that leave rise by [nowTurnRise] as the next come
     * up from as far below, or go sideways by [nowTurnSide] after a swipe; each blurs by [nowTurnBlur] on its way and
     * its glyph by [nowTurnGlyphBlur], and the words fade over [nowTurnFade] at the edges of the head they pass.
     */
    public val nowTurnRise: Dp = 12.dp
    public val nowTurnSide: Dp = 24.dp
    public val nowTurnBlur: Dp = 4.dp
    public val nowTurnGlyphBlur: Dp = 2.dp
    public val nowTurnFade: Dp = 8.dp

    /**
     * A swipe across Home's head: a finger that drags its words further than [nowSwipe], or lets go of them faster than
     * [nowSwipeFling] a second, turns them; on the way they fade as far as [nowSwipeFade] takes them.
     */
    public val nowSwipe: Dp = 48.dp
    public val nowSwipeFling: Dp = 500.dp
    public val nowSwipeFade: Dp = 160.dp

    /**
     * A row of what is going on now swiped aside further than [nowDismiss], or let go of faster than [nowSwipeFling] a
     * second, is dismissed; on the way it fades as far as [nowSwipeFade] takes it.
     */
    public val nowDismiss: Dp = 96.dp

    /** How far the count of what asks for a look stands above the disc of Home's head, and past its end. */
    public val nowBadgeRise: Dp = 2.dp
    public val nowBadgeOut: Dp = 6.dp

    /**
     * Words too long for their line run along it at [runningSpeed] a second, slowly enough to read, and fade over
     * [runningFade] where they pass its edge.
     */
    public val runningSpeed: Dp = 30.dp
    public val runningFade: Dp = 16.dp

    /**
     * The round action at the end of a card across the row and of the docked player: a device's switch, a player's
     * play, the minus and plus. It is as tall as the two lines of words beside it, a name over a state, and as the
     * cover beside a player's two lines ([coverLines]), so that such a card weighs the same at both ends.
     */
    public val action: Dp = 40.dp

    /**
     * The round action at the end of a tile's top line, a step smaller than a card's across the row ([action]), as it
     * stands over the tile's words rather than beside them: a tile's switch or play, the minus and plus on a tile, a
     * room card's light.
     */
    public val tileAction: Dp = 32.dp

    /**
     * The box of a card's icon, on the front of every device card: as tall as the two lines of words beside it on a
     * card in one line, a name over a state, as a cover is there ([coverLines]). It holds the device's glyph, in the
     * accent while the device is on, and is as round as the glyph stands in from its edge ([Radii.iconBox]).
     */
    public val iconBox: Dp = 40.dp

    /** The round mark at the end of a switch's row, which holds its check. */
    public val switchMark: Dp = 32.dp

    /**
     * How much wider than it is tall each glyph's part of a small capsule of glyphs is, such as a section's form in
     * its title's row: enough for the glyphs to stand apart.
     */
    public val pairRoom: Dp = 2.dp

    /** The buttons of a sheet: its close, its switch, a player's transport there. */
    public val button: Dp = 36.dp

    /**
     * The round buttons in the head of a screen, such as a room's power, Undo and a tab's action: 15 % over [button],
     * as they stand alone at the top of the screen, where a sheet's or a card's sit among others.
     */
    public val headerButton: Dp = 42.dp

    /** A sheet's stepper buttons, and previous and next beside a player's play. */
    public val stepper: Dp = 48.dp

    /** Play or pause in the middle of a player that fills the screen: the one large disc of the app. */
    public val playerPlay: Dp = 64.dp

    /** A speaker's mark in a group list: in the group or not. */
    public val groupMark: Dp = 24.dp

    /**
     * Every tile of a grid at font scale 1, so the tiles of a grid are exactly as tall as each other and share their
     * lines; at a larger font scale every tile grows alike, by what its words need. A tile's width to this height is
     * the one shape of Home's cards: a room's card takes it a tile and a half wide.
     */
    public val tile: Dp = 144.dp

    /** A scene's tile: one tap, no state. */
    public val tileScene: Dp = 80.dp

    /** The narrowest column, at font scale 1, that keeps two tiles to a row. */
    public val tileColumn: Dp = 110.dp

    /**
     * The narrowest column, at font scale 1, that keeps two compact cards to a row, as Home's favourites: their names
     * keep room for a few words beside the icon and the chevron. On a narrower page, or at a larger font scale, each
     * takes the row.
     */
    public val compactColumn: Dp = 168.dp

    /** The narrowest column, at font scale 1, that keeps three stat boxes to a row. */
    public val statColumn: Dp = 80.dp

    /** The picture at the top of a room, below the status bar: low enough to leave the room's first cards in sight. */
    public val roomHero: Dp = 152.dp

    /**
     * How much taller than a tile a room's card in Home's row of rooms stands: the room its picture shows the room in,
     * over a tile's room for its words and its switch at any font scale.
     */
    public val roomCardRise: Dp = 53.dp

    /**
     * The line of the bar at the top of a room and of a page one step down, below the status bar, at the least: a
     * room's power button and, once the head has gone up, the name with what stands under it.
     */
    public val roomBar: Dp = 56.dp

    /** How far a room's picture fades into the canvas, and how far below the status bar its darkening fades out. */
    public val heroFade: Dp = 116.dp
    public val heroScrim: Dp = 40.dp

    /**
     * Covers: on a tile; and beside two lines of words, on a player's card and in the docked player, where the cover
     * stands a little taller than the title and the line under it (36 dp), so the two lines rest against it rather than
     * overhang it, and the play button across from it ([action]) is exactly as tall.
     */
    public val coverTile: Dp = 32.dp
    public val coverLines: Dp = 40.dp

    /** The fine rail of how far what plays has come, which only tells and takes no touch. */
    public val track: Dp = 3.dp

    /**
     * A slider's track, in which its thumb stands: on a card ([slider]) tall enough to read and take at a glance, in a
     * sheet ([sliderSheet]) a step taller, as a sheet's controls are. The thumb is an upright bar [sliderThumb] wide
     * and [SLIDER_THUMB_SHARE] of the track's height, so that it never stands past the track.
     */
    public val slider: Dp = 28.dp
    public val sliderSheet: Dp = 36.dp
    public val sliderThumb: Dp = 4.dp
    public const val SLIDER_THUMB_SHARE: Float = 0.5f

    /**
     * How a slider's track is set into its face: how soft the shade at its upper inside edge and the gleam at its lower
     * one are, and how far in each falls.
     */
    public val sliderShade: Dp = 3.dp
    public val sliderShadeFall: Dp = 1.5.dp

    /**
     * The narrowest a slider on a card's back stands beside the card's buttons, such as a light's beside its switch:
     * where the buttons leave it less, it takes the row under them on a tile, and stays with the sheet on a card in one
     * line, which has the room for one row of controls.
     */
    public val sliderLeast: Dp = 72.dp

    /** How far from a slider thumb's centre a touch takes the thumb where it is, rather than the value under it. */
    public val thumbReach: Dp = 16.dp

    /** The ring of the face's colour that sets a thumb off its rail. */
    public val thumbCollar: Dp = 2.dp

    /** A section's title row, whose text action fills its height. */
    public val titleRow: Dp = 32.dp

    /** A placeholder that stands for a heading's words while the page loads: as tall as their capitals and more. */
    public val placeholderWords: Dp = 16.dp

    /** Action keys, such as the remote's Back or a blind's Open, and a source's key. */
    public val key: Dp = 44.dp

    public val pendingRing: Dp = 2.dp
    public val pendingRingInset: Dp = 3.dp

    /** The ring around a chosen swatch, and the gap inside it. */
    public val selection: Dp = 2.dp
    public val swatch: Dp = 40.dp

    /** The wheel an own accent is picked on, at most, and the thumb on it; the field for its hex code. */
    public val colourWheel: Dp = 232.dp
    public val wheelThumb: Dp = 24.dp
    public val hexField: Dp = 136.dp

    /**
     * How far what scrolls fades out where it meets a list's foot, a sheet's head or the status bar, and what a grid
     * cut short grows to fades in at its foot as it unfolds.
     */
    public val scrollFade: Dp = 16.dp

    /**
     * How far what scrolls fades out under the head of a page that stays, such as a room's bar or a tab's head: far
     * enough that it dissolves on its way under, rather than being cut off at the head's foot.
     */
    public val headFade: Dp = 48.dp

    /** A glyph to choose, such as for a tab of the bottom navigation: a square that holds it with room around. */
    public val choice: Dp = 56.dp

    /** A light mood's disc on its tile. */
    public val moodDisc: Dp = 28.dp

    /** A sheet's width at most, on a screen wider than a phone's. */
    public val sheetWidth: Dp = 440.dp

    /**
     * The room a sheet's content is laid out for, at the text's own size: the sheet on the smallest phone, 360 dp less
     * 16 dp on each side. A sheet keeps it before it takes its wider margins from the screen's sides.
     */
    public val sheetRoom: Dp = 328.dp

    /** How far a sheet rises into place as it fades in, and sinks as it fades out. */
    public val sheetRise: Dp = 24.dp

    /** How far a sheet is pulled down before letting go closes it. */
    public val sheetPullToClose: Dp = 96.dp

    /** How fast a sheet is flung down, per second, to close it whatever the distance. */
    public val sheetFlingToClose: Dp = 1000.dp

    /** How fast, per second, a sheet let go to close flies on down at least as it fades, however slow the finger was. */
    public val sheetThrow: Dp = 720.dp

    /**
     * The bottom navigation's tab, as tall as its touch, the tile it stands on while edit mode arranges the bar, and
     * the room the dock keeps above and under what it holds, the tabs and the player docked over them alike.
     */
    public val navigationTab: Dp = 48.dp
    public val navigationInset: Dp = 18.dp

    /**
     * A tab's badge in the top end corner of its icon's box: a dot while something is on there, a disc a little larger
     * with how many, and the gap of the bar's tone around either where it meets the icon.
     */
    public val badgeDot: Dp = 6.dp
    public val badgeCount: Dp = 16.dp
    public val badgeGap: Dp = 2.dp

    /** The room beside a count's figures, where two of them make its disc a capsule. */
    public val badgeCountSide: Dp = 4.dp

    /**
     * The remote's D-pad: its ring takes [DPAD_SHARE] of the width it is given, at least [dpadRing] and at most
     * [dpadRingMost] across, and its OK disc [DPAD_OK_SHARE] of the ring.
     */
    public val dpadRing: Dp = 204.dp
    public val dpadRingMost: Dp = 264.dp
    public const val DPAD_SHARE: Float = 0.6f
    public const val DPAD_OK_SHARE: Float = 0.36f

    /** The remote's volume and channel rockers, at the least: a key above, a key below, their label between. */
    public val rocker: Dp = 116.dp

    /** How far a finger moves on the remote's touchpad before its swipe sends an arrow. */
    public val touchpadSwipe: Dp = 24.dp

    /** How much further a long swipe on the remote's touchpad moves for each more arrow. */
    public val touchpadStep: Dp = 80.dp

    /** The mark's height above the app's name on the Connect screen. */
    public val mark: Dp = 56.dp

    /**
     * The mandala in the app's mark's shapes at the foot of Settings, across its outer ring: small, a mark under the
     * page rather than a sign of its own, as the ground of the app's name in its middle.
     */
    public val signOffArt: Dp = 108.dp

    /** A line of that mandala: half a hairline, so that many of them make it and none stands out. */
    public val signOffLine: Dp = 0.5.dp

    /** The app's name in the lettering of its logo, in the middle of that mandala, where its arcs end. */
    public val signOffName: Dp = 52.dp

    /** The icon of an empty or failed screen. */
    public val stateIcon: Dp = 28.dp

    /** The note or TV on the quiet face of a player that fills the screen and has no cover: a mark of the face's size. */
    public val coverGlyph: Dp = 56.dp

    /** The window of a blind's sheet and the gap between its slats. */
    public val coverOpening: Dp = 132.dp
    public val coverSlat: Dp = 10.dp
    public val coverRail: Dp = 3.dp

    /** A camera still's width to its height. */
    public const val STILL_ASPECT: Float = 16f / 9f

    /** The corner of a tile in edit mode, around its grip, where a touch picks the tile up at once. */
    public val gripZone: Dp = 64.dp

    /** How near the top or bottom of a list a tile being moved starts to scroll it. */
    public val scrollEdge: Dp = 72.dp

    /** How far a list scrolls in a second under a tile being moved at its very edge. */
    public val scrollSpeed: Dp = 900.dp

    /** The mark a pull to refresh shows above the page. */
    public val refreshMark: Dp = 24.dp

    /** How far a pull moves a page at most, how far it goes to refresh, and where the page waits while it loads. */
    public val pullReach: Dp = 160.dp
    public val pullRefresh: Dp = 80.dp
    public val pullHold: Dp = 56.dp
}
