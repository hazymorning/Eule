package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The sizes of the kit's parts, by part. */
public object Sizes {
    /** Every control's touch target, whatever it shows. */
    public val touch: Dp = 48.dp

    /**
     * The one height of every control and row, wherever it stands: a slider, a key across a sheet or a screen, tabs, a
     * field, a menu, a row of a group, and the width of a round key, such as a stepper's minus and plus or a player's
     * play on its sheet. Taller only where its words need more room, by the same room over and under them for all
     * ([Spacing.related]), so that controls that stand together stay as tall as each other; a row of a list as tall
     * as one of two lines ([detailRow]) where its words take two, and past that taller by as much again. What else
     * stands in a row, a switch, a glyph, a mark or a key, stands in its middle and never makes it taller.
     */
    public val control: Dp = 56.dp

    /**
     * A row with a line of detail under its name, such as a speaker's room, or whose name takes two lines: taller than
     * a row of one line ([control]), the same for every such row, as tall as Material's rows of two lines, so that its
     * two lines keep nearly as much room over and under them as a row's one line, 15 dp beside 17.5.
     */
    public val detailRow: Dp = 72.dp
    public val hairline: Dp = 1.dp

    /**
     * The stroke of every glyph, whatever its size, so that a small mark and a large icon are drawn by one pen: a
     * little over the stroke a glyph of a tile's size had when it grew with the glyph.
     */
    public val glyphStroke: Dp = 1.4.dp

    /** A device's icon on its tile, and an icon in a list row. */
    public val icon: Dp = 20.dp

    /**
     * A card's glyph, a device's or a room's, which stands without a face of its own in the middle of its box
     * ([iconBox]): the glyphs' own 24 grid, a step above a row's icon ([icon]), so that it keeps the weight the face
     * around it once gave it.
     */
    public val cardGlyph: Dp = 24.dp

    /**
     * A device's glyph over its name, as a section of icons shows the device without a card: a step above a card's
     * ([cardGlyph]), as nothing around it gives it weight, alone or on its face ([iconFace]).
     */
    public val iconGlyph: Dp = 28.dp

    /**
     * The glyph that heads a sheet, beside its title ([io.github.hazymorning.zuhause.design.icon.GlyphMark]): the
     * glyphs' own 24 grid, its strokes [headStroke] wide, as heavy as the title's letters, so that it holds the head's
     * start as its switch holds the end; filled while its device is on.
     */
    public val iconHead: Dp = 24.dp
    public val headStroke: Dp = 2.dp

    /**
     * The face a device's glyph stands on over its name in a section of buttons: a card's face made small, more than a
     * touch target, so that it reads as a button of its own.
     */
    public val iconFace: Dp = 56.dp

    /** The glyph inside a button, and the mark at a row's end: a chevron, or the check of what is chosen. */
    public val iconSmall: Dp = 15.dp

    /** The glyph inside a head's button: as much larger than [iconSmall] as [headerButton] is than [button]. */
    public val iconHeader: Dp = 17.dp

    /** A small mark inside a line of words or a small face, such as the arrows of a low and a high. */
    public val iconMark: Dp = 13.dp

    /** A tab's icon in the bottom navigation, which stands alone: the glyphs' own 24 grid, a step above a tile's icon. */
    public val iconNavigation: Dp = 24.dp

    /**
     * A day's weather in Home's forecast: a step larger than the glyphs' own 24 grid, a tab's ([iconNavigation]), so
     * that each day's weather reads at a glance between the words over and under it.
     */
    public val forecastGlyph: Dp = 30.dp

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
     * card in one line, a name over a state, as a cover is there ([coverLines]). It holds the device's glyph
     * ([cardGlyph]) in its middle and shows no face: it only keeps the glyph's place, and the words' and the end's
     * around it.
     */
    public val iconBox: Dp = 40.dp

    /** The mark at the end of a switch's row, which holds its check. */
    public val switchMark: Dp = 32.dp

    /** The buttons of a sheet: its close and its switch. */
    public val button: Dp = 36.dp

