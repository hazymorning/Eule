package io.github.hazymorning.balm.content

import java.security.MessageDigest

/** The default dashboard style, shipped as resources and copied into a library as ordinary blocks. */
object BalmStyle {
    val STYLESHEET: String by lazy { read("style.css") }
    val SCRIPT: String by lazy { read("script.js") }

    /** SVG symbols that cards draw with `<use href="#name"/>`. */
    val ICONS: String by lazy { read("icons.html") }

    /** Tells the Balm stylesheet apart from the user's own. */
    const val MARK = "Balm style:"

    /**
     * SHA-256 hashes of the stylesheets and scripts that earlier releases wrote into libraries. When a file changes,
     * the hash of the version it replaces joins these, so that unchanged copies get the update.
     */
    private val EARLIER_STYLESHEETS = emptySet<String>()
    private val EARLIER_SCRIPTS = emptySet<String>()

    /** The current text for [content] when it is an earlier release of the stylesheet or the script, unchanged. */
    fun renewal(content: String): String? {
        if (!content.startsWith(STYLESHEET_START) && !content.startsWith(SCRIPT_START)) return null
        val hash = MessageDigest.getInstance("SHA-256").digest(content.toByteArray()).joinToString("") { "%02x".format(it) }
        return when (hash) {
            in EARLIER_STYLESHEETS -> STYLESHEET
            in EARLIER_SCRIPTS -> SCRIPT
            else -> null
        }?.takeIf { it != content }
    }

    private const val STYLESHEET_START = "/*\n * $MARK"
    private const val SCRIPT_START = "// Balm script:"

    private fun read(name: String): String {
        val stream = checkNotNull(BalmStyle::class.java.classLoader?.getResourceAsStream("balm/$name")) { "balm/$name is missing" }
        return stream.use { it.readBytes().decodeToString() }
    }
}
