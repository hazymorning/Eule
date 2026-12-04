package io.github.hazymorning.zuhause.haclient

/**
 * A home's structure with its [bundles] standing in for their members: each main player can do what its members can
 * between them, the others are hidden. [raw] is the structure as the server gives it. One is built per structure and
 * bundles ([of]), so a bundled home keeps its structure, and with it its layout, while only states change.
 */
internal class Bundling private constructor(val raw: Structure, private val wanted: List<PlayerBundle>) {
    /** The bundles that hold: each of two players or more the home has, none of them in another bundle as well. */
    val bundles: List<PlayerBundle> = holding(raw.controls, wanted)

    private val resolved: Map<ControlId, Resolved> = bundles.associate { it.main to Resolved(it, raw.controls) }

    // The main player of each member's bundle, the main's own too.
    private val mainOf: Map<ControlId, ControlId> = bundles.flatMap { b -> b.members.map { it to b.main } }.toMap()

    val structure: Structure = raw.copy(controls = raw.controls.mapValues { (id, control) -> composed(id, control) })

    /** [states] with each bundle's main player in the state its members make together, and groups of mains. */
    fun states(states: Map<ControlId, ControlState>): Map<ControlId, ControlState> {
        val composed = states.toMutableMap()
        resolved.values.forEach { composed[it.bundle.main] = it.state(states) }
        composed.replaceAll { _, state -> state.withMains() }
        return composed
    }

    /** [pending] with each bundle's main player while a command to one of its members is. */
    fun pending(pending: Set<ControlId>): Set<ControlId> {
        val mains = pending.mapNotNullTo(mutableSetOf()) { mainOf[it] }
        return if (mains.isEmpty()) pending else pending + mains
    }

    /** [errors] with each bundle's main player failing as its member did, unless it failed itself. */
    fun errors(errors: Map<ControlId, CommandError>): Map<ControlId, CommandError> {
        val ofMains = errors.mapNotNull { (id, error) -> mainOf[id]?.takeIf { it != id }?.let { it to error } }.toMap()
        return if (ofMains.isEmpty()) errors else ofMains + errors
    }

    /**
     * [command] with each main player it names replaced by the member that takes it: on and off, the volume and the
     * inputs by their roles, playback by the member that plays or else the first that can, a group by the member that
     * can join one. Off also goes to the member that plays, so that what it plays ends with the bundle. [states] are
     * the members' own.
     */
    fun routed(command: Command, states: Map<ControlId, ControlState>): Command {
        val named = command.controls + (command as? Command.Join)?.members.orEmpty()
        if (named.none { it in resolved }) return command
        val toAll = { ids: List<ControlId>, pick: (Resolved) -> List<ControlId> ->
            ids.flatMap { id -> resolved[id]?.let(pick)?.ifEmpty { null } ?: listOf(id) }.distinct()
        }
        val to = { ids: List<ControlId>, pick: (Resolved) -> ControlId? -> toAll(ids) { listOfNotNull(pick(it)) } }
        val playback = { can: (Capabilities) -> Boolean -> { it: Resolved -> it.playback(states, can) } }
        return when (command) {
            is Command.TurnOn -> command.copy(controls = to(command.controls) { it.power })
            is Command.TurnOff -> command.copy(controls = toAll(command.controls) { it.off(states) })
            is Command.SetVolume -> command.copy(controls = to(command.controls) { it.volume })
            is Command.StepVolume -> command.copy(controls = to(command.controls) { it.volume })
            is Command.SetMuted -> command.copy(controls = to(command.controls) { it.volume })
            is Command.SelectSource -> command.copy(controls = to(command.controls) { it.sources })
            is Command.Play -> command.copy(controls = to(command.controls, playback { it.canPlay }))
            is Command.Pause -> command.copy(controls = to(command.controls, playback { it.canPause }))
            is Command.SkipNext -> command.copy(controls = to(command.controls, playback { it.canSkipNext }))
            is Command.SkipPrevious -> command.copy(controls = to(command.controls, playback { it.canSkipPrevious }))
            is Command.Seek -> command.copy(controls = to(command.controls, playback { it.canSeek }))
            is Command.Join -> {
                val leader = to(listOf(command.leader)) { it.grouping }.single()
                Command.Join(leader = leader, members = to(command.members) { it.grouping } - leader)
            }

            is Command.Unjoin -> command.copy(controls = to(command.controls) { it.grouping })
            else -> command
        }
    }

    // A member hidden behind its main player, the main player with what its members can do between them, any other
    // control as it is.
    private fun composed(id: ControlId, control: Control): Control {
        val main = mainOf[id] ?: return control
        if (main != id) return control.copy(isAuxiliary = true)
        val bundle = resolved.getValue(id)
        val members = bundle.bundle.members.map(raw.controls::getValue)
        val all = members.map { it.capabilities }
        val role = { member: ControlId? -> member?.let { raw.controls.getValue(it).capabilities } }
        val volume = role(bundle.volume)
        val grouping = bundle.grouping?.let(raw.controls::getValue)
        return control.copy(
            capabilities =
            control.capabilities.copy(
                canPlay = all.any { it.canPlay },
                canPause = all.any { it.canPause },
                canSkipNext = all.any { it.canSkipNext },
                canSkipPrevious = all.any { it.canSkipPrevious },
                canSeek = all.any { it.canSeek },
                canSetVolume = volume?.canSetVolume == true,
                canStepVolume = volume?.canStepVolume == true,
                canMute = volume?.canMute == true,
                canSelectSource = role(bundle.sources)?.canSelectSource == true,
                canSwitch = role(bundle.power)?.canSwitch == true,
                canGroup = grouping != null,
            ),
            remote = control.remote ?: members.firstNotNullOfOrNull { it.remote },
            integration = grouping?.integration ?: control.integration,
            bundle = bundle.bundle.members,
        )
    }

