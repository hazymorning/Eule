package io.github.hazymorning.zuhause.design

import android.annotation.SuppressLint
import android.view.HapticFeedbackConstants.CLOCK_TICK
import android.view.HapticFeedbackConstants.CONFIRM
import android.view.HapticFeedbackConstants.CONTEXT_CLICK
import android.view.HapticFeedbackConstants.DRAG_START
import android.view.HapticFeedbackConstants.GESTURE_END
import android.view.HapticFeedbackConstants.LONG_PRESS
import android.view.HapticFeedbackConstants.REJECT
import android.view.HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
import android.view.HapticFeedbackConstants.SEGMENT_TICK
import android.view.HapticFeedbackConstants.TOGGLE_OFF
import android.view.HapticFeedbackConstants.TOGGLE_ON
import android.view.HapticFeedbackConstants.VIRTUAL_KEY

/**
 * The haptic of every interaction (foundations 13). Constants newer than API 29 are inlined here
 * but played only on the API level of their column ([Haptic.play]), hence the suppression.
 */
@SuppressLint("InlinedApi")
public object Haptics {
    public val toggleOn: Haptic = Haptic(api34 = TOGGLE_ON, api30 = CONFIRM, api29 = VIRTUAL_KEY)
    public val toggleOff: Haptic = Haptic(api34 = TOGGLE_OFF, api30 = CONFIRM, api29 = VIRTUAL_KEY)
    public val run: Haptic = Haptic(api34 = CONFIRM, api30 = CONFIRM, api29 = VIRTUAL_KEY)
    public val choose: Haptic = Haptic(api34 = SEGMENT_TICK, api30 = CLOCK_TICK, api29 = CLOCK_TICK)
    public val error: Haptic = Haptic(api34 = REJECT, api30 = REJECT, api29 = LONG_PRESS)
    public val notConnected: Haptic = Haptic(api34 = REJECT, api30 = REJECT, api29 = LONG_PRESS)
    public val roomOpen: Haptic = Haptic(api34 = SEGMENT_FREQUENT_TICK, api30 = CLOCK_TICK, api29 = CLOCK_TICK)
    public val brightnessStep: Haptic = Haptic(api34 = SEGMENT_FREQUENT_TICK, api30 = CLOCK_TICK, api29 = CLOCK_TICK)
    public val brightnessEnd: Haptic = Haptic(api34 = SEGMENT_TICK, api30 = CONTEXT_CLICK, api29 = CONTEXT_CLICK)
    public val holdTick: Haptic = Haptic(api34 = SEGMENT_TICK, api30 = CLOCK_TICK, api29 = CLOCK_TICK)
    public val holdDone: Haptic = Haptic(api34 = CONFIRM, api30 = CONFIRM, api29 = LONG_PRESS)
    public val holdCancel: Haptic = Haptic(api34 = REJECT, api30 = REJECT, api29 = CLOCK_TICK)
    public val editStart: Haptic = Haptic(api34 = LONG_PRESS, api30 = LONG_PRESS, api29 = LONG_PRESS)
    public val dragStart: Haptic = Haptic(api34 = DRAG_START, api30 = LONG_PRESS, api29 = LONG_PRESS)
    public val dragSlot: Haptic = Haptic(api34 = SEGMENT_TICK, api30 = CLOCK_TICK, api29 = CLOCK_TICK)
    public val dragDrop: Haptic = Haptic(api34 = GESTURE_END, api30 = GESTURE_END, api29 = VIRTUAL_KEY)
    public val undo: Haptic = Haptic(api34 = CONFIRM, api30 = CONFIRM, api29 = VIRTUAL_KEY)
}
