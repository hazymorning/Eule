package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.CurrentUserJson
import io.github.hazymorning.zuhause.haclient.protocol.CurrentUserMessage
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.serialization.json.decodeFromJsonElement

/** Someone signed in to Home Assistant; [isAdmin] when they are an administrator, who alone may change the home. */
public data class User(public val id: String, public val name: String, public val isAdmin: Boolean)

/** Who is signed in; null when it cannot be asked now. */
public suspend fun HomeAssistantClient.user(): User? =
    loop.ask { CurrentUserMessage(it) }?.let { answer ->
        val user = protocolJson.decodeFromJsonElement<CurrentUserJson>(answer)
        User(id = user.id, name = user.name.orEmpty(), isAdmin = user.isAdmin)
    }
