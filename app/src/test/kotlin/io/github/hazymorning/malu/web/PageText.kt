package io.github.hazymorning.malu.web

/** The page as a first load serves it. */
internal fun Page.text(): String = html(load = 1, opening = false, runtime = "/_malu/runtime.js", base = "/_malu/base.css")
