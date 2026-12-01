package io.github.hazymorning.zuhause.haclient

/** Why a command did not take effect. */
public sealed interface CommandError {
    public data object NotConnected : CommandError

    /** The link broke while the command was on its way; it may or may not have happened. */
    public data object ConnectionLost : CommandError

    public data object TimedOut : CommandError

    /** The server accepted the command, but the control did not follow. */
    public data object NoEffect : CommandError

    /** [reason] is the server's own message. */
    public data class Rejected(public val reason: String?) : CommandError
}
