package io.github.hazymorning.zuhause

import android.os.Bundle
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
        // A frame waits until the stored files are read, so the first one shows the home as last seen, and while a
        // re-rank's layout is generated.
        window.decorView.viewTreeObserver.addOnPreDrawListener {
            app.state.value.run { isRestored && !isReranking }
        }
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
