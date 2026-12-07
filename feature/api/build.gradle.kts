plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

// The contract between the app and its building blocks: what a block adds to the app's places, and what the app gives
// it to read and change. A block depends on this, on the home, the layout and the design, and on nothing else: never
// on the app, nor on another block.
android {
    namespace = "io.github.hazymorning.zuhause.feature"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }
    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    explicitApi()
}

dependencies {
    api(project(":design"))
    api(project(":layout"))
    api(libs.kotlinx.coroutines.core)
    // A block's pages lie on the app's back stack, under keys it keeps across the process's death.
    api(libs.navigation3.runtime)
    api(libs.kotlinx.serialization.core)
    implementation(libs.lifecycle.runtime.compose)
    testImplementation(libs.junit)
}
