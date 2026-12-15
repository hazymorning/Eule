package io.github.hazymorning.malu

import io.github.hazymorning.malu.content.MaluStyle
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.LegacyData
import io.github.hazymorning.malu.data.Server
import io.github.hazymorning.malu.ha.HaJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FormerNameTest {
    private val old = FormerName.NAME
    private val title = old.replaceFirstChar(Char::uppercaseChar)

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun theNamesPagesUseGetTheNewName() {
        val before = """
            :root { color: var(--$old-ink); padding-bottom: var(--$old-inset-bottom) }
            html.$old-editing [data-$old-root] #$old-settings { }
            addEventListener("$old-back", () => {});
            window.${old}Native.postMessage(""); chart.${old}Points = [];
            fetch("/_$old/font/a.woff2"); location.href = "https://$old.localhost/";
            localStorage.getItem("$old.favorites"); const refused = error && error.$old; error.$old.code;
        """.trimIndent()
        val after = """
            :root { color: var(--malu-ink); padding-bottom: var(--malu-inset-bottom) }
            html.malu-editing [data-malu-root] #malu-settings { }
            addEventListener("malu-back", () => {});
            window.maluNative.postMessage(""); chart.maluPoints = [];
            fetch("/_malu/font/a.woff2"); location.href = "https://malu.localhost/";
            localStorage.getItem("malu.favorites"); const refused = error && error.malu; error.malu.code;
        """.trimIndent()
        assertEquals(after, FormerName.rename(before))
    }

    @Test
    fun theAppsNameInWordsGetsTheNewName() {
        assertEquals("/*\n * Malu style: cards */", FormerName.rename("/*\n * $title style: cards */"))
        assertEquals("Malu-Stil, des Malus", FormerName.rename("$title-Stil, des ${title}s"))
    }

    @Test
    fun entitiesAndOtherWordsStayAsTheyAre() {
        val text = "sensor.${old}_room light.${old}oral ${old}y \"${old}\" ${title}oral"
        assertSame(text, FormerName.rename(text))
        for (part in MaluStyle.Part.entries) assertSame(part.content, FormerName.rename(part.content))
    }

    @Test
    fun theHomeNetworksFromBeforeTheRenameAreForgottenAndNothingElse() {
        // server.json as the app kept it before the rename, with networks it took for home by itself.
        val kept = """
            {"url":"http://192.168.1.20:8123/","internalUrl":"http://192.168.1.20:8123/","externalUrl":"https://ha.example.org/",
            "name":"Home","lastUrl":"http://192.168.1.20:8123/","homeNetworks":["a","b"],"addressesSet":true}
        """.trimIndent()
        val before = HaJson.decodeFromString(Server.serializer(), kept)
        val after = HaJson.decodeFromString(Server.serializer(), HaJson.encodeToString(Server.serializer(), FormerName.withoutHomes(before)))
        assertEquals(emptyList<String>(), after.homeNetworks)
        assertEquals(before.url, after.url)
        assertEquals(before.internalUrl, after.internalUrl)
        assertEquals(before.externalUrl, after.externalUrl)
        assertEquals(before.lastUrl, after.lastUrl)
        assertEquals(before.name, after.name)
        assertEquals(before.addressesSet, after.addressesSet)
    }

    @Test
    fun aServerWithoutHomeNetworksStaysAsItIs() {
        val server = Server(url = "https://ha.example.org/", lastUrl = "https://ha.example.org/")
        assertSame(server, FormerName.withoutHomes(server))
    }

    @Test
    fun theHomeNetworksAreForgottenOnceAlsoWhereTheFoldersMovedBefore() {
        // No folder of before the rename: a release after it moved them, with homes it took for itself.
        val local = folder.newFolder(LegacyData.OWN)
        var stored: Server? = Server(url = "http://192.168.1.20:8123/", lastUrl = "http://192.168.1.20:8123/", homeNetworks = listOf("a", "b"))
        fun start() = FormerName.forgetHomesOnce(local, { stored }, { stored = it; true })
        start()
        assertEquals(emptyList<String>(), stored?.homeNetworks)
        assertEquals("http://192.168.1.20:8123/", stored?.lastUrl)
        // The home the user confirms then stays.
        stored = stored?.withHomeNetwork("c")
        start()
        assertEquals(listOf("c"), stored?.homeNetworks)
    }

    @Test
    fun homesThatCouldNotBeForgottenAreForgottenAtTheNextStart() {
        val local = folder.newFolder(LegacyData.OWN)
        var stored: Server? = Server(url = "http://192.168.1.20:8123/", homeNetworks = listOf("a"))
        FormerName.forgetHomesOnce(local, { stored }, { false })
        assertEquals(listOf("a"), stored?.homeNetworks)
        FormerName.forgetHomesOnce(local, { stored }, { stored = it; true })
        assertEquals(emptyList<String>(), stored?.homeNetworks)
    }

    @Test
    fun aNewInstallKeepsEveryHomeConfirmedOnIt() {
        // At the first start of a new install the folder is not there yet.
        val local = File(folder.root, LegacyData.OWN)
        var stored: Server? = null
        fun start() = FormerName.forgetHomesOnce(local, { stored }, { stored = it; true })
        start()
        stored = Server(url = "http://192.168.1.20:8123/", homeNetworks = listOf("c"))
        start()
        assertEquals(listOf("c"), stored?.homeNetworks)
    }

    @Test
    fun aBlockGetsTheNewNameInItsNameAndText() {
        val block = Block(kind = BlockKind.STYLE, name = "$title style", content = "a { color: var(--$old-ink) }")
        val renamed = FormerName.rename(block)
        assertEquals("Malu style", renamed.name)
        assertEquals("a { color: var(--malu-ink) }", renamed.content)
        assertEquals(block.id, renamed.id)
        assertSame(renamed, FormerName.rename(renamed))
    }
}
