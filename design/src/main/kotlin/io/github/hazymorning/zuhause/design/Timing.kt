package io.github.hazymorning.zuhause.design

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Behaviour timings that are not motion (components 0.2 and 0.3.2). */
public object Timing {
    public val errorDwell: Duration = 8.seconds
    public val stillRefresh: Duration = 10.seconds
    public val climateDebounce: Duration = 600.milliseconds
    public val noticeDelay: Duration = 1.seconds
    public val unreachableAfter: Duration = 30.seconds
    public val discoveryWait: Duration = 6.seconds

    /** At least this long between brightness or volume commands during a drag. */
    public val brightnessInterval: Duration = 150.milliseconds
}
