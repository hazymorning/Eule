package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.CallServiceMessage
import io.github.hazymorning.zuhause.haclient.protocol.TargetJson
import kotlinx.serialization.json.JsonObject
import java.time.Instant
import kotlin.math.roundToInt

/**
 * An update Home Assistant offers, such as a device's firmware, an add-on or Home Assistant itself, from the version
 * [installed] to [latest]: [title] is what the update itself calls what it updates, where it does, [name] the name of
 * its entity. While it installs ([isInstalling]), [progress] tells how far, in percent, where it says. [canInstall]
 * where it can be installed from here, [installsItself] where it is installed without anyone asking. [changedAt] is
 * when it came.
 */
public data class PendingUpdate(
    public val id: ControlId,
    public val title: String?,
    public val name: String,
    public val installed: String?,
    public val latest: String?,
    public val isInstalling: Boolean,
    public val progress: Int?,
    public val canInstall: Boolean,
    public val installsItself: Boolean,
    public val device: DeviceId?,
    public val changedAt: Instant?,
)

/**
 * Asks Home Assistant to install [update], as its own update dialog does; only an administrator may. The update then
 * shows itself installing and goes once it is installed. False when the server refused or has not answered yet.
 */
public suspend fun HomeAssistantClient.install(update: PendingUpdate): Boolean = loop.tell { call(it, update, INSTALL) }

/** Skips the version [update] offers, so that Home Assistant offers it no more; false when the server did not. */
public suspend fun HomeAssistantClient.skip(update: PendingUpdate): Boolean = loop.tell { call(it, update, SKIP) }

/** The updates the server offers now, in its order: one skipped or installed is off, and not among them. */
internal fun Source.updates(): List<PendingUpdate> {
    val devices = entities.associate { it.entityId to it.deviceId }
    return states.values
        .filter { it.entityId.substringBefore('.') == DOMAIN && it.state == "on" }
        .map { state ->
            val attributes = state.attributes
            PendingUpdate(
                id = ControlId(state.entityId),
                title = attributes.string("title")?.takeIf { it.isNotEmpty() },
                name = attributes.string("friendly_name").orEmpty(),
                installed = attributes.string("installed_version"),
                latest = attributes.string("latest_version"),
                isInstalling = attributes.boolean("in_progress") == true,
                progress = attributes.double("update_percentage")?.roundToInt(),
                canInstall = attributes.hasFeature(UPDATE_INSTALL),
                installsItself = attributes.boolean("auto_update") == true,
                device = devices[state.entityId]?.let(::DeviceId),
                changedAt = state.changedInstant,
            )
        }
}

private fun call(id: Int, update: PendingUpdate, service: String) =
    CallServiceMessage(
        id = id,
        domain = DOMAIN,
        service = service,
        serviceData = JsonObject(emptyMap()),
        target = TargetJson(listOf(update.id.value)),
    )

private const val DOMAIN = "update"
private const val INSTALL = "install"
private const val SKIP = "skip"

// UpdateEntityFeature.INSTALL.
private const val UPDATE_INSTALL = 1L
