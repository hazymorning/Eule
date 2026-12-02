package io.github.hazymorning.zuhause.design.remote

import androidx.annotation.StringRes
import io.github.hazymorning.zuhause.design.R

/** The keys of the D-pad card. */
public enum class DpadKey(@param:StringRes internal val label: Int) {
    Up(R.string.dpad_up),
    Down(R.string.dpad_down),
    Left(R.string.dpad_left),
    Right(R.string.dpad_right),
    Ok(R.string.dpad_ok),
    Back(R.string.dpad_back),
    Home(R.string.dpad_home),
    Menu(R.string.dpad_menu),
}
