package io.github.hazymorning.zuhause.haclient

/** The local route (Wi-Fi or Ethernet, with or without internet) and the internet route (the default network). */
public data class Routes(public val local: Route?, public val internet: Route?)
