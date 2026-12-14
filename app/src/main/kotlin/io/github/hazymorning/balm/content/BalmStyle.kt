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
    private val EARLIER_STYLESHEETS = setOf(
        "59c3b3ca3e75be9196782cfa377c35cf0df7651b760c3ccd285eadeef8a62e64", // 0.1.0
    )
    private val EARLIER_SCRIPTS = setOf(
        "047971bf002271eca2e65058331eed277d4eee637c404b17092e1db2c8eb960a", // 0.1.0
        "bcb394badea644b4f238b607038c0ea7ef568601eade190785c18e4710347f67", // 0.1.1 test build
    )

    /** The current text for [content] when it is an earlier release of the stylesheet or the script, unchanged. */
    fun renewal(content: String): String? {
        val stylesheet = content.startsWith(STYLESHEET_START)
        val earlier = when {
            stylesheet -> EARLIER_STYLESHEETS
            content.startsWith(SCRIPT_START) -> EARLIER_SCRIPTS
            else -> return null
        }
        // Checked on every start, before the dashboard is drawn: no hash where none can match.
        if (earlier.isEmpty()) return null
        val hash = MessageDigest.getInstance("SHA-256").digest(content.toByteArray()).toHexString()
        if (hash !in earlier) return null
        return (if (stylesheet) STYLESHEET else SCRIPT).takeIf { it != content }
    }

    private const val STYLESHEET_START = "/*\n * $MARK"
    private const val SCRIPT_START = "// Balm script:"

    private fun read(name: String): String {
        val stream = checkNotNull(BalmStyle::class.java.classLoader?.getResourceAsStream("balm/$name")) { "balm/$name is missing" }
        return stream.use { it.readBytes().decodeToString() }
    }
}
