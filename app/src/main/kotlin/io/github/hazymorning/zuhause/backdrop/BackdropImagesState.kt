package io.github.hazymorning.zuhause.backdrop

/** The stored backdrop images, by key. */
data class BackdropImagesState(val records: Map<String, BackdropRecord> = emptyMap())
