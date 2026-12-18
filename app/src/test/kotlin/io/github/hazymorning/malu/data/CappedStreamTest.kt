package io.github.hazymorning.malu.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream

class CappedStreamTest {
    private fun body(size: Int) = ByteArrayInputStream(ByteArray(size) { it.toByte() })

    @Test
    fun aBodyUpToTheLimitPassesWhole() {
        assertArrayEquals(body(100).readBytes(), CappedStream(body(100), 100).readBytes())
        val single = CappedStream(body(1), 1)
        assertEquals(0, single.read())
        assertEquals(-1, single.read())
    }

    @Test
    fun aLongerBodyEndsInAnError() {
        assertThrows(CappedStream.TooLong::class.java) { CappedStream(body(101), 100).readBytes().let { fail("read ${it.size} bytes past the cap") } }
        val single = CappedStream(body(2), 1)
        single.read()
        assertThrows(CappedStream.TooLong::class.java) { single.read() }
    }

    @Test
    fun skippingCountsAsReading() {
        val stream = CappedStream(body(1000), 100)
        assertThrows(CappedStream.TooLong::class.java) { stream.skip(1000) }
    }
}
