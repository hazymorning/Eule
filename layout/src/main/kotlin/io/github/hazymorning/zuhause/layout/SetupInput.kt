package io.github.hazymorning.zuhause.layout

/**
 * What self-setup needs besides the home: the rooms the user created, the proposal answer, use as of the last re-rank,
 * the word lists from the app's resources, and the design specification's sizes, grouping threshold and favourite
 * slots, as many as the favourites show in each form.
 */
public data class SetupInput(
    public val createdRooms: List<LayoutChange.CreateRoom>,
    public val proposal: ProposalAnswer?,
    public val use: UseRecord,
    public val roomWords: List<RoomWord>,
    public val leftOutWords: LeftOutWords,
    public val sizeRules: SizeRules,
    public val groupingMinCards: Int,
    public val favouriteSlots: Map<SectionForm, Int>,
)
