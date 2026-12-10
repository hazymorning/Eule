package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.runtime.Immutable

/**
 * Something a sheet does on a tap, as one of its keys ([KeysAlike], [SheetFoot]): [text] short and saying just what
 * happens, such as "Dock", as every key of a sheet says it in its words.
 * The action a sheet is there for, or the answer that goes ahead, stands in the accent at the sheet's foot, whatever
 * else; any other key lies on a control's face, but in the accent while what it changes is on, open or running
 * ([isOn]). While [isPending] it takes no further taps, and a ring turns beside its words. One that [canWait] sends
 * something off and may so wait for the answer: the keys across a sheet keep room for its ring, so that none moves as
 * it turns. While not [isEnabled] it takes no taps, and stays where it is, faded, so that no key moves as the state
 * changes. One that [needsHold], such as a lock's, runs only once a finger has held it for about a second, and says so
 * in its words ([io.github.hazymorning.zuhause.design.control.HoldButton]).
 */
@Immutable
public class SheetAction(
    public val text: String,
    public val onTap: () -> Unit,
    public val isOn: Boolean = false,
    public val isPending: Boolean = false,
    public val isEnabled: Boolean = true,
    public val needsHold: Boolean = false,
    public val canWait: Boolean = false,
)
