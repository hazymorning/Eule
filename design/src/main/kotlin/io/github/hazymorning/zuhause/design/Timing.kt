package io.github.hazymorning.zuhause.design

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Behaviour timings that are not motion (components 0.2 and 0.3.2). */
public object Timing {
    /** A command not confirmed within this long turns from pending to error. */
    public val commandTimeout: Duration = 5.seconds
    public val errorDwell: Duration = 8.seconds
    public val sceneDoneDwell: Duration = 3.seconds

    /** A short line that replaces a state line ("Hold to unlock", "Not connected") stays this long. */
    public val stateLineDwell: Duration = 2.seconds
    public val undoDwell: Duration = 8.seconds
    public val stillRefresh: Duration = 10.seconds
    public val stillStale: Duration = 30.seconds
    public val climateDebounce: Duration = 600.milliseconds
    public val noticeDelay: Duration = 1.seconds
    public val unreachableAfter: Duration = 30.seconds
    public val discoveryWait: Duration = 6.seconds

    /** A hold that locks lasts the long-press timeout plus this. */
    public val lockHoldMargin: Duration = 400.milliseconds

    /** A hold that unlocks, or opens or closes a garage door or gate, lasts the long-press timeout plus this. */
    public val unlockHoldMargin: Duration = 800.milliseconds

    /** The hold track appears this long after touch-down. */
    public val holdReveal: Duration = 100.milliseconds

    /** At least this long between brightness or volume commands during a drag. */
    public val brightnessInterval: Duration = 150.milliseconds
    public val dropSlotDwell: Duration = 250.milliseconds
    public val rowTurnDwell: Duration = 400.milliseconds
}
