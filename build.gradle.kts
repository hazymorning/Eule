plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    // Not applied: pins the Kotlin version used by the Android plugin's built-in Kotlin support.
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

/**
 * Rejects a loose number for a size outside `:design`: every gap is a role from `Spacing`, every size one from
 * `Sizes`, `Radius`, `Elevation` or `TypeTokens`. A file in the baseline may still hold as many as it counts there
 * until it moves; a count only goes down.
 */
abstract class DesignCheck : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val baselineFile: ConfigurableFileCollection

    @get:Internal
    abstract val root: DirectoryProperty

    @get:Internal
    abstract val baseline: RegularFileProperty

    @get:Input
    abstract val write: Property<Boolean>

    @TaskAction
    fun check() {
        val tokens = "(Spacing|Sizes|Radius|Elevation|TypeTokens)"
        val rules = listOf(
            // A number turned into a size, also a computed one: what it means belongs in :design.
            Regex("""\.(dp|sp|em)\b"""),
            Regex("""\b(Dp|TextUnit)\s*\("""),
            // The old steps say how much, not what for.
            Regex("""\bSpace\.\w+"""),
            // A sum of roles is a role that has no name yet.
            Regex("""\b$tokens\.\w+\s*[-+*/]\s*[\w(.]"""),
            Regex("""[\w)]\s*[-+*/]\s*$tokens\."""),
        )
        val base = root.get().asFile
        val hits = sources.files.sorted().associate { file ->
            file.relativeTo(base).invariantSeparatorsPath to file.readLines().mapIndexedNotNull { index, line ->
                val code = line.substringBefore("//").trim()
                if (code.startsWith("import ") || code.startsWith("*") || code.startsWith("/*")) return@mapIndexedNotNull null
                if (rules.none { it.containsMatchIn(code) }) null else "${index + 1}: ${line.trim()}"
            }
        }.filterValues { it.isNotEmpty() }
        val list = baseline.get().asFile
        if (write.get()) {
            list.parentFile.mkdirs()
            list.writeText(hits.entries.joinToString("\n", postfix = "\n") { (path, lines) -> "$path ${lines.size}" })
            return
        }
        // Each line names a file and how many loose sizes it still holds; a missing list allows none.
        val allowed = if (list.exists()) {
            list.readLines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.associate { line ->
                val count = line.substringAfterLast(' ').toIntOrNull()
                    ?: throw GradleException("${list.name}: \"$line\" needs a path and a count")
                line.substringBeforeLast(' ').trim() to count
            }
        } else {
            emptyMap()
        }
        val problems = buildString {
            hits.forEach { (path, lines) ->
                val known = allowed[path] ?: 0
                when {
                    known == 0 -> appendLine("$path uses a number where a role from :design belongs:")
                    lines.size > known -> appendLine("$path holds ${lines.size} loose sizes, ${list.name} allows $known:")
                    lines.size < known -> appendLine("$path holds ${lines.size} loose sizes now: lower it to ${lines.size} in ${list.name}")
                }
                if (lines.size > known) lines.forEach { appendLine("  $it") }
            }
            (allowed.keys - hits.keys).forEach { appendLine("$it holds no loose sizes any more: take it out of ${list.name}") }
        }
        if (problems.isNotEmpty()) throw GradleException(problems)
    }
}

tasks.register<DesignCheck>("designCheck") {
    group = "verification"
    description = "Rejects loose dp, sp and em values, and sums of roles, outside :design."
    sources.from(fileTree("app/src/main/kotlin") { include("**/*.kt") })
    val list = layout.projectDirectory.file("config/design-baseline.txt")
    baseline.set(list)
    baselineFile.from(list)
    root.set(layout.projectDirectory)
    write.set(providers.gradleProperty("design.writeBaseline").map(String::toBoolean).orElse(false))
}
