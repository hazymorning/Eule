plugins {
    alias(libs.plugins.android.application) apply false
    // Not applied anywhere: it pins the Kotlin version that the Android plugin's built-in Kotlin support uses.
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
