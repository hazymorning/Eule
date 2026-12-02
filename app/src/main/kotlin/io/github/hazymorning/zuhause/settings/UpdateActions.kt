package io.github.hazymorning.zuhause.settings

/** What the update row's chip does: the update's verbs and Android's "Install unknown apps" page. */
data class UpdateActions(val fetch: () -> Unit, val install: () -> Unit, val allow: () -> Unit)
