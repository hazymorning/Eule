package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.haclient.ControlKind
import java.time.Duration
import java.time.Instant

/** The time the tests hold for: a Monday morning in December, at ten, in UTC. */
internal val NOW: Instant = Instant.parse("2026-12-07T10:00:00Z")

/** [count] minutes from [NOW], before it where negative. */
internal fun minutes(count: Long): Instant = NOW.plus(Duration.ofMinutes(count))

/** An entry under [key], an open window unless [subject] says otherwise, with nothing more than the test needs. */
internal fun entry(
    key: String,
    subject: Subject = Subject.Open(key, ControlKind.Window),
    severity: Severity? = null,
    at: Instant? = null,
    isPast: Boolean = true,
    order: Int = 0,
    place: String? = null,
    alike: Alike? = null,
    ack: String? = null,
    isOnce: Boolean = false,
    server: ServerDismissal? = null,
): NowEntry =
    NowEntry(
        key = key,
        topic = NowTopic.Openings,
        subject = subject,
        severity = severity,
        at = at,
        isPast = isPast,
        order = order,
        place = place,
        alike = alike,
        ack = ack,
        isOnce = isOnce,
        server = server,
    )
