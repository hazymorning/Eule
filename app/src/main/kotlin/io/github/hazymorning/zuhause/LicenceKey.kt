package io.github.hazymorning.zuhause

import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.settings.Notice
import kotlinx.serialization.Serializable

@Serializable
data class LicenceKey(val notice: Notice) : NavKey
