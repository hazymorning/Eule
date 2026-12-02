import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.android.lint)
    alias(libs.plugins.detekt)
    `java-test-fixtures`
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
    // These compare the pinned versions with releases since, so a build would fail later for nothing it changed.
    // Updating a dependency is a deliberate step of its own.
    disable += listOf("NewerVersionAvailable", "GradleDependency", "AndroidGradlePluginVersion")
    // It concerns SecureRandom on Android 4.3 and older; the app needs Android 10. It reads class files, so a
    // source annotation cannot suppress it.
    disable += "TrulyRandom"
}

detekt {
    buildUponDefaultConfig = true
    allRules = true
}

// detekt adds only its analysis without type resolution to check.
tasks.check {
    dependsOn(tasks.detektMain, tasks.detektTest, tasks.named("detektTestFixtures"))
}

// A tool, not a test: it signs in to the local instances and restarts one, so check never runs it.
tasks.register<JavaExec>("liveCheck") {
    description = "Checks the client against the tidy and grown instances and prints what it measured."
    classpath = sourceSets.testFixtures.get().runtimeClasspath
    mainClass = "io.github.hazymorning.zuhause.haclient.LiveCheckKt"
    workingDir = rootDir
}

dependencies {
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    // A server that speaks WebSocket, for the reconnect and access token refresh tests.
    testImplementation(libs.okhttp.mockwebserver)
    // Virtual time for the rules that wait without a server.
    testImplementation(libs.kotlinx.coroutines.test)
    testFixturesImplementation(libs.kotlinx.coroutines.core)
    testFixturesImplementation(libs.kotlinx.serialization.json)
    detektPlugins(libs.detekt.rules.ktlint.wrapper)
}
