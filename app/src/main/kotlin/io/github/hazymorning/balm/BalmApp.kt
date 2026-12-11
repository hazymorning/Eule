package io.github.hazymorning.balm

import android.app.Application
import android.content.Context
import io.github.hazymorning.balm.data.LegacyData

class BalmApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        // Before anything reads a file or starts a WebView.
        LegacyData.removeOnce(this)
        graph = AppGraph(this).also { it.load() }
    }
}

val Context.graph: AppGraph get() = (applicationContext as BalmApp).graph
