package io.github.hazymorning.zuhause

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        Choices(newBase).applyTo(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as App
        // A frame waits until the stored files are read, so the first one shows the home as last seen, and while a
        // re-rank's layout is generated.
        window.decorView.viewTreeObserver.addOnPreDrawListener {
            app.state.value.run { isRestored && !isReranking }
        }
        setContent { AppNavigation(app) }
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
