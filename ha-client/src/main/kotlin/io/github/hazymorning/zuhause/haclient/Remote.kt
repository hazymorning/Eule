package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/** How a TV takes remote keys: [control] receives them, each under the name its integration knows it by. */
@Serializable
public data class Remote(public val control: ControlId, internal val names: Map<RemoteKey, String>) {
    public val keys: Set<RemoteKey> get() = names.keys
}
