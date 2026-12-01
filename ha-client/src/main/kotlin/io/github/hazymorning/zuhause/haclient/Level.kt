package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/** A storey; [number] orders levels from the ground up, with the ground at 0. */
@Serializable
public data class Level(public val id: LevelId, public val name: String, public val number: Int?)
