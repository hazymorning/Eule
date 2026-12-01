package io.github.hazymorning.zuhause

import io.github.hazymorning.zuhause.design.component.ConnectionNotice
import io.github.hazymorning.zuhause.haclient.Connection
import java.time.Instant
import java.time.ZoneId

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
