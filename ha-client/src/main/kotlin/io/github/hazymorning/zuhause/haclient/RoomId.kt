package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
public value class RoomId(public val value: String) {
    public companion object {
        /** The room for cards no other room holds. Area ids are slugs, so none can be this one. */
        public val More: RoomId = RoomId("@more")
    }
}
