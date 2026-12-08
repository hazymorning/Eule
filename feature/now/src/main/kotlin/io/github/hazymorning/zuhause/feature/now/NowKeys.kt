package io.github.hazymorning.zuhause.feature.now

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The list of what is going on now, which Home's head opens. */
@Serializable
public data object NowListKey : NavKey

/** The page of what Home's head tells, a step down from Settings: which topics the user sees. */
@Serializable
public data object NowSettingsKey : NavKey
