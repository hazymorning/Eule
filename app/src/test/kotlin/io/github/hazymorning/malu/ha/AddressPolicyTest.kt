package io.github.hazymorning.malu.ha

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddressPolicyTest {
    private val plain = "http://192.168.1.20:8123/".toHttpUrl()
    private val secure = "https://ha.example.org/".toHttpUrl()

    @Test
    fun httpIsTriedOnlyOnAHomeNetworkAndThereFirst() {
        assertEquals(listOf(plain, secure), AddressPolicy.candidates(listOf(secure, plain), home = true, last = null))
        assertEquals(listOf(secure), AddressPolicy.candidates(listOf(secure, plain), home = false, last = plain))
        // A server with only an http address is reached at home and nowhere else, whatever answered last.
        assertEquals(listOf(plain), AddressPolicy.candidates(listOf(plain), home = true, last = null))
        assertEquals(emptyList<HttpUrl>(), AddressPolicy.candidates(listOf(plain), home = false, last = plain))
        val other = "http://homeassistant.local:8123/".toHttpUrl()
        assertEquals(listOf(other, plain, secure), AddressPolicy.candidates(listOf(plain, other, secure), home = true, last = other))
    }

    @Test
    fun aLoginFollowsOnlyFromHttpToHttpsUnderTheSameName() {
        fun upgrade(from: String, to: String) = AddressPolicy.isUpgrade(from.toHttpUrl(), to.toHttpUrl())
        assertTrue(upgrade("http://ha.lan/auth/token", "https://ha.lan/auth/token"))
        assertTrue(upgrade("http://192.168.1.20:8123/api/websocket", "https://192.168.1.20:8123/api/websocket"))
        assertFalse(upgrade("http://ha.lan/", "https://login.example.org/"))
        assertFalse(upgrade("http://192.168.1.20:8123/", "https://192.168.1.20/"))
        assertFalse(upgrade("https://ha.lan/", "http://ha.lan/"))
        assertFalse(upgrade("http://ha.lan/", "http://ha.lan:8080/"))
    }

    @Test
    fun withoutAConnectionTheLastHttpAddressServesOnlyAtHome() {
        assertEquals(secure, AddressPolicy.fallback(plain, listOf(plain, secure), home = false))
        assertEquals(plain, AddressPolicy.fallback(plain, listOf(plain, secure), home = true))
        assertNull(AddressPolicy.fallback(plain, listOf(plain), home = false))
        assertEquals(secure, AddressPolicy.fallback(secure, listOf(plain, secure), home = true))
        assertEquals(secure, AddressPolicy.fallback(null, listOf(plain, secure), home = true))
    }

    @Test
    fun theRefreshTokenGoesOverHttpOnlyAtHomeAndAfterARefusalOnlyWithoutHttps() {
        assertEquals(listOf(plain), AddressPolicy.refreshBases(plain, listOf(plain), home = true))
        assertEquals(emptyList<HttpUrl>(), AddressPolicy.refreshBases(plain, listOf(plain), home = false))
        assertEquals(listOf(plain), AddressPolicy.refreshBases(plain, listOf(plain), home = true, refused = plain))
        assertEquals(listOf(secure, plain), AddressPolicy.refreshBases(plain, listOf(plain, secure), home = true))
        assertEquals(listOf(secure), AddressPolicy.refreshBases(plain, listOf(plain, secure), home = false))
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
