package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Home Assistant's notifications: all of them at once, then each change as it comes ([NotificationsEventJson]). */
@Serializable
@SerialName("persistent_notification/subscribe")
internal data class PersistentNotificationSubscribeMessage(val id: Int) : ClientMessage
