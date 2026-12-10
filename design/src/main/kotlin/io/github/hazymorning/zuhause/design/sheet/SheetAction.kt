package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.runtime.Immutable
import io.github.hazymorning.zuhause.design.icon.Glyph

/**
 * Something a sheet does on a tap, as one of its keys ([KeysAlike], [SheetFoot]): [text] short and saying just what
 * happens, such as "Dock"; where keys alike share a row, each shows its [glyph] alone, which [text] names for TalkBack.
 * The action a sheet is there for, or the answer that goes ahead, stands in the accent at the sheet's foot, whatever
 * else; any other key lies on a control's face, but in the accent while what it changes is on, open or running
 * ([isOn]). While [isPending] it takes no further taps. While not [isEnabled] it takes none, and stays where it is,
 * faded, so that no key moves as the state changes. One that [needsHold], such as a lock's, runs only once a finger has
 * held it for about a second, and says so in its words ([io.github.hazymorning.zuhause.design.control.HoldButton]).
 */
@Immutable
public class SheetAction(
    public val text: String,
    public val onTap: () -> Unit,
    public val glyph: Glyph? = null,
    public val isOn: Boolean = false,
    public val isPending: Boolean = false,
    public val isEnabled: Boolean = true,
    public val needsHold: Boolean = false,
)
