package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable

@Serializable
internal data class NetworkUrlJson(
    val internal: String? = null,
    val external: String? = null,
    val cloud: String? = null,
)
