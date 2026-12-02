package io.github.hazymorning.zuhause

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import io.github.hazymorning.zuhause.card.LocalStills
import io.github.hazymorning.zuhause.media.LocalVolumeKeys
import io.github.hazymorning.zuhause.media.VolumeKeys
import io.github.hazymorning.zuhause.design.R as DesignR

class MainActivity : ComponentActivity() {
    private val volumeKeys = VolumeKeys()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        Choices(newBase).applyTo(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The splash screen ends with the first frame; the window has the canvas from here on.
        setTheme(DesignR.style.Theme_App)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as App
        // A frame waits until the stored files are read, so the first one shows the home as last seen and the splash
        // screen stays until then, and while a re-rank's layout is generated.
        window.decorView.viewTreeObserver.addOnPreDrawListener {
            app.state.value.run { isRestored && !isReranking }
        }
        // A configuration change creates the activity again with the intent that opened it, already run.
        if (savedInstanceState == null) app.shortcuts.openedWith(intent)
        setContent {
            CompositionLocalProvider(LocalVolumeKeys provides volumeKeys, LocalStills provides app.still) {
                AppNavigation(app)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        (application as App).shortcuts.openedWith(intent)
    }

    // The volume keys turn the volume of the player the remote or a speaker's sheet shows; elsewhere the phone's.
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        volumeKeys.onKeyDown(event) || super.onKeyDown(keyCode, event)

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        volumeKeys.onKeyUp(event) || super.onKeyUp(keyCode, event)

    override fun onStart() {
        super.onStart()
        (application as App).start()
    }

    override fun onStop() {
        (application as App).stop()
        super.onStop()
    }
}
