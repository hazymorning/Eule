package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Ignores the issue [issueId] of [domain], or takes it back with [ignore] false. */
@Serializable
@SerialName("repairs/ignore_issue")
internal data class RepairsIgnoreIssueMessage(
    val id: Int,
    val domain: String,
    @SerialName("issue_id") val issueId: String,
    val ignore: Boolean,
) : ClientMessage
