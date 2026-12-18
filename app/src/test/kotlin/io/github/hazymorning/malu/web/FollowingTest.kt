package io.github.hazymorning.malu.web

import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Catalog
import io.github.hazymorning.malu.data.LibraryStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class FollowingTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val blocks = setOf("light.kitchen", "light.downstairs")
    private val followed = mutableListOf<Set<String>>()

    private fun TestScope.following() = Following(MutableStateFlow(blocks), { followed += it }, backgroundScope)

    @Test
    fun theLibrarysEntitiesAreKnownBeforeTheCatalog() = runTest {
        val library = LibraryStore(File(folder.root, "library.json"), this)
        library.load()
        library.add(BlockKind.MODULE, "Kitchen", "<button data-entity=\"light.kitchen\"></button>")
        assertEquals(setOf("light.kitchen"), Following.inLibrary(library, MutableStateFlow<Catalog?>(null)).first())
    }

    @Test
    fun nothingIsFollowedBeforeTheLastRunIsKnown() = runTest {
        following()
        advanceTimeBy(60_000)
        assertEquals(emptyList<Set<String>>(), followed)
    }

    @Test
    fun theFirstSetKeepsWhatThePageAskedForLastTime() = runTest {
        val following = following()
        following.resume(setOf("light.kitchen", "light.member"))
        runCurrent()
        assertEquals(listOf(blocks + "light.member"), followed)
        following.pageUses("page", setOf("light.member"), replace = true)
        following.pageReady()
        advanceTimeBy(60_000)
        assertEquals(1, followed.size)
    }

    @Test
    fun whatOnlyTheLastRunUsedIsLetGoAfterThePageIsReady() = runTest {
        val following = following()
        following.resume(setOf("light.removed"))
        runCurrent()
        following.pageReady()
        advanceTimeBy(4_000)
        assertEquals(listOf(blocks + "light.removed"), followed)
        advanceTimeBy(2_000)
        assertEquals(blocks, followed.last())
    }

    @Test
    fun withoutAPageItIsLetGoAllTheSame() = runTest {
        following().resume(setOf("light.removed"))
        advanceTimeBy(31_000)
        assertEquals(listOf(blocks + "light.removed", blocks), followed)
    }

    @Test
    fun laterChangesGoOutTogether() = runTest {
        val following = following()
        following.resume(emptySet())
        runCurrent()
        following.pageUses("page", setOf("light.a"), replace = false)
        advanceTimeBy(50)
        following.pageUses("page", setOf("light.b"), replace = false)
        advanceTimeBy(1_000)
        assertEquals(listOf(blocks, blocks + "light.a" + "light.b"), followed)
    }

    @Test
    fun aPageThatNamesEverythingFollowsNoMoreThanAnyHomeHas() = runTest {
        val following = following()
        following.resume(emptySet())
        runCurrent()
        val named = (0 until 25_000).map { "sensor.s$it" }
        following.pageUses("page", named.take(15_000).toSet(), replace = false)
        following.pageUses("page", named.drop(15_000).toSet(), replace = false)
        advanceTimeBy(1_000)
        assertEquals(blocks.size + 10_000, followed.last().size)
    }
}
