package io.github.hazymorning.malu.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.NetworkInterface

class BeyondThePhoneTest {
    @Test
    fun everyAddressOfThePhoneItselfIsOnThePhone() {
        val own = NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
        assertTrue(own.isNotEmpty())
        for (address in own) assertTrue(address.toString(), onThePhone(address))
        assertFalse(onThePhone(InetAddress.getByName("8.8.8.8")))
    }
}
