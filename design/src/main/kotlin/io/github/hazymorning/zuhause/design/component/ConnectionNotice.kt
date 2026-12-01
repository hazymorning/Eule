package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Immutable
import java.time.LocalTime

/**
 * What the connection notice says (components 5.5), once the connection has not been Connected for
 * `Timing.noticeDelay`. [asOf] is the time of the last known state.
 */
@Immutable
public sealed interface ConnectionNotice {
    /** The link is up and Home Assistant is still starting; commands go through. */
    public data object Starting : ConnectionNotice

    /** The link was lost and the app is retrying, for less than `Timing.unreachableAfter`. */
    public data object Reconnecting : ConnectionNotice

    /** Reconnecting for longer than `Timing.unreachableAfter`. */
    public data class Unreachable(val asOf: LocalTime) : ConnectionNotice

    /** The phone has no network. */
    public data class Offline(val asOf: LocalTime) : ConnectionNotice

    /** The saved server is reachable only at home and the phone is away; it wins over the reconnecting cases. */
    public data class HomeOnly(val asOf: LocalTime) : ConnectionNotice
}
