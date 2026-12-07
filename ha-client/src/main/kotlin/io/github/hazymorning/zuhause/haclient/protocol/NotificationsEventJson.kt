package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The event of a `persistent_notification/subscribe` subscription: `current` holds every notification, `added`,
 * `updated` and `removed` the ones they name.
 */
@Serializable
internal data class NotificationsEventJson(
    val type: String,
    val notifications: Map<String, NotificationJson> = emptyMap(),
)

/** One notification; [message] is Markdown, [createdAt] a time in ISO 8601. */
@Serializable
internal data class NotificationJson(
    @SerialName("notification_id") val notificationId: String,
    val title: String? = null,
    val message: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)
