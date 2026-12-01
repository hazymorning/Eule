package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
public value class DeviceId(public val value: String)
