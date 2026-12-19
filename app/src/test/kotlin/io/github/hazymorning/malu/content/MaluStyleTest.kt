package io.github.hazymorning.malu.content

import io.github.hazymorning.malu.content.MaluStyle.Part
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Library
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MaluStyleTest {
    private val texts = Cards.Texts { "name $it" }

    // The actions the style's script calls by name.
    private val actions = setOf(
        "toggle", "turn_on", "volume_set", "set_percentage", "set_cover_position", "set_temperature", "oscillate", "get_forecasts",
        "get_events", "trigger", "set_preset_mode", "set_hvac_mode", "media_previous_track", "media_play_pause", "media_next_track",
        "select_source", "open_cover", "stop_cover", "close_cover", "lock", "unlock", "open", "start", "pause", "return_to_base",
        "decrement", "increment", "reset", "cancel", "get_items", "update_item", "add_item", "shuffle_set", "repeat_set", "volume_mute",
        "join", "unjoin", "media_stop", "set_fan_speed",
    )

    private fun before(name: String) = checkNotNull(javaClass.classLoader?.getResourceAsStream("malu-before-parts/$name")).use { it.readBytes().decodeToString() }

    private fun part(part: Part, content: String = part.content, base: String? = MaluStyle.sha256(content)) =
        Block(kind = part.kind, name = "mine", content = content, part = part.key, base = base)

    @Test
    fun theStyleComesInPartsWithTheUsersOwnStylesheetAfterThem() {
        val blocks = MaluStyle.blocks(texts)
        assertEquals(
            listOf("style-basics", "style-parts", "style-views", MaluStyle.OWN, "script-core", "script-views", "icons"),
            blocks.map { it.part },
        )
        for (block in blocks.filter { it.part != MaluStyle.OWN }) {
            assertTrue(block.part, MaluStyle.isMalu(block))
            assertEquals(MaluStyle.sha256(block.content), block.base)
            assertFalse(MaluStyle.changed(block))
        }
        val own = blocks.single { it.part == MaluStyle.OWN }
        assertFalse("the user's own stylesheet is not the Malu style", MaluStyle.isMalu(own))
        assertNull("nor is it ever updated", own.base)
    }

    @Test
    fun theMusicPartsComeOnlyWithPlayers() {
        assertEquals(
            listOf("style-basics", "style-parts", "style-views", "style-music", MaluStyle.OWN, "script-core", "script-views", "script-music", "icons"),
            MaluStyle.blocks(texts, music = true).map { it.part },
        )
        for (block in MaluStyle.blocks(texts, music = true).filter { it.part in setOf("style-music", "script-music") }) {
            assertTrue(block.part, MaluStyle.isMalu(block))
            assertEquals(block.part, MaluStyle.partOf(block)?.key)
        }
        val earlier = part(Part.SCRIPT_MUSIC, content = "// Malu script: music. An earlier one.")
        assertEquals(Part.SCRIPT_MUSIC.content, MaluStyle.renewed(Library(listOf(earlier)), texts).blocks.single().content)
    }

    @Test
    fun theStylesEveryDashboardGetsLeaveTheMiniAndThePlayerToTheMusicPart() {
        val music = Regex("""\.(?:mini|player|pick|popup|option|join)(?![\w-])|\.mini-""")
        for (part in Part.entries.filter { it.kind == BlockKind.STYLE && !it.music }) {
            assertNull(part.key, music.find(part.content)?.value)
        }
    }

    @Test
    fun theMusicPartsAreOfferedForAPlayerAndGoInBeforeTheUsersOwn() {
        val player = Block(kind = BlockKind.MODULE, name = "Player", content = "<section class=\"player\" data-speakers=\"media_player.den\"></section>")
        val without = Library(MaluStyle.blocks(texts))
        assertTrue("nothing to offer without a player", MaluStyle.missingMusic(without).isEmpty())
        val library = Library(without.blocks + player)
        assertEquals(listOf(Part.MUSIC, Part.SCRIPT_MUSIC), MaluStyle.missingMusic(library))
        assertSame("nothing comes unasked", library, MaluStyle.renewed(library, texts))
        val added = MaluStyle.added(library, MaluStyle.missingMusic(library), texts)
        assertEquals(
            listOf("style-basics", "style-parts", "style-views", "style-music", MaluStyle.OWN, "script-core", "script-views", "script-music", "icons", null),
            added.blocks.map { it.part },
        )
        assertTrue(MaluStyle.missingMusic(added).isEmpty())
        assertSame(added, MaluStyle.added(added, listOf(Part.MUSIC), texts))
    }

    @Test
    fun theCurrentStyleStaysAsItIs() {
        val library = Library(MaluStyle.blocks(texts))
        assertSame(library, MaluStyle.renewed(library, texts))
    }

    @Test
    fun aPartTheUserLeftAsItWasGetsTheCurrentRelease() {
        val earlier = part(Part.PARTS, content = ".tile { color: red }")
        val renewed = MaluStyle.renewed(Library(listOf(earlier)), texts).blocks.single()
        assertEquals(earlier.id, renewed.id)
        assertEquals(Part.PARTS.content, renewed.content)
        assertEquals(Part.PARTS.hash, renewed.base)
        assertEquals("mine", renewed.name)
    }

    @Test
    fun aPartTheUserChangedStaysTheirsAndSaysThatANewerOneIsThere() {
        val changed = part(Part.BASICS, content = ":root { --page: #FFFFFF; }", base = MaluStyle.sha256(":root { --page: #F7F5F1; }"))
        val library = Library(listOf(changed))
        assertSame(library, MaluStyle.renewed(library, texts))
        assertTrue(MaluStyle.changed(changed))
        assertEquals(Part.BASICS.content, MaluStyle.update(changed))

        val taken = MaluStyle.taken(changed)
        assertEquals(Part.BASICS.content, taken.content)
        assertFalse(MaluStyle.changed(taken))
        assertNull(MaluStyle.update(taken))

        val kept = MaluStyle.kept(changed)
        assertEquals(changed.content, kept.content)
        assertNull("kept, the notice goes until the next release", MaluStyle.update(kept))
        assertSame(Library(listOf(kept)).let { MaluStyle.renewed(it, texts) }.blocks.single().content, kept.content)
    }

    @Test
    fun aChangeOnTopOfTheCurrentReleaseAsksNothing() {
        val changed = part(Part.CORE, content = Part.CORE.content + "\n// mine", base = Part.CORE.hash)
        assertTrue(MaluStyle.changed(changed))
        assertNull(MaluStyle.update(changed))
    }

    @Test
    fun theStyleFromBeforeThePartsBecomesThemInItsPlace() {
        val mine = Block(kind = BlockKind.MODULE, name = "Card", content = "<div class=\"card\"></div>")
        val style = Block(kind = BlockKind.STYLE, name = "Malu style", content = before("style.css"))
        val script = Block(kind = BlockKind.SCRIPT, name = "Malu script", content = before("script.js"), enabled = false)
        val icons = Block(kind = BlockKind.MODULE, name = "Malu icons", content = before("icons.html"))
        val renewed = MaluStyle.renewed(Library(listOf(style, mine, script, icons)), texts).blocks
        assertEquals(
            listOf("style-basics", "style-parts", "style-views", MaluStyle.OWN, null, "script-core", "script-views", "icons"),
            renewed.map { it.part },
        )
        assertEquals(
            "the parts of a dashboard from before them, without those of the music view, which it does not have",
            Part.entries.filter { !it.music }.map { it.content },
            renewed.filter { it.part != null && it.part != MaluStyle.OWN }.map { it.content },
        )
        assertTrue("a script that was off is off in parts too", renewed.filter { it.kind == BlockKind.SCRIPT }.none { it.enabled })
        assertEquals("the icons keep their block", icons.id, renewed.last().id)
        assertSame(mine, renewed[4])
    }

    @Test
    fun aChangedStyleFromBeforeThePartsIsTheUsersOwn() {
        val style = Block(kind = BlockKind.STYLE, name = "Malu style", content = before("style.css").replace("#F7F5F1", "#FFFFFF"))
        val script = Block(kind = BlockKind.SCRIPT, name = "Malu script", content = before("script.js") + "\n// mine")
        val library = Library(listOf(style, script))
        assertSame(library, MaluStyle.renewed(library, texts))
        assertTrue(MaluStyle.isMalu(style) && MaluStyle.isMalu(script))
    }

    @Test
    fun theUsersOwnBlocksAreNotTheStyle() {
        assertFalse(MaluStyle.isMalu(Block(kind = BlockKind.STYLE, name = "Mine", content = "body { margin: 0 }")))
        assertFalse(MaluStyle.isMalu(Block(kind = BlockKind.SCRIPT, name = "Mine", content = "console.log(1)")))
        assertFalse(MaluStyle.isMalu(Block(kind = BlockKind.MODULE, name = "Card", content = "<div class=\"card\"></div>")))
        assertNull(MaluStyle.update(Block(kind = BlockKind.STYLE, name = "Mine", content = "body { margin: 0 }")))
    }

    @Test
    fun theStyleComesWholeIntoAnEmptyLibrary() {
        val library = Library().withMaluStyle(texts)
        assertEquals(MaluStyle.blocks(texts).map { it.part }, library.blocks.map { it.part })
        assertTrue(library.blocks.all { it.enabled })
        assertTrue(MaluStyle.isOn(library))
    }

    @Test
    fun theMusicPartsComeWithTheStyleForAPlayer() {
        val player = Block(kind = BlockKind.MODULE, name = "Player", content = "<section class=\"player\" data-speakers=\"media_player.den\"></section>")
        val library = Library(listOf(player)).withMaluStyle(texts)
        assertSame(player, library.blocks.first())
        assertEquals(MaluStyle.blocks(texts, music = true).map { it.part }, library.blocks.drop(1).map { it.part })
    }

    @Test
    fun theStyleIsOnOnlyWhileAMaluStylesheetIsOn() {
        val off = Library(MaluStyle.blocks(texts).map { it.copy(enabled = false) })
        assertFalse(MaluStyle.isOn(off))
        assertTrue(MaluStyle.isIn(off))
        val mine = Library(listOf(Block(kind = BlockKind.STYLE, name = "Mine", content = "body { margin: 0 }")))
        assertFalse(MaluStyle.isOn(mine))
        assertFalse(MaluStyle.isIn(mine))
        val whole = Library(MaluStyle.blocks(texts))
        assertSame("a library with the whole style stays as it is", whole, whole.withMaluStyle(texts))
    }

    @Test
    fun aPartThatIsThereIsNeverAddedTwice() {
        val parts = MaluStyle.blocks(texts)
        val core = parts.single { it.part == "script-core" }
        val library = Library(listOf(core)).withMaluStyle(texts)
        assertEquals(listOf(core.id), library.blocks.filter { it.part == "script-core" }.map { it.id })
        assertEquals(parts.size, library.blocks.size)
    }

    @Test
    fun aPartThatIsOffGoesOnInsteadOfAgain() {
        val off = Library(MaluStyle.blocks(texts).map { it.copy(enabled = false) })
        val library = off.withMaluStyle(texts)
        assertEquals(off.blocks.map { it.id }, library.blocks.map { it.id })
        assertTrue(library.blocks.all { it.enabled })
    }

    @Test
    fun theStyleFromBeforeThePartsStandsInForThem() {
        val style = Block(kind = BlockKind.STYLE, name = "Malu style", content = before("style.css").replace("#F7F5F1", "#FFFFFF"))
        val library = Library(listOf(style)).withMaluStyle(texts)
        assertEquals("no parts and no own stylesheet beside it", listOf(style.id), library.of(BlockKind.STYLE).map { it.id })
        assertEquals(2, library.of(BlockKind.SCRIPT).size)
    }

    @Test
    fun theUsersOwnScriptDoesNotStandInForTheStyles() {
        val mine = Block(kind = BlockKind.SCRIPT, name = "Mine", content = "console.log(1)")
        val library = Library(listOf(mine)).withMaluStyle(texts)
        assertEquals(3, library.of(BlockKind.SCRIPT).size)
        assertTrue(library.of(BlockKind.SCRIPT).any(MaluStyle::isMalu))
    }

    @Test
    fun onlyVisibleModulesCountAsCards() {
        val card = Block(kind = BlockKind.MODULE, name = "Card", content = "<div class=\"card\"></div>")
        val hidden = Block(kind = BlockKind.MODULE, name = "Hidden", content = "<p>off</p>", enabled = false)
        val library = Library(MaluStyle.blocks(texts) + hidden)
        assertTrue(MaluStyle.isSprite(Part.ICONS.content))
        assertFalse(MaluStyle.isSprite(card.content))
        assertEquals(emptyList<Block>(), library.cards())
        assertEquals(listOf(card), Library(library.blocks + card).cards())
    }

    @Test
    fun theStyleAndItsScriptNameNoEntityOfTheirOwn() {
        // Only actions, the script's own malu.* storage keys and the Android packages it names apps by may look like entity IDs.
        val text = Part.entries.joinToString("\n") { it.content }
        val named = Regex(""""([a-z_]+)\.([a-z0-9_]+)"""").findAll(text).map { it.groupValues }.toList()
        assertTrue(named.isNotEmpty())
        val strays = named.filter { (_, domain, name) -> domain !in setOf("malu", "com", "de", "tv", "org") && name !in actions }.map { it[0] }
        assertTrue("entities named by the style itself: $strays", strays.isEmpty())
        for (part in Part.entries) {
            when (part.kind) {
                BlockKind.STYLE -> assertTrue(part.key, part.content.startsWith("/*\n * ${MaluStyle.MARK}"))
                BlockKind.SCRIPT -> assertTrue(part.key, part.content.startsWith("// ${MaluStyle.SCRIPT_MARK}"))
                BlockKind.MODULE -> assertTrue(part.key, MaluStyle.isSprite(part.content))
            }
        }
    }
}
