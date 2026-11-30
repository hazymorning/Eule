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
        // Zero is no design value, so a call that offsets along one axis only still passes.
        val number = """-?(?!0+(?:\.0+)?[fF]?(?![\w.]))\d[\d_]*(?:\.\d+)?(?:[eE][-+]?\d+)?[fFL]?"""
        val argument = """(?:[^(),]|\((?:[^()]|\([^()]*\))*\))+"""
        fun literalArgument(calls: String) =
            """\b(?:$calls)\s*\(\s*(?:$argument,\s*)*?(?:\w+\s*=\s*)?$number\s*(?:[,)]|to\b)"""
        val rules = mapOf(
            "raw colour" to Regex(
                """\bColor\s*\(|\bColor\.\w|\b0x[0-9A-Fa-f]{6}(?:[0-9A-Fa-f]{2})?\b|#[0-9A-Fa-f]{3,8}\b|""" +
                    """\.copy\s*\(\s*(?:$number|(?:$argument,\s*)*?(?:alpha|red|green|blue)\s*=\s*$number)|""" +
                    literalArgument("""Brush\.\w+|\w*Gradient|SolidColor"""),
            ),
            "raw dimension" to Regex(
                """\.(?:dp|sp|em)\b|\b(?:Dp|DpSize|DpOffset|TextUnit)\s*\(|\bDp\.\w|\b\d+(?:\.\d+)?(?:dp|dip|sp|px)\b|""" +
                    """\bto(?:Dp|Sp)(?:Size|Offset)?\s*\(|""" +
                    """\b(?:translationX|translationY|shadowElevation|strokeWidth)\s*=\s*$number|""" +
                    literalArgument(
                        """IntOffset|IntSize|Offset|Size|translate|place(?:Relative)?(?:WithLayer)?|""" +
                            """Stroke|BlurEffect|\w+Shape""",
                    ),
            ),
            "raw text style" to Regex(
                """\bTextStyle\s*\(|\bTextStyle\.\w|\bFont(?:Weight|Family|Style)?\b|""" +
                    """\b(?:fontSize|fontWeight|fontFamily|fontStyle|lineHeight|letterSpacing)\s*=""",
            ),
        )
        // Strings, character literals and backticked names are kept, so that a comment marker
        // inside one is not taken for a comment. Comments become spaces to keep line numbers.
        val kotlinComment = Regex(
            """("{3}[\s\S]*?"{3}|"(?:\\.|[^"\\\n])*"|'(?:\\.|[^'\\\n])+'|`[^`\n]*`)|//.*|/\*[\s\S]*?\*/""",
        )
        val xmlComment = Regex("""<!--[\s\S]*?-->""")
        val blank = Regex("""[^\n]""")
        val findings = sources.files.sorted().flatMap { file ->
            val text = file.readText()
            val code = if (file.extension == "kt") {
                kotlinComment.replace(text) { if (it.groups[1] != null) it.value else it.value.replace(blank, " ") }
            } else {
                xmlComment.replace(text) { it.value.replace(blank, " ") }
            }
            val lines = text.lines()
            rules.flatMap { (kind, rule) ->
                rule.findAll(code).map { code.substring(0, it.range.first).count { c -> c == '\n' } to kind }
            }.distinctBy { it.first }.sortedBy { it.first }.map { (index, kind) ->
                "${file.relativeTo(root)}:${index + 1}: $kind: ${lines[index].trim()}"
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
