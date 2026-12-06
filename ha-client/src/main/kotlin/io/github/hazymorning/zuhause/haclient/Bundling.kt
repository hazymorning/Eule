package io.github.hazymorning.zuhause.haclient

/**
 * A home's structure with its [bundles] standing in for their members: each main player can do what its members can
 * between them, and a member that is no bundle's main player is hidden. [raw] is the structure as the server gives it.
 * One is built per structure and bundles ([of]), so a bundled home keeps its structure, and with it its layout, while
 * only states change.
 */
internal class Bundling private constructor(val raw: Structure, private val wanted: List<PlayerBundle>) {
    /** The bundles that hold: each of two players or more the home has, one for each main player. */
    val bundles: List<PlayerBundle> = holding(raw.controls, wanted)

    private val resolved: Map<ControlId, Resolved> = bundles.associate { it.main to Resolved(it, raw.controls) }

    // The main players of the bundles each member is in, a main player's own among them.
    private val mainsOf: Map<ControlId, List<ControlId>> =
        bundles.flatMap { b -> b.members.map { it to b.main } }.groupBy({ it.first }, { it.second })

    // The player each member shows as where a group names it: itself as a main player, else the main player of the
    // bundle that groups by it, else that of its first bundle.
    private val shownAs: Map<ControlId, ControlId> =
        mainsOf.mapValues { (id, mains) ->
            if (id in resolved) id else mains.firstOrNull { resolved.getValue(it).grouping == id } ?: mains.first()
        }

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
        val mains = pending.flatMapTo(mutableSetOf()) { mainsOf[it].orEmpty() }
        return if (mains.isEmpty()) pending else pending + mains
    }

    /** [errors] with each bundle's main player failing as its member did, unless it failed itself. */
    fun errors(errors: Map<ControlId, CommandError>): Map<ControlId, CommandError> {
        val ofMains =
            errors.flatMap { (id, error) -> mainsOf[id].orEmpty().filter { it != id }.map { it to error } }.toMap()
        return if (ofMains.isEmpty()) errors else ofMains + errors
    }

    /**
     * [command] with each main player it names replaced by the members that take it: on and off by the members for
     * them, the volume and the inputs by their roles, playback by the member for it that plays or else the first that
     * can, a group by the member that can join one. Off also goes to the member that plays, so that what it plays ends
     * with the bundle. [states] are the members' own.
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
            is Command.TurnOn -> command.copy(controls = toAll(command.controls) { it.power })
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

    // A member that is no bundle's main player hidden behind its bundles, a main player with what its members can do
    // between them, any other control as it is.
    private fun composed(id: ControlId, control: Control): Control {
        if (id !in mainsOf) return control
        val bundle = resolved[id] ?: return control.copy(isAuxiliary = true)
        val playing = bundle.playback.map { raw.controls.getValue(it).capabilities }
        val role = { member: ControlId? -> member?.let(raw.controls::getValue) }
        val volume = role(bundle.volume)?.capabilities
        val grouping = role(bundle.grouping)
        return control.copy(
            capabilities =
            control.capabilities.copy(
                canPlay = playing.any { it.canPlay },
                canPause = playing.any { it.canPause },
                canSkipNext = playing.any { it.canSkipNext },
                canSkipPrevious = playing.any { it.canSkipPrevious },
                canSeek = playing.any { it.canSeek },
                canSetVolume = volume?.canSetVolume == true,
                canStepVolume = volume?.canStepVolume == true,
                canMute = volume?.canMute == true,
                canSelectSource = role(bundle.sources)?.capabilities?.canSelectSource == true,
                canSwitch = bundle.power.isNotEmpty(),
                canGroup = grouping != null,
            ),
            remote = role(bundle.remote)?.remote,
            integration = grouping?.integration ?: control.integration,
            bundle = bundle.bundle.members,
        )
    }

    // A player's group naming each member of a bundle in it as the player it shows as, once.
    private fun ControlState.withMains(): ControlState =
        if (this is ControlState.Media && group.any { it in shownAs }) {
            copy(group = group.map { shownAs[it] ?: it }.distinct())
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

// A bundle with the members that take each part, as far as any can.
private class Resolved(val bundle: PlayerBundle, private val controls: Map<ControlId, Control>) {
    val playback = bundle.playbackMembers()
    val power = bundle.powerMembers(controls)
    val volume = bundle.memberFor(BundleRole.Volume, controls)
    val sources = bundle.memberFor(BundleRole.Sources, controls)
    val cover = bundle.memberFor(BundleRole.Cover, controls)
    val remote = bundle.memberFor(BundleRole.Remote, controls)
    val grouping = bundle.members.firstOrNull { controls.getValue(it).capabilities.canGroup }

    // The state of the whole bundle: what its leading member plays, under the title and cover of the member named for
    // them while that one plays of its own; else on while its first member for on and off is on, or without one while
    // any member is; the volume and inputs of the members that take them, and the group of the member that groups it,
    // with the bundle in that member's place.
    fun state(states: Map<ControlId, ControlState>): ControlState {
        val media = media(states)
        if (media.isEmpty()) return states[bundle.main] ?: ControlState.Unknown
        val lead = lead(media)?.let(media::getValue)
        val isOn =
            when {
                lead != null -> true
                power.isNotEmpty() -> media[power.first()].let { it != null && it.phase != MediaPhase.Off }
                else -> media.values.any { it.phase != MediaPhase.Off }
            }
        val shown = cover?.let(media::get)?.takeIf { lead != null && it.isOwnPlayback } ?: lead
        val level = volume?.let(media::get)
        val inputs = sources?.let(media::get)
        val group = grouping?.let(media::get)?.group.orEmpty().map { if (it == grouping) bundle.main else it }
        return ControlState.Media(
            phase = lead?.phase ?: if (isOn) MediaPhase.Idle else MediaPhase.Off,
            title = shown?.title,
            artist = shown?.artist,
            picture = shown?.picture,
            volume = level?.volume,
            isMuted = level?.isMuted,
            source = inputs?.source,
            sources = inputs?.sources.orEmpty(),
            group = group,
            duration = lead?.duration,
            position = lead?.position,
            positionAt = lead?.positionAt,
        )
    }

    // Where playback goes: to the member for it that plays, if it [can], else to the first member for it that can.
    fun playback(states: Map<ControlId, ControlState>, can: (Capabilities) -> Boolean): ControlId? {
        val able = playback.filter { can(controls.getValue(it).capabilities) }
        return lead(media(states))?.takeIf { it in able } ?: able.firstOrNull()
    }

    // What turning the bundle off turns off: its members for on and off, and the member that plays, where it can be.
    fun off(states: Map<ControlId, ControlState>): List<ControlId> {
        val playing = lead(media(states))?.takeIf { controls.getValue(it).capabilities.canSwitch }
        return (power + listOfNotNull(playing)).distinct()
    }

    private fun media(states: Map<ControlId, ControlState>): Map<ControlId, ControlState.Media> =
        bundle.members.mapNotNull { id -> (states[id] as? ControlState.Media)?.let { id to it } }.toMap()

    // The member whose playback the bundle shows, of those for it: the first that plays, else the first that has
    // paused. Sound that only passes through, as a TV's from an amplifier's optical input, is no playback of its own.
    private fun lead(media: Map<ControlId, ControlState.Media>): ControlId? {
        val playing = playback.filter { media[it]?.isOwnPlayback == true }
        return playing.firstOrNull { media.getValue(it).phase == MediaPhase.Playing } ?: playing.firstOrNull()
    }
}

// The bundles that hold, the first for each main player: of players the home has and shows, other than group players,
// two or more each, the main player among them.
private fun holding(controls: Map<ControlId, Control>, wanted: List<PlayerBundle>): List<PlayerBundle> =
    wanted.distinctBy { it.main }.mapNotNull { bundle ->
        val members =
            (listOf(bundle.main) + bundle.members).distinct().filter { id ->
                val control = controls[id]
                control?.cardType == CardType.Media && !control.isAuxiliary && !control.capabilities.isGroup
            }
        bundle.copy(members = members).takeIf { bundle.main in members && members.size >= 2 }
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
