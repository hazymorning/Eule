plugins {
    alias(libs.plugins.android.application) apply false
    // Not applied: pins the Kotlin version used by the Android plugin's built-in Kotlin support.
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
