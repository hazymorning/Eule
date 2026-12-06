package io.github.hazymorning.zuhause.layout

import kotlinx.serialization.Serializable

/**
 * Identifies a group: `<roomId>/<topic>`, or a created one's UUID. Groups of earlier versions, `<roomId>/all` and
 * `<roomId>/word/<classId>`, live on only in stored changes, which then find the group of their card's topic.
 */
@Serializable
@JvmInline
public value class GroupId(public val value: String)
