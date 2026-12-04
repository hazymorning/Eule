package io.github.hazymorning.zuhause

import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.haclient.ControlId
import kotlinx.serialization.Serializable

@Serializable
data class BundleKey(val main: ControlId) : NavKey
