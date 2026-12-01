package io.github.hazymorning.zuhause.haclient

/** The address the connection uses now; [isInternal] while it runs on the home network. */
public data class ActiveAddress(public val address: Address, public val isInternal: Boolean)
