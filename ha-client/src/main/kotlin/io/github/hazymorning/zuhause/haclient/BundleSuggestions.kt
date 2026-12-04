package io.github.hazymorning.zuhause.haclient

/**
 * The players that look like one speaker or TV the server knows more than once, each as a bundle to suggest: those of
 * one device or of devices the server links as one unit, and those of one name once the words that name an integration
 * or a kind of player are left out ("Kitchen", "Kitchen (DLNA)", "Kitchen speaker"), from different integrations, in
 * one room or without one. Players of a bundle that holds take no part, nor group players, nor hidden ones.
 */
public fun Home.suggestedBundles(): List<PlayerBundle> {
    val raw = bundling?.raw ?: structure
    val taken = bundling?.bundles.orEmpty().flatMapTo(mutableSetOf()) { it.members }
    val players =
        raw.controls.values.filter { control ->
            val isPlayer = control.cardType == CardType.Media && !control.isAuxiliary
            isPlayer && !control.capabilities.isGroup && control.id !in taken
        }
    return suggestedBundles(players, raw.devices)
}

/**
 * The bundles to suggest among [players] on [devices], as [Home.suggestedBundles] says, in the order of their main
 * players' names. Each main player is the one that takes a TV's keys, else Music Assistant's, which holds its queue,
 * else one the user named, else the one that can do most, else the one of the shortest name; the others follow by id.
 */
internal fun suggestedBundles(players: List<Control>, devices: List<Device>): List<PlayerBundle> {
    val sorted = players.sortedBy { it.id.value }
    val byId = devices.associateBy { it.id }
    val units = Units(sorted.size)
    val firstOn = HashMap<DeviceId, Int>()
    sorted.forEachIndexed { index, player ->
        val device = player.device ?: return@forEachIndexed
        (listOf(device) + byId[device]?.linked.orEmpty()).forEach { unit ->
            val first = firstOn[unit]
            if (first == null) firstOn[unit] = index else units.join(first, index)
        }
    }
    val names = sorted.map { bundleName(it.name.ifEmpty { it.device?.let(byId::get)?.name.orEmpty() }) }
    val rooms = sorted.map { it.room ?: it.device?.let(byId::get)?.room }
    for (i in sorted.indices) {
        for (j in i + 1 until sorted.size) {
            val isSameName = names[i].isNotEmpty() && names[i] == names[j]
            val isSamePlace = rooms[i] == null || rooms[j] == null || rooms[i] == rooms[j]
            val integration = sorted[i].integration
            val isOther = integration.isEmpty() || integration != sorted[j].integration
            if (isSameName && isSamePlace && isOther) units.join(i, j)
        }
    }
    return sorted.indices
        .groupBy(units::find)
        .values
        .filter { it.size > 1 }
        .map { unit ->
            val members = unit.map(sorted::get)
            val main = members.minWith(mainFirst)
            PlayerBundle(main = main.id, members = listOf(main.id) + (members - main).map { it.id })
        }.sortedBy { bundle -> sorted.first { it.id == bundle.main }.name.lowercase() }
}

/**
 * [name] as players of one speaker share it: in lower case, without the words that name an integration or a kind of
 * player, its other words one space apart; empty when nothing else is left, as of "Spotify".
 */
public fun bundleName(name: String): String =
    name
        .lowercase()
        .split(SEPARATORS)
        .filter { it.isNotEmpty() && it !in INTEGRATION_WORDS }
        .joinToString(" ")

private val mainFirst: Comparator<Control> =
    compareBy<Control>(
        { it.remote == null && it.kind != ControlKind.Tv },
        { it.integration != MUSIC_ASSISTANT },
        { !it.isUserNamed },
        { -it.capabilities.abilities },
        { it.name.length },
        { it.id.value },
    )

private val Capabilities.abilities: Int
    get() = listOf(canPlay, canPause, canSkipNext, canSetVolume, canSelectSource, canSwitch, canGroup).count { it }

// Players as units of one speaker or TV, joined two at a time, each unit known by its first player's index.
private class Units(size: Int) {
    private val parent = IntArray(size) { it }

    fun find(index: Int): Int {
        var at = index
        while (parent[at] != at) at = parent[at]
        return at
    }

    fun join(a: Int, b: Int) {
        val first = find(a)
        val second = find(b)
        if (first != second) parent[maxOf(first, second)] = minOf(first, second)
    }
}

private const val MUSIC_ASSISTANT = "music_assistant"

private val SEPARATORS = Regex("""[\s_\-–—·:|/,.()\[\]]+""")

// Words that name an integration or a kind of player rather than the speaker.
private val INTEGRATION_WORDS =
    setOf(
        "airplay", "assistant", "audio", "bluesound", "cast", "chromecast", "connect", "dlna", "dmr", "heos",
        "lautsprecher", "linkplay", "lms", "ma", "mass", "media", "mediaplayer", "music", "musiccast", "musik",
        "player", "renderer", "slimproto", "snapcast", "snapclient", "sonos", "speaker", "spotify", "squeezebox",
        "squeezelite", "upnp", "wiim",
    )
