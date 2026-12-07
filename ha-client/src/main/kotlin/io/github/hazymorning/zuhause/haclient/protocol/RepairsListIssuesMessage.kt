package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The issues Home Assistant asks to repair now, the ignored ones among them ([IssuesJson]). */
@Serializable
@SerialName("repairs/list_issues")
internal data class RepairsListIssuesMessage(val id: Int) : ClientMessage
