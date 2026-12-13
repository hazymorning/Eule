package io.github.hazymorning.balm.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RebuiltAddressTest {
    @Test
    fun aPageAtItsStartLoadsItsStart() {
        for (shown in listOf(null, "", "about:blank", "https://balm.localhost/", "https://balm.localhost/#")) {
            assertEquals(shown, "https://balm.localhost/", rebuiltAddress(shown))
        }
    }

    @Test
    fun aPageInAViewOfItsOwnIsReloaded() {
        assertNull(rebuiltAddress("https://balm.localhost/#lights"))
        assertNull(rebuiltAddress("https://balm.localhost/#Caf%C3%A9"))
    }

    @Test
    fun aPageElsewhereLoadsTheViewItShowed() {
        assertEquals("https://balm.localhost/#lights", rebuiltAddress("https://balm.localhost/rooms#lights"))
        assertEquals("https://balm.localhost/#lights", rebuiltAddress("https://balm.localhost/?from=menu#lights"))
    }
}
