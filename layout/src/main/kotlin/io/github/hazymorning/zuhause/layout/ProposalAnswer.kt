package io.github.hazymorning.zuhause.layout

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The user's answer to the room proposal. It is stored beside the changes, and no reset or undo drops it. */
@Serializable
public sealed interface ProposalAnswer {
    @Serializable
    @SerialName("confirmed")
    public data class Confirmed(public val rooms: List<ProposalRoom>) : ProposalAnswer

    @Serializable
    @SerialName("skipped")
    public data object Skipped : ProposalAnswer
}
