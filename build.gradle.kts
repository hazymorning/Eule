plugins {
    base
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.lint) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.baselineprofile) apply false
    alias(libs.plugins.detekt) apply false
}

val tokenCheck = tasks.register("tokenCheck") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Rejects raw colours, dimensions and text styles outside :design."
    val sources = fileTree(rootDir) {
        include("*/src/**/*.kt", "*/src/**/res/**/*.xml")
        exclude("design/**")
    }
    inputs.files(sources)
    val root = rootDir
    doLast {
        val rules = mapOf(
            "raw colour" to Regex("""\bColor\s*\(|\bColor\.\w|\b0x[0-9A-Fa-f]{6}(?:[0-9A-Fa-f]{2})?\b|#[0-9A-Fa-f]{3,8}\b"""),
            "raw dimension" to Regex("""\.(?:dp|sp|em)\b|\b(?:Dp|DpSize|DpOffset|TextUnit)\s*\(|\bDp\.\w|\b\d+(?:\.\d+)?(?:dp|dip|sp|px)\b"""),
            "raw text style" to Regex(
                """\bTextStyle\s*\(|\bTextStyle\.\w|\bFont(?:Weight|Family|Style)?\b|""" +
                    """\b(?:fontSize|fontWeight|fontFamily|fontStyle|lineHeight|letterSpacing)\s*=""",
            ),
        )
        val findings = sources.files.sorted().flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                val code = line.trim().takeUnless { it.startsWith("*") || it.startsWith("/*") }
                    ?.substringBefore("//")
                    ?.replace(Regex("<!--.*?-->"), "")
                    .orEmpty()
                rules.entries.firstOrNull { it.value.containsMatchIn(code) }
                    ?.let { "${file.relativeTo(root)}:${index + 1}: ${it.key}: ${line.trim()}" }
            }
        }
        if (findings.isNotEmpty()) {
            throw GradleException("Use :design tokens instead.\n" + findings.joinToString("\n"))
        }
    }
}

tasks.check {
    dependsOn(tokenCheck)
}