    /**
     * The buttons in the head of a screen, such as a room's power, Undo and a tab's action: 15 % over [button],
     * as they stand alone at the top of the screen, where a sheet's or a card's sit among others.
     */
    public val headerButton: Dp = 42.dp

    /** Previous and next beside a player's play. */
    public val playerStep: Dp = 48.dp

    /** Play or pause in the middle of a player, on the music screen and on a player's sheet: the one large key. */
    public val playerPlay: Dp = 64.dp

    /** A speaker's mark in a group list: in the group or not. */
    public val groupMark: Dp = 24.dp

    /**
     * Every tile of a grid at font scale 1, so the tiles of a grid are exactly as tall as each other and share their
     * lines; at a larger font scale every tile grows alike, by what its words need. A tile's width to this height is
     * the one shape of Home's cards: a room's card takes it a tile and a half wide. It is low, as a tile holds only its
     * icon over its words, with air enough between them.
     */
    public val tile: Dp = 130.dp

    /** A scene's tile: one tap, no state. */
    public val tileScene: Dp = 80.dp

    /** The narrowest column, at font scale 1, that keeps two tiles to a row. */
    public val tileColumn: Dp = 110.dp

    /** The narrowest column, at font scale 1, that keeps three icons to a row, each over a name of a few words. */
    public val iconColumn: Dp = 72.dp

    /**
     * How much of the next item a row that scrolls sideways keeps in sight at the least, where a large font has made
     * its items wider, so that the row still shows that it goes on.
     */
    public val rowPeek: Dp = 48.dp

    /**
     * The narrowest column, at font scale 1, that keeps two compact cards to a row, as Home's favourites: their names
     * keep room for a few words beside the icon. On a narrower page, or at a larger font scale, each takes the row.
     */
    public val compactColumn: Dp = 168.dp

    /** The picture at the top of a room, below the status bar: low enough to leave the room's first cards in sight. */
    public val roomHero: Dp = 152.dp

    /**
     * How much taller than a tile a room's card in Home's row of rooms stands: the room its picture shows the room in,
     * over a tile's room for its words at any font scale. With a tile's 130 dp the card stands 217 dp tall.
     */
    public val roomCardRise: Dp = 87.dp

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

    /**
     * A slider's thumb, where it shows one: on a track of colours, which has no fill to show its value, an upright bar
     * [sliderThumb] wide and [SLIDER_THUMB_SHARE] of the track's height, its centre [sliderEnd] in from either end of
     * the track.
     */
    public val sliderThumb: Dp = 4.dp
    public const val SLIDER_THUMB_SHARE: Float = 0.5f
    public val sliderEnd: Dp = 12.dp

    /** How soft the shadow is that lifts a slider's white thumb off a track of colours. */
    public val thumbShadow: Dp = 3.dp

    /**
     * Where a slider tells a position, not an amount, such as a colour temperature: an upright mark [sliderMark] wide
     * in the first ink, shown only [sliderMarkReach] in from the bar's top and its foot, so that it never crosses the
     * words between, its centre at least [sliderEnd] in from either end.
     */
    public val sliderMark: Dp = 3.dp
    public val sliderMarkReach: Dp = 10.dp

    /** How far from a slider thumb's centre a touch takes the thumb where it is, rather than the value under it. */
    public val thumbReach: Dp = 16.dp

    /** The ring of the face's colour that sets a thumb off its rail. */
    public val thumbCollar: Dp = 2.dp

    /** A section's title row, whose chevron's touch area fills its height. */
    public val titleRow: Dp = 32.dp

    /** A placeholder that stands for a heading's words while the page loads: as tall as their capitals and more. */
    public val placeholderWords: Dp = 16.dp

    /** The caret where typing goes, as wide as a field draws it: it stands beside the words and needs its own room. */
    public val caret: Dp = 2.dp

    public val pendingRing: Dp = 2.dp
    public val pendingRingInset: Dp = 3.dp

    /** The ring around a chosen swatch, and the gap inside it. */
    public val selection: Dp = 2.dp
    public val swatch: Dp = 40.dp

