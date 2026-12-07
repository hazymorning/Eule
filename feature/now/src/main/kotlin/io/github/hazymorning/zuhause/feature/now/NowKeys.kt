package io.github.hazymorning.zuhause.feature.now

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The list of what is going on now, which a tap on Home's head opens as a sheet. */
@Serializable
public data object NowListKey : NavKey
