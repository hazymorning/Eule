package io.github.hazymorning.zuhause.feature.now

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The list of what is going on now, which Home's head opens. */
@Serializable
public data object NowListKey : NavKey

/** The page of what Home's head tells, a step down from Settings: what the user sees, and who sees what. */
@Serializable
public data object NowSettingsKey : NavKey

/** The page of who sees the topic under [topic], a step down from [NowSettingsKey]. */
@Serializable
public data class NowAudienceKey(public val topic: String) : NavKey
