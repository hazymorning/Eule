package io.github.hazymorning.zuhause.haclient

/** How [FakeServer] lets a socket go wrong. */
internal enum class Fault {
    /** The server goes away between asking for the access token and judging it, as when it restarts. */
    ClosesAfterAuthRequired,

    /** Something other than Home Assistant answers on the socket first. */
    NotJson,
}
