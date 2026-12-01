package io.github.hazymorning.zuhause.haclient

/** An address on a route that the client may try. [isInternal] when it is the home address. */
internal data class AddressCandidate(
    val address: Address,
    val route: Route,
    val proof: AddressProof,
    val isInternal: Boolean,
)
