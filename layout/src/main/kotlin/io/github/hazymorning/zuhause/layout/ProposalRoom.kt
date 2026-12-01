package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.serialization.Serializable

/** A room proposed from device names; [id] is `proposal/<classId>`. */
@Serializable
public data class ProposalRoom(public val id: RoomId, public val classId: String, public val name: String)
