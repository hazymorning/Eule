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
        // A group that repeats takes whole runs, possessively: Java's regex engine recurses once per
        // repetition, and a run that can be split again backtracks exponentially.
        val kotlinRules = mapOf(
            "raw colour" to Regex(
                """\bColor\s*\(|\bColor\.\w|\b0x[0-9A-Fa-f]{6}(?:[0-9A-Fa-f]{2})?\b|\btoColor(?:Int|Long)\b|""" +
                    """\bcolorResource\b|\bR\.color\.|\bcompositeOver\b|\bgraphics\.lerp\b|""" +
                    """\bBrush\.\w|\b\w*Gradient\s*\(""",
            ),
            "raw dimension" to Regex(
                """\.(?:dp|sp|em)\b|\b(?:Dp|DpSize|DpOffset|TextUnit)\s*\(|\bDp\.\w|""" +
                    """\bto(?:Dp|Sp)(?:Size|Offset)?\s*\(|\bdimensionResource\b|\bR\.dimen\.|\bShadow\b""",
            ),
            // The last alternative is a BasicText or BasicTextField call, its parentheses nested up to
            // three deep, without a style: such a text falls back to TextStyle.Default.
            "raw text style" to Regex(
                """\b(?:TextStyle|SpanStyle|ParagraphStyle|TextDecoration|TextIndent|BaselineShift)\b|""" +
                    """\bFont\w*|\b(?:fontSize|fontWeight|fontFamily|fontStyle|fontSynthesis|lineHeight|""" +
                    """letterSpacing|textDecoration)\s*=|\bTextStyles\s*\.\s*\w+\s*\.\s*(?:copy|merge|plus)\b|""" +
                    """\bBasicText(?:Field)?\s*\((?:[^()sS]++|[sS](?!tyle\b)|""" +
                    """\((?:[^()]++|\((?:[^()]++|\([^()]*+\))*+\))*+\))*+\)""",
            ),
        )
        // A hash after an ampersand starts a character reference such as &#160;, not a colour.
        val xmlRules = mapOf(
            "raw colour" to Regex("""(?<!&)#[0-9A-Fa-f]{3,8}\b|@(?:android:)?color/|<color\b|\btextColor"""),
            "raw dimension" to Regex("""\b\d+(?:\.\d+)?(?:dp|dip|sp|px|pt|mm|in)\b|@(?:android:)?dimen/|<dimen\b"""),
            "raw text style" to Regex(
                """<style\b|\b(?:textSize|textStyle|textAppearance|fontFamily|typeface|letterSpacing|lineHeight)\b""",
            ),
        )
        // In :app every number is a design value except 0 and 1, which only say none, one or all. The
        // render harness is a tool, not UI code: its numbers are ports, timeouts and image settings. The
        // key and tag sizes of the sign-in encryption and the platform levels of discovery are fixed by
        // the sign-in decision (S6, S3), not by the design.
        val notUi = "testDebug/|main/kotlin/io/github/hazymorning/zuhause/(?:Encryption|connect/Discovery)\\.kt"
        val uiCode = Regex("""app/src/(?!$notUi).*\.kt""")
        val number = Regex(
            """(?<!\w)0[xXbB][\dA-Fa-f_]+[uUL]*|(?<![\w.])\.\d[\d_]*(?:[eE][-+]?\d+)?[fF]?|""" +
                """(?<!\w)\d[\d_]*(?:\.\d[\d_]*)?(?:[eE][-+]?\d+)?[fFuUL]*""",
        )
        fun isDesignValue(literal: String) =
            literal.replace("_", "").trimEnd('f', 'F', 'u', 'U', 'L').toDoubleOrNull().let { it != 0.0 && it != 1.0 }
        // Comments, strings, characters and backticked names become spaces: line numbers hold, a
        // comment marker inside a string is no comment, and a digit in text is no value.
        val kotlinText = Regex(
            """"{3}[\s\S]*?"{3}|"(?:\\.|[^"\\\n]++)*+"|'(?:\\.|[^'\\\n]++)++'|`[^`\n]*`|//.*|/\*[\s\S]*?\*/""",
        )
        val xmlComment = Regex("""<!--[\s\S]*?-->""")
        val blank = Regex("""[^\n]""")
        val findings = sources.files.sorted().flatMap { file ->
            val path = file.relativeTo(root).invariantSeparatorsPath
            val text = file.readText()
            val isKotlin = file.extension == "kt"
            val code = (if (isKotlin) kotlinText else xmlComment).replace(text) { it.value.replace(blank, " ") }
            val rules = if (isKotlin) kotlinRules else xmlRules
            val numbers = number.findAll(code).filter { uiCode.matches(path) && isDesignValue(it.value) }
            val matches = rules.flatMap { (kind, rule) -> rule.findAll(code).map { it to kind } } +
                numbers.map { it to "raw number" }
            val lines = text.lines()
            matches.map { (match, kind) -> code.substring(0, match.range.first).count { it == '\n' } to kind }
                .distinctBy { it.first }.sortedBy { it.first }
                .map { (index, kind) -> "$path:${index + 1}: $kind: ${lines[index].trim()}" }
        }
        if (findings.isNotEmpty()) {
            throw GradleException("Use :design tokens instead.\n" + findings.joinToString("\n"))
        }
    }
}

tasks.check {
    dependsOn(tokenCheck)
}
