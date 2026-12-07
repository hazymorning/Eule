package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.GetTranslationsMessage
import io.github.hazymorning.zuhause.haclient.protocol.IssueJson
import io.github.hazymorning.zuhause.haclient.protocol.IssuesJson
import io.github.hazymorning.zuhause.haclient.protocol.RepairsIgnoreIssueMessage
import io.github.hazymorning.zuhause.haclient.protocol.RepairsListIssuesMessage
import io.github.hazymorning.zuhause.haclient.protocol.SubscribeEventsMessage
import io.github.hazymorning.zuhause.haclient.protocol.TranslationsJson
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.serialization.json.decodeFromJsonElement
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Something Home Assistant asks an administrator to repair, such as an integration that has stopped working, in the
 * words of its integration ([domain]): [title], and [integration], the name of the integration it is about, empty
 * where it has none in the language asked for. [breaksIn] names the version of Home Assistant that stops working with
 * it unless it is repaired.
 */
public data class Repair(
    public val domain: String,
    public val id: String,
    public val severity: RepairSeverity,
    public val title: String,
    public val integration: String,
    public val breaksIn: String?,
    public val createdAt: Instant,
)

/** How much a repair matters, in Home Assistant's words. */
public enum class RepairSeverity {
    Critical,
    Error,
    Warning,
}

/**
 * The issues Home Assistant asks to repair while collected, those someone ignored left out, worded in [language], such
 * as `de`: asked for on each socket that comes to serve, and again half a second after the last change of the issues,
 * as Home Assistant's own list does.
 */
@OptIn(ExperimentalCoroutinesApi::class) // mapLatest
public fun HomeAssistantClient.repairs(language: String): Flow<List<Repair>> =
    loop.following { pass ->
        pass
            .events { SubscribeEventsMessage(it, ISSUES_UPDATED) }
            .map { REFETCH_DELAY }
            .onStart { emit(Duration.ZERO) }
            .mapLatest { wait ->
                delay(wait)
                pass.issues(language)
            }.filterNotNull()
    }

/** Ignores [repair] for everyone, as Home Assistant's own list does; false when the server did not take it. */
public suspend fun HomeAssistantClient.ignore(repair: Repair): Boolean =
    loop.tell { RepairsIgnoreIssueMessage(it, domain = repair.domain, issueId = repair.id, ignore = true) }

// The issues not ignored, each titled in [language]; null when the server did not answer.
private suspend fun ConnectionPass.issues(language: String): List<Repair>? {
    val issues =
        request { RepairsListIssuesMessage(it) }
            ?.let { protocolJson.decodeFromJsonElement<IssuesJson>(it).issues.filterNot(IssueJson::ignored) }
            ?: return null
    if (issues.isEmpty()) return issues.map { it.toRepair(emptyMap()) }
    val texts =
        translations(language, category = "issues", integrations = issues.map { it.domain }) +
            translations(language, category = "title", integrations = issues.map { it.issueDomain ?: it.domain })
    return issues.map { it.toRepair(texts) }
}

private suspend fun ConnectionPass.translations(
    language: String,
    category: String,
    integrations: List<String>,
): Map<String, String> =
    request { GetTranslationsMessage(it, language, category, integration = integrations.distinct()) }
        ?.let { protocolJson.decodeFromJsonElement<TranslationsJson>(it).resources }
        .orEmpty()

// Titled as Home Assistant's frontend titles it: the translation with its placeholders filled in, else the key itself.
private fun IssueJson.toRepair(texts: Map<String, String>): Repair {
    val key = translationKey ?: issueId
    val title = texts["component.$domain.issues.$key.title"]?.filled(translationPlaceholders.orEmpty())
    return Repair(
        domain = domain,
        id = issueId,
        severity = severities[severity] ?: RepairSeverity.Warning,
        title = title ?: key.pretty(),
        integration = texts["component.${issueDomain ?: domain}.title"].orEmpty(),
        breaksIn = breaksInHaVersion,
        createdAt = created?.isoInstant() ?: Instant.now(),
    )
}

private fun String.filled(placeholders: Map<String, String>): String =
    placeholders.entries.fold(this) { text, (name, value) -> text.replace("{$name}", value) }

// A key such as `deprecated_yaml` as words: "Deprecated yaml".
private fun String.pretty(): String = replace(Regex("[_-]+"), " ").trim().replaceFirstChar { it.uppercase() }

private val severities =
    mapOf("critical" to RepairSeverity.Critical, "error" to RepairSeverity.Error, "warning" to RepairSeverity.Warning)

private const val ISSUES_UPDATED = "repairs_issue_registry_updated"
private val REFETCH_DELAY = 500.milliseconds
