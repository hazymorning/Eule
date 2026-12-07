package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The answer to `repairs/list_issues`. */
@Serializable
internal data class IssuesJson(val issues: List<IssueJson> = emptyList())

/**
 * An issue to repair, of the integration [domain], and about the integration [issueDomain] where that is another one.
 * Its title is the translation of [translationKey] with [translationPlaceholders] filled in; [created] is a time in
 * ISO 8601.
 */
@Serializable
internal data class IssueJson(
    val domain: String,
    @SerialName("issue_id") val issueId: String,
    @SerialName("issue_domain") val issueDomain: String? = null,
    val severity: String = "",
    @SerialName("translation_key") val translationKey: String? = null,
    @SerialName("translation_placeholders") val translationPlaceholders: Map<String, String>? = null,
    @SerialName("breaks_in_ha_version") val breaksInHaVersion: String? = null,
    val created: String? = null,
    val ignored: Boolean = false,
)
