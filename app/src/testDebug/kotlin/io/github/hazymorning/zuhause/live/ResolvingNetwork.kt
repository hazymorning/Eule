package io.github.hazymorning.zuhause.live

import android.net.Network
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowNetwork
import java.net.InetAddress

/** A network that resolves names through the machine, as the phone's network would through its own resolver. */
@Implements(Network::class)
class ResolvingNetwork : ShadowNetwork() {
    @Implementation
    @Suppress("ProtectedMemberInFinalClass") // Robolectric calls shadow implementations that are protected.
    protected fun getAllByName(host: String): Array<InetAddress> = InetAddress.getAllByName(host)
}
