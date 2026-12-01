package io.github.hazymorning.zuhause.haclient

public sealed interface RedirectMatch {
    @Suppress("UseDataClass") // Not a data class, so the code never appears in a string.
    public class Code internal constructor(internal val code: String) : RedirectMatch

    /** Our redirect, but not for this request: discard it and load a new one. */
    public data object StateMismatch : RedirectMatch

    public data object None : RedirectMatch
}
