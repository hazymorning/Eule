package io.github.hazymorning.balm

import android.util.Log

fun diag(message: String) {
    try {
        Log.i("BalmDiag", message)
    } catch (e: RuntimeException) {
        println("BalmDiag $message")
    }
}
