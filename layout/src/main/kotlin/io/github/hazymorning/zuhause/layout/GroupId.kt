package io.github.hazymorning.zuhause.layout

import kotlinx.serialization.Serializable

/** Identifies a group: `<roomId>/<topic>`, `<roomId>/all`, `<roomId>/word/<classId>`, or a created group's UUID. */
@Serializable
@JvmInline
public value class GroupId(public val value: String)
