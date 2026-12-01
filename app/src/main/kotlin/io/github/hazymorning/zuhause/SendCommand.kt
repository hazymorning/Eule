package io.github.hazymorning.zuhause

import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.layout.LayoutKey

/** [App.send] as the screens call it: a command, what it is a use of, and whether it is a use of its own. */
typealias SendCommand = (command: Command, subjects: List<LayoutKey>, isUse: Boolean) -> Unit
