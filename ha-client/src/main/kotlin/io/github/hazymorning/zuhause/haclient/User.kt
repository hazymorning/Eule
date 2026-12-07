package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.CurrentUserJson
import io.github.hazymorning.zuhause.haclient.protocol.CurrentUserMessage
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement

/** Someone signed in to Home Assistant; [isAdmin] when they are an administrator, who alone may change the home. */
public data class User(public val id: String, public val name: String, public val isAdmin: Boolean)

/** Who is signed in; null when it cannot be asked now. */
public suspend fun HomeAssistantClient.user(): User? = loop.ask { CurrentUserMessage(it) }?.toUser()

/**
 * Who is signed in while collected, asked on each socket that comes to serve, so that rights given or taken show with
 * the next; nothing comes from a socket that does not answer.
 */
public val HomeAssistantClient.signedIn: Flow<User>
    get() = loop.following { pass -> flow { pass.request { CurrentUserMessage(it) }?.let { emit(it.toUser()) } } }

private fun JsonElement.toUser(): User {
    val user = protocolJson.decodeFromJsonElement<CurrentUserJson>(this)
    return User(id = user.id, name = user.name.orEmpty(), isAdmin = user.isAdmin)
}
