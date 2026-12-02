package io.github.hazymorning.zuhause

import io.github.hazymorning.zuhause.haclient.Connection
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** What the connection note says; [asOf] is the time of the last known state. */
sealed interface ConnectionNotice {
    /** The link is up and Home Assistant is still starting; commands go through. */
    data object Starting : ConnectionNotice

    /** The link was lost and the app is retrying. */
    data object Reconnecting : ConnectionNotice

    /** Reconnecting for longer than the client waits before it calls the server unreachable. */
    data class Unreachable(val asOf: LocalTime) : ConnectionNotice

    /** The phone has no network. */
    data class Offline(val asOf: LocalTime) : ConnectionNotice

    /** The saved server is reachable only at home and the phone is away; it wins over the reconnecting cases. */
    data class HomeOnly(val asOf: LocalTime) : ConnectionNotice
}

/**
 * The connection notice of Home, All rooms and a room (screens 11.2), once the connection has not been Connected for
 * the notice delay; null while none shows. The "as of" is when the home was last live.
 */
fun AppState.connectionNotice(): ConnectionNotice? {
    val asOf = lastKnownAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime() }
    return when {
        !isNoticeShown -> null
        connection == Connection.Starting -> ConnectionNotice.Starting
        asOf == null -> ConnectionNotice.Reconnecting
        connection == Connection.Offline -> ConnectionNotice.Offline(asOf)
        homeOnlyAway -> ConnectionNotice.HomeOnly(asOf)
        isUnreachable -> ConnectionNotice.Unreachable(asOf)
        else -> ConnectionNotice.Reconnecting
    }
}

/** Cards and room lights take no command: the notice shows and commands cannot go through (screens 11.2). */
val AppState.areControlsDisabled: Boolean
    get() = isNoticeShown && connection != Connection.Starting
