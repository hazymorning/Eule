package io.github.hazymorning.zuhause.feature.bundles

import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.haclient.ControlId
import kotlinx.serialization.Serializable

/** The bundles page, a step down from Settings. */
@Serializable
public data object BundlesKey : NavKey

/** The page of [main]'s bundle. */
@Serializable
public data class BundleKey(public val main: ControlId) : NavKey
