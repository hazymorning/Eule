package io.github.hazymorning.zuhause.design

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Behaviour timings that are not motion (components 0.2 and 0.3.2). */
public object Timing {
    public val errorDwell: Duration = 8.seconds

    /** How old a camera's still on its card grows before it is fetched again, while the card is on screen. */
    public val stillRefresh: Duration = 10.seconds

    /** How old the larger still of a camera's open sheet grows before it is fetched again. */
    public val stillRefreshOpen: Duration = 2.seconds

    /** How far back a sensor's graph reaches, and how long its sheet waits to ask again when no history came. */
    public val historySpan: Duration = 24.hours
    public val historyRetry: Duration = 5.seconds

    public val climateDebounce: Duration = 600.milliseconds
    public val noticeDelay: Duration = 1.seconds

    /**
     * How long the connection note waits while the link first comes up after the app starts or comes back, which takes
     * a few seconds away from home: the home as last seen stands calmly meanwhile, and a tap goes through once the link
     * is up. A link that was up in the meantime and goes down is told after [noticeDelay].
     */
    public val linkGrace: Duration = 5.seconds

    /**
     * How long a cold start's splash screen waits at most for the pictures of Home's rooms to decode, so that its first
     * frame shows them in place; a picture that takes longer fades in when it comes.
     */
    public val startPictures: Duration = 400.milliseconds
    public val unreachableAfter: Duration = 30.seconds
    public val discoveryWait: Duration = 6.seconds

    /** At least this long between the values a drag shows on a light or a speaker before the finger lifts. */
    public val followInterval: Duration = 300.milliseconds

    /** How long a shortcut tapped on the launcher waits for the home to be live; later it would act by surprise. */
    public val shortcutWait: Duration = 20.seconds

    /** How long a control keeps the value it was let go at while Home Assistant reports no new one. */
    public val settle: Duration = 3.seconds

    /** How long the note after "All off" offers to undo it. */
    public val undoDwell: Duration = 6.seconds

    /** How long a note that only says what happened stays, such as what Undo took back in edit mode. */
    public val noteDwell: Duration = 3.seconds

    /**
     * How long a card being moved rests near a list's edge before the list scrolls under it, and how long the list
     * then takes to come up to its speed.
     */
    public val scrollDwell: Duration = 300.milliseconds
    public val scrollRamp: Duration = 300.milliseconds

    /**
     * How long a card handed from one section to another in edit mode waits there to come; past it, nothing came of
     * the move, and the card goes back.
     */
    public val handover: Duration = 600.milliseconds

    /**
     * How long a finger holds a key of the remote, such as an arrow or the volume, or rests on its touchpad after a
     * swipe, before the key repeats.
     */
    public val remoteHold: Duration = 400.milliseconds

    /** How often a key of the remote repeats while the finger holds it. */
    public val remoteRepeat: Duration = 150.milliseconds
}
