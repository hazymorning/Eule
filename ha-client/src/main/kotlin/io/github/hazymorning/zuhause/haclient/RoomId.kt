package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
public value class RoomId(public val value: String)
