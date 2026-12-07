package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * The event of a `frontend/subscribe_system_data` or `frontend/subscribe_user_data` subscription; [value] is null while
 * nothing is kept.
 */
@Serializable
internal data class KeptValueJson(val value: JsonElement? = null)
