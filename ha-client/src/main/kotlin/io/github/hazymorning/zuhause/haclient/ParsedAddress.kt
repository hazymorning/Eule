package io.github.hazymorning.zuhause.haclient

public sealed interface ParsedAddress {
    /** [probeOrder] lists the addresses to ask, best first. */
    public data class Valid(public val probeOrder: List<Address>) : ParsedAddress

    /** Plain http to a host that is not local is refused. */
    public data object NeedsHttps : ParsedAddress

    public data object Invalid : ParsedAddress
}