    // A player's group naming the main player of each member of a bundle in it, once.
    private fun ControlState.withMains(): ControlState =
        if (this is ControlState.Media && group.any { it in mainOf }) {
            copy(group = group.map { mainOf[it] ?: it }.distinct())
        } else {
            this
        }

    internal companion object {
        // The bundling built last: a home's states change far more often than its structure or its bundles.
        @Volatile
        private var last: Bundling? = null

        /** The bundling of [raw] by [bundles], null when none of them holds. */
        fun of(raw: Structure, bundles: List<PlayerBundle>): Bundling? {
            if (bundles.isEmpty()) return null
            val cached = last
            val bundling =
                if (cached != null && cached.raw === raw && cached.wanted == bundles) {
                    cached
                } else {
                    Bundling(raw, bundles).also { last = it }
                }
            return bundling.takeIf { it.bundles.isNotEmpty() }
        }
    }
}

// A bundle with the member that takes each part, as far as one can.
private class Resolved(val bundle: PlayerBundle, private val controls: Map<ControlId, Control>) {
    val volume = bundle.memberFor(BundleRole.Volume, controls)
    val power = bundle.memberFor(BundleRole.Power, controls)
    val sources = bundle.memberFor(BundleRole.Sources, controls)
    val grouping = bundle.members.firstOrNull { controls.getValue(it).capabilities.canGroup }

    // The state of the whole bundle: what its leading member plays, else on while its member for on and off is on, or
    // without one while any member is; the volume, inputs and group of the members that take them.
    fun state(states: Map<ControlId, ControlState>): ControlState {
        val media = media(states)
        if (media.isEmpty()) return states[bundle.main] ?: ControlState.Unknown
        val lead = lead(media)?.let(media::getValue)
        val isOn =
            when {
                lead != null -> true
                power != null -> media[power].let { it != null && it.phase != MediaPhase.Off }
                else -> media.values.any { it.phase != MediaPhase.Off }
            }
        val level = volume?.let(media::get)
        val inputs = sources?.let(media::get)
        return ControlState.Media(
            phase = lead?.phase ?: if (isOn) MediaPhase.Idle else MediaPhase.Off,
            title = lead?.title,
            artist = lead?.artist,
            picture = lead?.picture,
            volume = level?.volume,
            isMuted = level?.isMuted,
            source = inputs?.source,
            sources = inputs?.sources.orEmpty(),
            group = grouping?.let(media::get)?.group.orEmpty(),
            duration = lead?.duration,
            position = lead?.position,
            positionAt = lead?.positionAt,
        )
    }

    // Where playback goes: to the member that plays, if it [can], else to the first member that can.
    fun playback(states: Map<ControlId, ControlState>, can: (Capabilities) -> Boolean): ControlId? {
        val able = bundle.members.filter { can(controls.getValue(it).capabilities) }
        return lead(media(states))?.takeIf { it in able } ?: able.firstOrNull()
    }

    // What turning the bundle off turns off: its member for on and off, and the member that plays, where it can be.
    fun off(states: Map<ControlId, ControlState>): List<ControlId> {
        val playing = lead(media(states))?.takeIf { controls.getValue(it).capabilities.canSwitch }
        return listOfNotNull(power, playing).distinct()
    }

    private fun media(states: Map<ControlId, ControlState>): Map<ControlId, ControlState.Media> =
        bundle.members.mapNotNull { id -> (states[id] as? ControlState.Media)?.let { id to it } }.toMap()

    // The member whose playback the bundle shows: the first that plays, else the first that has paused. Sound that
    // only passes through, as a TV's from an amplifier's optical input, is no playback of its own.
    private fun lead(media: Map<ControlId, ControlState.Media>): ControlId? {
        val playing = bundle.members.filter { media[it]?.isOwnPlayback == true }
        return playing.firstOrNull { media.getValue(it).phase == MediaPhase.Playing } ?: playing.firstOrNull()
    }
}

// The bundles that hold, the first of those naming a player keeping it: of players the home has and shows, other than
// group players, two or more each.
private fun holding(controls: Map<ControlId, Control>, wanted: List<PlayerBundle>): List<PlayerBundle> {
    val claimed = mutableSetOf<ControlId>()
    return wanted.mapNotNull { bundle ->
        val members =
            (listOf(bundle.main) + bundle.members).distinct().filter { id ->
                val control = controls[id]
                val isPlayer = control?.cardType == CardType.Media && !control.isAuxiliary
                isPlayer && control?.capabilities?.isGroup == false && id !in claimed
            }
        if (bundle.main !in members || members.size < 2) return@mapNotNull null
        claimed += members
        bundle.copy(members = members)
    }
}

private val ControlState.Media.isOwnPlayback: Boolean
    get() {
        val isLoaded = phase == MediaPhase.Playing || phase == MediaPhase.Paused
        val isInput = source?.let(INPUT::containsMatchIn) == true
        return isLoaded && !(isInput && (title.isNullOrBlank() || INPUT.containsMatchIn(title)))
    }

// The names of inputs that pass a sound through rather than play one: optical, HDMI and its return channel, line in.
private val INPUT =
    Regex("""(?i)\b(optical|toslink|s/?pdif|coax(ial)?|hdmi|e?arc|line[ -]?in|aux|analog(ue)?|phono|tv)\b""")
