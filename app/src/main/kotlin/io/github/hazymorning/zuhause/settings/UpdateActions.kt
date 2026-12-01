package io.github.hazymorning.zuhause.settings

/** What the update section's action does: the update's verbs and Android's "Install unknown apps" page. */
data class UpdateActions(val download: () -> Unit, val install: () -> Unit, val allow: () -> Unit)
