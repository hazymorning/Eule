package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.CallServiceMessage
import io.github.hazymorning.zuhause.haclient.protocol.NotificationJson
import io.github.hazymorning.zuhause.haclient.protocol.NotificationsEventJson
import io.github.hazymorning.zuhause.haclient.protocol.PersistentNotificationSubscribeMessage
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import java.time.Instant

/**
 * A notification Home Assistant shows everyone until someone dismisses it, such as one an integration or an automation
 * leaves. [message] is Markdown; [title] is null where it has none.
 */
public data class Notification(
    public val id: String,
    public val title: String?,
    public val message: String,
    public val createdAt: Instant,
)

/**
 * Home Assistant's notifications while collected, the one that came or changed last last; empty until the server has
 * sent them. The subscription is made on each socket that comes to serve and ended once collection stops.
 */
public val HomeAssistantClient.notifications: Flow<List<Notification>>
    get() =
        loop
            .subscription { PersistentNotificationSubscribeMessage(it) }
            .runningFold(emptyMap<String, Notification>()) { shown, event ->
                shown.changedBy(protocolJson.decodeFromJsonElement(event))
            }.map { it.values.toList() }

/** Dismisses [notification] for everyone, as Home Assistant's own list does; false when the server did not take it. */
public suspend fun HomeAssistantClient.dismiss(notification: Notification): Boolean =
    loop.tell { id ->
        val data = JsonObject(mapOf("notification_id" to JsonPrimitive(notification.id)))
        CallServiceMessage(id = id, domain = "persistent_notification", service = "dismiss", serviceData = data)
    }

// `current` holds them all; one that is added or updated comes last.
private fun Map<String, Notification>.changedBy(event: NotificationsEventJson): Map<String, Notification> {
    val named = event.notifications.mapValues { (_, json) -> json.toNotification() }
    return when (event.type) {
        CURRENT -> named
        REMOVED -> this - named.keys
        else -> this - named.keys + named
    }
}

// A notification without its time counts as one that has just come.
private fun NotificationJson.toNotification(): Notification =
    Notification(
        id = notificationId,
        title = title,
        message = message,
        createdAt = createdAt?.isoInstant() ?: Instant.now(),
    )

private const val CURRENT = "current"
private const val REMOVED = "removed"
