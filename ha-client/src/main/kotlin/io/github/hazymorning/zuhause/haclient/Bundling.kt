package io.github.hazymorning.zuhause.haclient

/**
 * A home's structure with its [bundles] standing in for their members: each main player can do what its members can
 * between them, and a member that is no bundle's main player is hidden. A member that is the main player of a bundle of
 * its own stands for all of that bundle in another, as an amplifier bundled with its Music Assistant player does in the
 * TV's bundle it plays for: its state, what it can do and where commands to it go are that bundle's. [raw] is the
 * structure as the server gives it. One is built per structure and bundles ([of]), so a bundled home keeps its
 * structure, and with it its layout, while only states change.
 */
internal class Bundling private constructor(val raw: Structure, private val wanted: List<PlayerBundle>) {
    /** The bundles that hold: each of two players or more the home has, one for each main player. */
    val bundles: List<PlayerBundle> = holding(raw.controls, wanted)

    // The bundles by main player, each after those its members stand for.
    private val resolved: Map<ControlId, Resolved> = resolved(raw.controls, bundles)

    // The main players of the bundles each member is in, a main player's own among them.
    private val mainsOf: Map<ControlId, List<ControlId>> =
        bundles.flatMap { b -> b.members.map { it to b.main } }.groupBy({ it.first }, { it.second })

    // The main players whose state each member's makes: those of the bundles it is in, of the bundles these are in, and
    // so on.
    private val reached: Map<ControlId, Set<ControlId>> = mainsOf.keys.associateWith(::reach)

    // The player each member shows as where a group names it: itself as a main player, else the main player of the
    // bundle that groups by it, else that of its first bundle.
    private val shownAs: Map<ControlId, ControlId> =
        mainsOf.mapValues { (id, mains) ->
            if (id in resolved) id else mains.firstOrNull { resolved.getValue(it).grouping == id } ?: mains.first()
        }

    val structure: Structure =
        raw.copy(
            controls =
            raw.controls.mapValues { (id, control) ->
                resolved[id]?.control ?: if (id in mainsOf) control.copy(isAuxiliary = true) else control
            },
        )

    /** [states] with each bundle's main player in the state its members make together, and groups of mains. */
    fun states(states: Map<ControlId, ControlState>): Map<ControlId, ControlState> =
        composed(states).apply { replaceAll { _, state -> state.withMains() } }

    /** [pending] with the main player of each bundle whose state a player a command is pending for makes. */
    fun pending(pending: Set<ControlId>): Set<ControlId> {
        val mains = pending.flatMapTo(mutableSetOf()) { reached[it].orEmpty() }
        return if (mains.isEmpty()) pending else pending + mains
    }

    /** [errors] with the main player of each bundle whose state a failed player's makes failing too, unless it did. */
    fun errors(errors: Map<ControlId, CommandError>): Map<ControlId, CommandError> {
        val ofMains =
            errors.flatMap { (id, error) -> reached[id].orEmpty().filter { it != id }.map { it to error } }.toMap()
        return if (ofMains.isEmpty()) errors else ofMains + errors
    }

    /** The players of [main]'s bundle as it sees them: one that stands for a bundle as that bundle's main player. */
    fun controlsOf(main: ControlId): Map<ControlId, Control>? = resolved[main]?.controls

    /**
     * [command] with each main player it names replaced by the members that take it, and a member that stands for a
     * bundle by that bundle's: on and off by the members for them, the volume and the inputs by the members that take
     * them now, playback by the member for it that plays or else the first that can, a group by the member that can
     * join one. Off also goes to the member that plays, so that what it plays ends with the bundle. [states] are the
     * members' own.
     */
    fun routed(command: Command, states: Map<ControlId, ControlState>): Command {
        val named = command.controls + (command as? Command.Join)?.members.orEmpty()
        if (named.none { it in resolved }) return command
        val composed = composed(states)
        val toAll = { ids: List<ControlId>, pick: Pick ->
            ids.flatMap { through(it, pick, states, composed) }.distinct()
        }
        val to = { ids: List<ControlId>, pick: (Resolved, Media) -> ControlId? ->
            toAll(ids) { bundle, media -> listOfNotNull(pick(bundle, media)) }
        }
        val playback = { can: (Capabilities) -> Boolean -> { it: Resolved, media: Media -> it.playback(media, can) } }
        return when (command) {
            is Command.TurnOn -> command.copy(controls = toAll(command.controls) { it, _ -> it.power })
            is Command.TurnOff -> command.copy(controls = toAll(command.controls, Resolved::off))
            is Command.SetVolume -> command.copy(controls = to(command.controls, Resolved::volume))
            is Command.StepVolume -> command.copy(controls = to(command.controls, Resolved::volume))
            is Command.SetMuted -> command.copy(controls = to(command.controls, Resolved::volume))
            is Command.SelectSource -> command.copy(controls = to(command.controls, Resolved::sources))
            is Command.Play -> command.copy(controls = to(command.controls, playback { it.canPlay }))
            is Command.Pause -> command.copy(controls = to(command.controls, playback { it.canPause }))
            is Command.SkipNext -> command.copy(controls = to(command.controls, playback { it.canSkipNext }))
            is Command.SkipPrevious -> command.copy(controls = to(command.controls, playback { it.canSkipPrevious }))
            is Command.Seek -> command.copy(controls = to(command.controls, playback { it.canSeek }))
            is Command.Join -> {
                val leader = to(listOf(command.leader)) { it, _ -> it.grouping }.single()
                Command.Join(leader = leader, members = to(command.members) { it, _ -> it.grouping } - leader)
            }

            is Command.Unjoin -> command.copy(controls = to(command.controls) { it, _ -> it.grouping })
            else -> command
        }
    }

