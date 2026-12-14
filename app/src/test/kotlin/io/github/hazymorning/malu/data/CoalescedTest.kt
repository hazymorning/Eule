package io.github.hazymorning.malu.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CoalescedTest {
    @Test
    fun manyChangesInARowEndInOneWrite() = runTest {
        // A page that sends a new look with every frame, far faster than the disk writes.
        val writes = Coalesced(this)
        var latest = 0
        val written = mutableListOf<Int>()
        repeat(1_000) {
            latest = it
            writes.launch { written += latest }
        }
        advanceUntilIdle()
        assertEquals(listOf(999), written)
    }

    @Test
    fun aChangeWhileTheWriteRunsGetsAWriteOfItsOwn() = runTest {
        val writes = Coalesced(this)
        var latest = 1
        val written = mutableListOf<Int>()
        writes.launch {
            written += latest
            // The value changes while the first write is under way.
            latest = 2
            writes.launch { written += latest }
        }
        advanceUntilIdle()
        assertEquals(listOf(1, 2), written)
    }
}
