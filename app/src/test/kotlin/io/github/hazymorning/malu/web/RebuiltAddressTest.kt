package io.github.hazymorning.malu.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RebuiltAddressTest {
    @Test
    fun aPageAtItsStartLoadsItsStart() {
        for (shown in listOf(null, "", "about:blank", "https://malu.localhost/", "https://malu.localhost/#")) {
            assertEquals(shown, "https://malu.localhost/", rebuiltAddress(shown))
        }
    }

    @Test
    fun aPageInAViewOfItsOwnIsReloaded() {
        assertNull(rebuiltAddress("https://malu.localhost/#lights"))
        assertNull(rebuiltAddress("https://malu.localhost/#Caf%C3%A9"))
    }

    @Test
    fun aPageElsewhereLoadsTheViewItShowed() {
        assertEquals("https://malu.localhost/#lights", rebuiltAddress("https://malu.localhost/rooms#lights"))
        assertEquals("https://malu.localhost/#lights", rebuiltAddress("https://malu.localhost/?from=menu#lights"))
    }
}