    // [states] with each bundle's main player in the state its members make together, each bundle after those its
    // members stand for, so that it sees them in theirs.
    private fun composed(states: Map<ControlId, ControlState>): MutableMap<ControlId, ControlState> {
        val composed = states.toMutableMap()
        resolved.values.forEach { composed[it.main] = it.state(it.media(states, composed), states[it.main]) }
        return composed
    }

    // The players [id] stands for that take what [pick] picks of a bundle: itself, unless it is a bundle's main player;
    // then the members picked, each through the bundle it stands for.
    private fun through(
        id: ControlId,
        pick: Pick,
        own: Map<ControlId, ControlState>,
        composed: Map<ControlId, ControlState>,
    ): List<ControlId> {
        val bundle = resolved[id] ?: return listOf(id)
        val picked = pick(bundle, bundle.media(own, composed)).ifEmpty { return listOf(id) }
        return picked.flatMap { if (it in bundle.inner) through(it, pick, own, composed) else listOf(it) }
    }

    // The main players whose state [member]'s makes.
    private fun reach(member: ControlId): Set<ControlId> {
        val reached = mutableSetOf<ControlId>()
        val next = ArrayDeque(mainsOf[member].orEmpty())
        while (next.isNotEmpty()) {
            val main = next.removeFirst()
            if (reached.add(main)) next.addAll(mainsOf[main].orEmpty())
        }
        return reached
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

// The members' states by player, as a bundle sees them.
private typealias Media = Map<ControlId, ControlState.Media>

// The members of a bundle that take a part, by the states it sees them in.
private typealias Pick = (Resolved, Media) -> List<ControlId>

// The [bundles] by main player, each after the bundles its members stand for, with its members as it sees them. A
// member stands for a bundle of its own unless that bundle is made of this one, or of one made of it: then it stands as
// itself.
private fun resolved(controls: Map<ControlId, Control>, bundles: List<PlayerBundle>): Map<ControlId, Resolved> {
    val byMain = bundles.associateBy { it.main }
    val done = LinkedHashMap<ControlId, Resolved>()
    val open = mutableSetOf<ControlId>()
    fun resolve(main: ControlId) {
        if (main in done) return
        open += main
        val bundle = byMain.getValue(main)
        val inner = bundle.members.filter { it != main && it in byMain && it !in open }
        inner.forEach(::resolve)
        val seen = if (inner.isEmpty()) controls else controls + inner.associateWith { done.getValue(it).control }
        done[main] = Resolved(bundle, seen, inner.toSet())
        open -= main
    }
    bundles.forEach { resolve(it.main) }
    return done
}

// A bundle with the members that take each part, as far as any can, and the player they make together. [controls] are
// its members as it sees them: those it holds that stand for bundles of their own ([inner]) as those bundles' players.
private class Resolved(val bundle: PlayerBundle, val controls: Map<ControlId, Control>, val inner: Set<ControlId>) {
    val main: ControlId get() = bundle.main
    val power = bundle.powerMembers(controls)
    val grouping = bundle.members.firstOrNull { controls.getValue(it).capabilities.canGroup }
    private val playback = bundle.playbackMembers()
    private val forVolume = bundle.ranked(BundleRole.Volume, controls)
    private val forSources = bundle.ranked(BundleRole.Sources, controls)
    private val cover = bundle.memberFor(BundleRole.Cover, controls)
    private val tvs = bundle.members.filter { controls.getValue(it).isTv }

    /** The main player as one that can do what its members can between them, each part by the member that takes it. */
    val control: Control =
        controls.getValue(main).let { own ->
            val playing = playback.map { controls.getValue(it).capabilities }
            val role = { member: ControlId? -> member?.let(controls::getValue) }
            val volume = role(forVolume.firstOrNull())?.capabilities
            val group = role(grouping)
            own.copy(
                capabilities =
                own.capabilities.copy(
                    canPlay = playing.any { it.canPlay },
                    canPause = playing.any { it.canPause },
                    canSkipNext = playing.any { it.canSkipNext },
                    canSkipPrevious = playing.any { it.canSkipPrevious },
                    canSeek = playing.any { it.canSeek },
                    canSetVolume = volume?.canSetVolume == true,
                    canStepVolume = volume?.canStepVolume == true,
                    canMute = volume?.canMute == true,
                    canSelectSource = role(forSources.firstOrNull())?.capabilities?.canSelectSource == true,
                    canSwitch = power.isNotEmpty(),
                    canGroup = group != null,
                ),
                remote = role(bundle.memberFor(BundleRole.Remote, controls))?.remote,
                integration = group?.integration ?: own.integration,
                bundle = bundle.members,
            )
        }

    // Its members' states, of those that stand for bundles their bundles' in [composed], of the others their [own].
    fun media(own: Map<ControlId, ControlState>, composed: Map<ControlId, ControlState>): Media =
        bundle.members
            .mapNotNull { id -> ((if (id in inner) composed else own)[id] as? ControlState.Media)?.let { id to it } }
            .toMap()

    // The state of the whole bundle: what its leading member plays, under the title and cover of the member named for
    // them while that one shows a cover ([showsCover]); else on while one of its TVs is, or without a TV while any
    // member is, as an amplifier that waits for a TV's sound stays on without it, and Music Assistant holds its player
    // of a speaker off while the speaker is on for another; the volume and inputs of the members that take them now,
    // and the group of the member that groups it, with the bundle in that member's place; the name of the app shown,
    // from the member shown or leading, else from any member that is on and knows it, as a cast to the TV does. [own]
    // is the main player's own state, for a bundle none reports in.
    fun state(media: Media, own: ControlState?): ControlState {
        if (media.isEmpty()) return own ?: ControlState.Unknown
        val lead = lead(media)?.let(media::getValue)
        val isOn = lead != null || (tvs.ifEmpty { bundle.members }).any { media[it].isOn }
        val shown = cover?.let(media::get)?.takeIf { lead != null && it.showsCover } ?: lead
        val level = volume(media)?.let(media::get)
        val inputs = sources(media)?.let(media::get)
        val group = grouping?.let(media::get)?.group.orEmpty().map { if (it == grouping) main else it }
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
            app = (listOfNotNull(shown, lead) + media.values.filter { it.isOn }).firstNotNullOfOrNull { it.app },
        )
    }

    // The member that takes the volume now: the first for it that is on, so that one that is off, as a Music Assistant
    // player can be while its speaker plays, stands aside for another that is.
    fun volume(media: Media): ControlId? = forVolume.firstOrNull { media[it].isOn } ?: forVolume.firstOrNull()

    // The member that takes the inputs now, as the volume's.
    fun sources(media: Media): ControlId? = forSources.firstOrNull { media[it].isOn } ?: forSources.firstOrNull()

    // Where playback goes: to the member for it that leads, if it [can], else to the first member for it that can.
    fun playback(media: Media, can: (Capabilities) -> Boolean): ControlId? {
        val able = playback.filter { can(controls.getValue(it).capabilities) }
        return lead(media)?.takeIf { it in able } ?: able.firstOrNull()
    }

    // What turning the bundle off turns off: its members for on and off, and the member that plays, where it can be.
    fun off(media: Media): List<ControlId> {
        val playing = lead(media)?.takeIf { controls.getValue(it).capabilities.canSwitch }
        return (power + listOfNotNull(playing)).distinct()
    }

    // The member whose playback the bundle shows, of those for it: the first that plays, else the first that has
    // paused, of those that play their own before those that only pass a sound through from an input. Such a sound
    // leads only in a bundle without a TV: with one, it is the TV's, and the TV tells whether the bundle is on.
    private fun lead(media: Media): ControlId? {
        val loaded = playback.filter { media[it]?.isLoaded == true }
        val own = loaded.filter { media.getValue(it).isOwnPlayback }
        val leading = own.ifEmpty { if (tvs.isEmpty()) loaded else emptyList() }
        return leading.firstOrNull { media.getValue(it).phase == MediaPhase.Playing } ?: leading.firstOrNull()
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

private val ControlState.Media?.isOn: Boolean get() = this != null && phase != MediaPhase.Off

// Whether the member named for a bundle's cover shows one: while it plays of its own, or while it is on and has a
// picture, as a cast to a TV has while Google Cast reports it buffering or idle.
private val ControlState.Media.showsCover: Boolean get() = isOwnPlayback || (isOn && picture != null)

private val ControlState.Media.isLoaded: Boolean get() = phase == MediaPhase.Playing || phase == MediaPhase.Paused

// Whether what it plays or has paused is its own, not a sound it only passes through from an input, as an amplifier
// does a TV's from its optical input.
private val ControlState.Media.isOwnPlayback: Boolean
    get() {
        val isInput = source?.let(INPUT::containsMatchIn) == true
        return isLoaded && !(isInput && (title.isNullOrBlank() || INPUT.containsMatchIn(title)))
    }

// The names of inputs that pass a sound through rather than play one: optical, HDMI and its return channel, line in.
private val INPUT =
    Regex("""(?i)\b(optical|toslink|s/?pdif|coax(ial)?|hdmi|e?arc|line[ -]?in|aux|analog(ue)?|phono|tv)\b""")
