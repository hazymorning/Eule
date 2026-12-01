package io.github.hazymorning.zuhause

import android.os.Bundle
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.home.HomeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as App
        // The first frame waits until the stored files are read, so it shows the home as last seen.
        val content = window.decorView
        content.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean =
                    app.state.value.isRestored.also { isReady ->
                        if (isReady) content.viewTreeObserver.removeOnPreDrawListener(this)
                    }
            },
        )
        setContent {
            AppTheme {
                HomeScreen(homeName = null)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as App).start()
    }

    override fun onStop() {
        (application as App).stop()
        super.onStop()
    }
}
