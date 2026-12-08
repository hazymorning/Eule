package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.DeviceJson
import io.github.hazymorning.zuhause.haclient.protocol.EntityJson
import kotlinx.serialization.json.JsonObject
import java.util.Locale

/**
 * The names Home Assistant shows for its controls, made as it makes them, so that the app shows each thing by the name
 * it has there and by no other: never trimmed of a room's name, never put together anew, never replaced by a maker's or
 * a model's.
 *
 * Since 2026.10 Home Assistant names a control by its parts wherever it shows one that the user gave no name of its own
 * there, as on a card (its frontend's computeEntityNameDisplay, and its apps for Android and iOS): the name of the
 * device the control belongs to, if the control takes it, then the control's own name. A control takes its device's
 * name while it lies in no area of its own (its next name part is its device), or when it has no name of its own, as a
 * device's main control has none; a device that is part of another and lies in no area of its own puts the other's
 * name in front in turn. Before 2026.10 Home Assistant told no parts and showed the friendly name, and so does the app
 * then, and for a control the registry holds no entry for.
 */
internal class Names(entities: List<EntityJson>, devices: List<DeviceJson>) {
    private val devices = devices.associateBy { it.id }
    private val isByParts = entities.any { it.nextNamePart != null } || devices.any { it.nextNamePart != null }

    /** The name Home Assistant shows for [entity], whose state has [attributes]. */
    fun of(entity: EntityJson, attributes: JsonObject?): String {
        val friendly = attributes?.string("friendly_name")
        val shown = friendly ?: entity.name ?: entity.originalName ?: objectName(entity.entityId)
        if (!isByParts) return shown
        val device = entity.deviceId?.let(devices::get)
        val own = entity.ownName(device, friendly)
        val isOfDevice = entity.nextNamePart == DEVICE_PART
        val parent =
            device?.parentDeviceId?.let(devices::get)?.takeIf { isOfDevice && device.nextNamePart == PARENT_PART }
        val deviceName = device?.takeIf { isOfDevice || own == null }?.shownName
        val parts = listOf(parent?.shownName, deviceName, own).filterNot { it.isNullOrEmpty() }
        return parts.joinToString(" ").ifEmpty { shown }
    }
}

/** The name Home Assistant shows for a control the registry holds no entry for: its friendly name. */
internal fun stateName(entityId: String, attributes: JsonObject): String =
    attributes.string("friendly_name") ?: objectName(entityId)

/**
 * The name Home Assistant shows for [control] where its device's name stands above it, as on the device's page: its
 * name without the words that name its device in front, its device's own and those of the device that one is part of,
 * as its frontend takes them off there (computeEntityEntryName), such as "Power" for "Smart plug 3 Power". A name that
 * says no more than its device's, as a device's main control's, and one that does not start with its device's stay
 * whole.
 */
public fun Home.nameUnderDevice(control: Control): String {
    val device = devices.firstOrNull { it.id == control.device } ?: return control.name
    val parent = devices.firstOrNull { it.id == device.parent }
    val afterParent = parent?.let { withoutPrefix(control.name, it.name) }?.ifEmpty { null } ?: control.name
    return withoutPrefix(afterParent, device.name)?.ifEmpty { null } ?: control.name.ifEmpty { device.name }
}

/** The name Home Assistant shows for a device: the user's, else its integration's. */
internal val DeviceJson.shownName: String? get() = givenName?.trim()

// The device's name as Home Assistant keeps it, before it trims it for showing.
private val DeviceJson.givenName: String? get() = nameByUser?.ifEmpty { null } ?: name

// Home Assistant names a control without a friendly name by its object id, its words parted by spaces.
private fun objectName(entityId: String): String = entityId.substringAfter('.').replace('_', ' ')

// The control's own name as Home Assistant keeps it (its entity name): the user's, else its integration's, without the
// device's name that an integration naming its controls the old way starts it with; none where that leaves nothing.
private fun EntityJson.ownName(device: DeviceJson?, friendly: String?): String? {
    val original = originalName?.let { original -> device?.let { unprefixed(original, it, friendly) } ?: original }
    return (name ?: original)?.ifEmpty { null }
}

// An integration naming its controls the old way gives a control its whole name, often starting with the device's;
// Home Assistant shows the friendly name of such a control without the device's name in front, where it shows the
// device's name and the control's own of every other control.
private fun unprefixed(original: String, device: DeviceJson, friendly: String?): String? {
    val isOldWay = friendly != null && friendly != "${device.givenName} $original"
    if (!isOldWay) return null
    val names = listOfNotNull(device.nameByUser, device.name).filter { it.isNotEmpty() }
    // The longer name first, as one can start with the other.
    val longestFirst = names.sortedByDescending { it.lowercase(Locale.ROOT).length }
    return longestFirst.firstNotNullOfOrNull { withoutPrefix(original, it) }
}

/**
 * [name] without [prefix] and the spaces, hyphens and colons after it, its first letter made capital where its first
 * word is all small letters, as Home Assistant takes a device's name off a control's: empty where nothing follows the
 * prefix, null where [name] does not start with [prefix], in any case, and a separator.
 */
internal fun withoutPrefix(name: String, prefix: String): String? {
    if (name.isEmpty() || prefix.isEmpty() || !name.startsWith(prefix, ignoreCase = true)) return null
    val rest = name.substring(prefix.length)
    val stripped = rest.trimStart(' ', '-', ':')
    return when {
        stripped.isEmpty() -> ""
        stripped.length == rest.length -> null
        stripped.substringBefore(' ').isAllSmall -> stripped.replaceFirstChar { it.uppercase() }
        else -> stripped
    }
}

// Whether a word has a letter with a case, and every such letter is small.
private val String.isAllSmall: Boolean
    get() {
        val cased = filter { it.isUpperCase() || it.isLowerCase() || it.isTitleCase() }
        return cased.isNotEmpty() && cased.all(Char::isLowerCase)
    }

private const val DEVICE_PART = "device"
private const val PARENT_PART = "parent_device"
