package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The texts of [category] in [language] for each of the [integration]s ([TranslationsJson]). */
@Serializable
@SerialName("frontend/get_translations")
internal data class GetTranslationsMessage(
    val id: Int,
    val language: String,
    val category: String,
    val integration: List<String>,
) : ClientMessage

/** The texts by their full keys, such as `component.hue.title`. */
@Serializable
internal data class TranslationsJson(val resources: Map<String, String> = emptyMap())
