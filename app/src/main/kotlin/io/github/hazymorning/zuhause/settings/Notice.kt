package io.github.hazymorning.zuhause.settings

/**
 * A work the app ships with under an open-source licence: its [title], whose it is when the licence's [file] in the
 * assets does not say so ([holder]), and the licence's name.
 */
enum class Notice(val title: String, val licence: String, val file: String, val holder: String? = null) {
    AndroidX(
        title = "AndroidX",
        licence = APACHE,
        file = APACHE_FILE,
        holder = "Copyright The Android Open Source Project",
    ),
    Kotlin(
        title = "Kotlin, kotlinx.coroutines, kotlinx.serialization",
        licence = APACHE,
        file = APACHE_FILE,
        holder = "Copyright JetBrains s.r.o. and Kotlin Programming Language contributors",
    ),
    OkHttp(
        title = "OkHttp, Okio",
        licence = APACHE,
        file = APACHE_FILE,
        holder = "Copyright Square, Inc.",
    ),
    DmSans(title = "DM Sans", licence = OFL, file = "licences/dm-sans-ofl.txt"),
    PlusJakartaSans(title = "Plus Jakarta Sans", licence = OFL, file = "licences/plus-jakarta-sans-ofl.txt"),
    Lucide(title = "Lucide", licence = "ISC License", file = "licences/lucide-isc.txt"),
}

private const val APACHE = "Apache License 2.0"
private const val APACHE_FILE = "licences/apache-2.0.txt"
private const val OFL = "SIL Open Font License 1.1"
