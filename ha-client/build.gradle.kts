import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.android.lint)
    alias(libs.plugins.detekt)
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

kotlin {
    explicitApi()
    compilerOptions {
        jvmTarget = JvmTarget.JVM_1_8
        // Android 29 offers the Java 8 library; newer JDK APIs would fail at run time there.
        freeCompilerArgs.add("-Xjdk-release=1.8")
        allWarningsAsErrors = true
    }
}

lint {
    warningsAsErrors = true
    checkAllWarnings = true
}

detekt {
    buildUponDefaultConfig = true
    allRules = true
}

// detekt adds only its analysis without type resolution to check.
tasks.check {
    dependsOn(tasks.detektMain, tasks.detektTest)
}

dependencies {
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    detektPlugins(libs.detekt.rules.ktlint.wrapper)
}
