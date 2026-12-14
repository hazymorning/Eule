package io.github.hazymorning.malu.ha

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AddressPolicyTest {
    private val plain = "http://192.168.178.20:8123/".toHttpUrl()
    private val secure = "https://ha.example.org/".toHttpUrl()

    @Test
    fun withoutAConnectionTheLastHttpAddressServesOnlyAtHomeOrWithoutHttps() {
        assertEquals(secure, AddressPolicy.fallback(plain, listOf(plain, secure), home = false))
        assertEquals(plain, AddressPolicy.fallback(plain, listOf(plain, secure), home = true))
        assertEquals(plain, AddressPolicy.fallback(plain, listOf(plain), home = false))
        assertEquals(secure, AddressPolicy.fallback(secure, listOf(plain, secure), home = true))
        assertEquals(secure, AddressPolicy.fallback(null, listOf(plain, secure), home = true))
    }

    @Test
    fun anHttpAddressThatRefusedTheLoginGetsNoRefreshToken() {
        assertEquals(listOf(plain), AddressPolicy.refreshBases(plain, listOf(plain), home = false))
        assertEquals(emptyList<HttpUrl>(), AddressPolicy.refreshBases(plain, listOf(plain), home = false, refused = plain))
        assertEquals(listOf(secure, plain), AddressPolicy.refreshBases(plain, listOf(plain, secure), home = true))
        assertEquals(listOf(secure), AddressPolicy.refreshBases(plain, listOf(plain, secure), home = true, refused = plain))
        assertEquals(listOf(secure), AddressPolicy.refreshBases(secure, listOf(plain, secure), home = true, refused = plain))
    }

    @Test
    fun aNameIsLocalByItselfNeverByWhatDnsSays() {
        for (host in listOf("homeassistant.local", "homeassistant", "ha.home.arpa", "localhost", "192.168.1.10", "10.0.0.5.", "100.64.1.2", "fd00::1", "fe80::1")) {
            assertTrue(host, LocalAddress.isLocalName(host))
        }
        for (host in listOf("myhome.duckdns.org", "ha.example.org", "8.8.8.8", "999.1.1.1", "2001:db8::1")) {
            assertFalse(host, LocalAddress.isLocalName(host))
        }
    }
}
