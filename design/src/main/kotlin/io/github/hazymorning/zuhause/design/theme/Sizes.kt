package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

public object Sizes {
    public val card: Dp = 108.dp

    /** The narrowest card column, at font scale 1, that keeps two cards to a row. */
    public val cardColumn: Dp = 110.dp

    /** The narrowest column of stat boxes, at font scale 1, that keeps three to a row. */
    public val statColumn: Dp = 80.dp

    /** The narrowest hour of the weather sheet's hourly forecast, so the hours stand evenly apart. */
    public val forecastHour: Dp = 44.dp
    public val cardCompact: Dp = 100.dp

    /** The shared centre line of a card's icon and its action. */
    public val cardTop: Dp = 32.dp
    public val icon: Dp = 20.dp
    public val iconNavigation: Dp = 22.dp
    public val iconWeather: Dp = 28.dp
    public val iconSmall: Dp = 16.dp
    public val iconArrow: Dp = 14.dp
    public val chevronWidth: Dp = 20.dp

    /** The round action of a card. */
    public val action: Dp = 32.dp

    /** Transport buttons, the sheet's close button and the floating player's buttons. */
    public val transport: Dp = 36.dp

    /** Header buttons and the light switch on room cards. */
    public val header: Dp = 40.dp
    public val stepper: Dp = 48.dp

    /** Every control's touch target, whatever it shows. */
    public val touch: Dp = 48.dp
    public val pendingRing: Dp = 2.dp
    public val pendingRingInset: Dp = 3.dp

    /** A thin bar of a track's progress: the seek bar's, and the bar of a track that cannot be sought. */
    public val track: Dp = 6.dp

    /** The round thumb of the seek bar, and the size it grows to while a finger drags it. */
    public val seekThumb: Dp = 12.dp
    public val seekThumbHeld: Dp = 18.dp

    /** A slider's bar, as thick as Home Assistant's control slider. */
    public val slider: Dp = 40.dp

    /** The line inside the end of a slider's fill, and its distance from that end: an eighth of the bar. */
    public val sliderHandle: Dp = 4.dp
    public val sliderHandleMargin: Dp = 5.dp

    /** How much of the bar's height the handle line takes. */
    public val sliderHandleLength: Float = 0.5f

    /** The blur of the shadow that sets the colour-temperature handle off its light track. */
    public val sliderHandleShadow: Dp = 4.dp
    public val thumbBorder: Dp = 2.dp
    public val sliderValue: Dp = 34.dp
    public val hairline: Dp = 1.dp

    /** The line along the floating player's foot that shows how far the track has played. */
    public val progressLine: Dp = 2.dp
    public val artwork: Dp = 48.dp
    public val artworkSmall: Dp = 40.dp
    public val weatherBriefing: Dp = 276.dp
    public val roomCard: Dp = 220.dp

    /** A room carousel card's share of the screen width, so the next room peeks in. */
    public val roomCardWidth: Float = 0.8f
    public val roomTile: Dp = 134.dp
    public val roomHero: Dp = 233.dp
    public val barTab: Dp = 46.dp
    public val barCapsuleWidth: Dp = 48.dp
    public val barCapsuleHeight: Dp = 36.dp
    public val handleWidth: Dp = 36.dp
    public val handleHeight: Dp = 3.5.dp
    public val handleBottom: Dp = 14.dp

    /** The Kamea symbol's height above the name on the Connect screen. */
    public val symbol: Dp = 56.dp

    /** How far a sheet is pulled down before letting go closes it. */
    public val sheetPullToClose: Dp = 96.dp

    /** How fast a sheet is flung down, per second, to close it whatever the distance. */
    public val sheetFlingToClose: Dp = 1000.dp
    public val swatch: Dp = 38.dp
    public val selection: Dp = 2.dp
    public val dpadRing: Dp = 156.dp

    /** How far a finger moves on the remote's touchpad before its swipe sends an arrow. */
    public val touchpadSwipe: Dp = 24.dp

    /** How much further a long swipe on the remote's touchpad moves for each more arrow. */
    public val touchpadStep: Dp = 80.dp
    public val dpadOk: Dp = 56.dp
    public val dpadFooter: Dp = 42.dp
    public val shadowOffset: Dp = 2.dp
    public val shadowRadius: Dp = 10.dp
    public val shadowRadiusDark: Dp = 12.dp
    public val floatingShadowOffset: Dp = 8.dp
    public val floatingShadowRadius: Dp = 24.dp
    public val okShadowOffset: Dp = 3.dp
    public val okShadowRadius: Dp = 10.dp
    public val textShadowOffset: Dp = 1.dp
    public val textShadowRadius: Dp = 3.dp
    public val stateIcon: Dp = 28.dp

    /** The window of a blind's sheet and the gap between its slats. */
    public val coverOpening: Dp = 132.dp
    public val coverSlat: Dp = 10.dp
    public val coverRail: Dp = 3.dp

    /** A camera still's width to its height. */
    public val stillAspect: Float = 16f / 9f

    /** The corner of a card in edit mode, around its grip, where a touch picks the card up at once. */
    public val gripZone: Dp = 64.dp

    /** The edit badge at a card's top start corner, ring included, and the ring in the canvas around its disc. */
    public val badge: Dp = 24.dp
    public val badgeRing: Dp = 2.dp

    /** The minus or plus on an edit badge: its length and its stroke. */
    public val badgeMark: Dp = 10.dp
    public val badgeStroke: Dp = 2.dp

    /** An edit badge's touch target, a square around it, and how far inside the card's corner its centre sits. */
    public val badgeTouch: Dp = 44.dp
    public val badgeInset: Dp = 4.dp

    /** How near the top or bottom of a list a card being moved starts to scroll it. */
    public val scrollEdge: Dp = 72.dp

    /** How far a list scrolls in a second under a card being moved at its very edge. */
    public val scrollSpeed: Dp = 900.dp
}
