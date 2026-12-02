package io.github.hazymorning.zuhause.settings

/** The app's language: the phone's, or English or German whatever the phone's is. [tag] is its BCP 47 tag. */
enum class Language(val tag: String?) {
    System(tag = null),
    English(tag = "en"),
    German(tag = "de"),
}
