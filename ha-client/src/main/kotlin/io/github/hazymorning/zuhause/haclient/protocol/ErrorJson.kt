package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable

@Serializable
internal data class ErrorJson(val code: String, val message: String)
