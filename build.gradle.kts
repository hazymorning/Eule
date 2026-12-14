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
 * `Sizes`, `Radius`, `Elevation` or `TypeTokens`. Files in the baseline may still hold them until they move; the
 * baseline only shrinks.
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
            list.writeText(hits.keys.joinToString("\n", postfix = "\n"))
            return
        }
        val allowed = if (list.exists()) {
            list.readLines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toSet()
        } else {
            emptySet()
        }
        val fresh = hits.filterKeys { it !in allowed }
        val clean = allowed - hits.keys
        if (fresh.isEmpty() && clean.isEmpty()) return
        throw GradleException(
            buildString {
                fresh.forEach { (path, lines) ->
                    appendLine("$path uses a number where a role from :design belongs:")
                    lines.forEach { appendLine("  $it") }
                }
                clean.forEach { appendLine("$it holds no loose sizes any more: take it out of ${list.name}") }
            },
        )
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
