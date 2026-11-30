package io.github.hazymorning.zuhause.emulatorrun

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI

/** The two scripted Home Assistant instances as the emulator reaches them: 10.0.2.2 is the host. */
enum class Instance(val address: String) {
    Tidy("http://10.0.2.2:8123"),
    Grown("http://10.0.2.2:8124"),
    ;

    fun requireReachable() {
        val connection = URI("$address/manifest.json").toURL().openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MILLIS
        connection.readTimeout = TIMEOUT_MILLIS
        val code =
            try {
                connection.responseCode
            } catch (exception: IOException) {
                throw IllegalStateException("The $name instance does not answer at $address.", exception)
            } finally {
                connection.disconnect()
            }
        check(code == HttpURLConnection.HTTP_OK) { "The $name instance answered $code at $address." }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 10_000
    }
}
