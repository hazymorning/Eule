package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.runtime.Immutable
import io.github.hazymorning.zuhause.design.icon.Glyph

/**
 * Something a sheet does on a tap, as one of its keys ([MainKeys], [GlyphKeys], [SheetFoot]): [text] short and saying
 * just what happens, such as "Turn off"; where keys share a row, each shows its [glyph] alone, which [text] names for
 * TalkBack. Where the action switches something, its key wears that state as the card of it does ([isOn]): in the
 * accent while it is on, open or running, such as Turn off under a lamp that is on, or Pause while a robot vacuum
 * cleans; else on a control's face, as every key that only does something, such as Turn on, Activate or Create. While
 * [isPending] it takes no further taps. While not [isEnabled] it takes none, and stays where it is, faded, so that no
 * key moves as the state changes. One that [needsHold], such as a lock's, runs only once a finger has held it for
 * about a second, and says so in its words ([io.github.hazymorning.zuhause.design.control.HoldButton]).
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
