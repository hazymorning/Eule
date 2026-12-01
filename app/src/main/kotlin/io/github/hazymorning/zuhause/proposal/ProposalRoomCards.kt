package io.github.hazymorning.zuhause.proposal

/** A proposed room as listed: its name, how many cards it would hold and the names of the first of them. */
data class ProposalRoomCards(val name: String?, val count: Int, val names: List<String>)
