package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/** Identifies a control. Opaque outside this module. */
@Serializable
@JvmInline
public value class ControlId(public val value: String)
