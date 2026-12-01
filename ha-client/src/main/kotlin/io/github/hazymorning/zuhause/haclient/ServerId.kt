package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/** The uuid the server announces. It identifies the server across address changes. */
@Serializable
@JvmInline
public value class ServerId(public val value: String)
