package io.github.hazymorning.zuhause.design

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/** Fixed component measurements. Heights marked as minimum in the specification grow with their text. */
public object Sizes {
    public val cardHeightSmall: Dp = 112.dp
    public val cardHeightLarge: Dp = 224.dp
    public val cardTopRow: Dp = 28.dp
    public val roomCardHeight: Dp = 236.dp
    public val roomLightDisc: Dp = 64.dp
    public val roomLightBarHeight: Dp = 80.dp
    public val handleDisc: Dp = 36.dp
    public val topBarHeight: Dp = 56.dp
    public val backDisc: Dp = 48.dp
    public val sheetGrip: DpSize = DpSize(width = 40.dp, height = 4.dp)

    /** The grip area at the top of a sheet; the grip is centred in it. */
    public val sheetGripArea: Dp = 28.dp
    public val buttonHeight: Dp = 48.dp
    public val buttonHeightLarge: Dp = 64.dp
    public val fieldHeight: Dp = 56.dp
    public val rowHeight: Dp = 72.dp
    public val swatch: Dp = 52.dp
    public val swatchColumn: Dp = 60.dp
    public val weatherHeight: Dp = 96.dp
    public val forecastDay: Dp = 48.dp

    /** Least width of the weather block's temperature and condition column. */
    public val weatherNowText: Dp = 76.dp
    public val editBarEntry: Dp = 64.dp
    public val imageThumb: Dp = 40.dp
    public val imageThumbLarge: Dp = 64.dp

    /** Media art on a wide card (components 3.9; named here, the specification gives only the value). */
    public val artSmall: Dp = 64.dp

    /** Media art on a large card (components 3.9; named here, the specification gives only the value). */
    public val artLarge: Dp = 120.dp
    public val pressedScale: Float = 0.97f
    public val editScale: Float = 0.94f
    public val holdTick: Dp = 12.dp
    public val roomCardMinWidth: Dp = 240.dp
    public val roomTitleImageOffset: Dp = 152.dp
    public val greetingHeight: Dp = 24.dp
    public val sectionHeadingHeight: Dp = 40.dp
    public val groupHeadingHeight: Dp = 40.dp
    public val updateRowHeight: Dp = 64.dp
    public val sheetTopOffset: Dp = 56.dp
    public val brightnessSlabHeight: Dp = 96.dp
    public val volumeSlabHeight: Dp = 72.dp
    public val knobWidth: Dp = 4.dp
    public val coverSlabWidth: Dp = 152.dp
    public val coverSlabHeight: Dp = 220.dp
    public val transportSmall: Dp = 56.dp
    public val transportMain: Dp = 80.dp
    public val choiceTileHeight: Dp = 72.dp
    public val sizeTileHeight: Dp = 96.dp
    public val silhouetteSmall: DpSize = DpSize(width = 20.dp, height = 20.dp)
    public val silhouetteWide: DpSize = DpSize(width = 44.dp, height = 20.dp)
    public val silhouetteLarge: DpSize = DpSize(width = 44.dp, height = 44.dp)
    public val rowHeightCompact: Dp = 56.dp
    public val backdropTileWidth: Dp = 104.dp
    public val backdropTileHeight: Dp = 136.dp
    public val serverRowHeight: Dp = 80.dp
    public val progressHeight: Dp = 8.dp

    /** The widest line of centred prose in empty and error states. */
    public val proseMaxWidth: Dp = 280.dp

    /** The greeting slot while it holds the update notice: the touch target. */
    public val updateNoticeHeight: Dp = 48.dp

    /** The inner edge band of the room row that turns it by one card during a move. */
    public val rowTurnZone: Dp = 48.dp

    /** The band at the top and bottom of a vertical list that scrolls it during a move. */
    public val dragScrollZone: Dp = 64.dp

    /** How far a vertical list scrolls per second during a move at the full depth of its band; linear in depth. */
    public val dragScrollSpeed: Dp = 1200.dp

    /** The crop sheet's largest zoom, a factor. */
    public val cropMaxZoom: Float = 4f

    /** A stored card image is a square of this many pixels. */
    public val cardImagePx: Int = 256
}