    /**
     * The wheel an own accent is picked on, at most, and the thumb on it; the field for its hex code, at the least, as
     * a larger font widens it to the code.
     */
    public val colourWheel: Dp = 232.dp
    public val wheelThumb: Dp = 24.dp
    public val hexField: Dp = 136.dp

    /**
     * How far what scrolls fades out where it meets a list's foot, a sheet's head or the status bar, and what a grid
     * cut short grows to fades in at its foot as it unfolds.
     */
    public val scrollFade: Dp = 16.dp

    /**
     * How far what scrolls fades out under the head of a page that stays, such as a room's bar or a page's: far
     * enough that it dissolves on its way under, rather than being cut off at the head's foot.
     */
    public val headFade: Dp = 48.dp

    /** A light mood's disc at the start of its tile, as large as a row's icon ([icon]). */
    public val moodDisc: Dp = 20.dp

    /** A sheet's width at most, on a screen wider than a phone's. */
    public val sheetWidth: Dp = 440.dp

    /** How far a sheet sinks as the back gesture begins to take it away. */
    public val sheetRise: Dp = 24.dp

    /** How far a sheet is pulled up before what it holds further unfolds. */
    public val sheetPullToUnfold: Dp = 48.dp

    /**
     * A switch: a pill [toggleWidth] by [toggleHeight], its knob [toggleKnobOn] across while it is on and the smaller
     * [toggleKnobOff] while it is off, when the pill is only a ring [toggleRing] wide, as the phone's own switches.
     */
    public val toggleWidth: Dp = 52.dp
    public val toggleHeight: Dp = 32.dp
    public val toggleKnobOn: Dp = 24.dp
    public val toggleKnobOff: Dp = 16.dp
    public val toggleRing: Dp = 2.dp

    /** The ring around play that tells how far what plays has come, and the room between it and the button. */
    public val progressRing: Dp = 3.dp
    public val progressRingGap: Dp = 4.dp

    /** How far a sheet, or a page that closes on a pull, is pulled down before letting go of it still closes it. */
    public val sheetPullToClose: Dp = 96.dp

    /**
     * How fast, per second, a sheet or such a page moves as the finger lets go for that to say where it goes, whatever
     * the distance: on down to close, or back up to stay. As slow as Material's sheets take for a fling, so that a
     * finger that lets go on its way is followed rather than taken for one at rest.
     */
    public val sheetFlingToClose: Dp = 125.dp

    /** How fast, per second, a sheet or page let go to close flies on down at least, however slow the finger was. */
    public val sheetThrow: Dp = 720.dp

    /**
     * The bottom navigation's tab, as tall as its touch, the tile it stands on while edit mode arranges the bar, and
     * the room the dock keeps above and under what it holds, the tabs and the player docked over them alike.
     */
    public val navigationTab: Dp = 48.dp
    public val navigationInset: Dp = 18.dp

    /**
     * A tab's badge in the top end corner of its icon's box: a dot while something is on there, a mark a little larger
     * with how many, and the gap of the bar's tone around either where it meets the icon.
     */
    public val badgeDot: Dp = 6.dp
    public val badgeCount: Dp = 16.dp
    public val badgeGap: Dp = 2.dp

    /** The room beside a count's figures, where two of them make its mark wider. */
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
     * page rather than a sign of its own, as the ground of the app's name in its middle, but wide enough round the name
     * that its arcs, ripples and light have room to move.
     */
    public val signOffArt: Dp = 119.dp

    /** A line of that mandala: half a hairline, so that many of them make it and none stands out. */
    public val signOffLine: Dp = 0.5.dp

    /** The app's name in the lettering of its logo, in the middle of that mandala, where its arcs end. */
    public val signOffName: Dp = 52.dp

    /** The icon of an empty or failed screen, and the face it stands on, a touch wide. */
    public val stateIcon: Dp = 28.dp
    public val stateIconFace: Dp = 48.dp

    /** The note or TV on the quiet face of a player that fills the screen and has no cover: a mark of the face's size. */
    public val coverGlyph: Dp = 56.dp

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
