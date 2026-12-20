package io.github.syedmsidsm.kaagaz

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.edit

class MainActivity : ComponentActivity() {
    private val state by viewModels<KaagazViewModel>()

    override fun onResume() {
        super.onResume()
        if (state.voice.ready) state.voice.refresh()
    }

    override fun onStop() {
        super.onStop()
        state.voice.stop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Light only in this preview, so the status and navigation bar icons stay dark.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)

        val prefs = getPreferences(MODE_PRIVATE)
        if (savedInstanceState == null && !prefs.getBoolean("welcomed", false)) state.showWelcome = true

        setContent {
            KaagazTheme {
                Surface(Modifier.fillMaxSize(), color = Paper) {
                    Box(Modifier.safeDrawingPadding()) {
                        val verdict = state.verdict
                        BackHandler(enabled = verdict != null, onBack = state::back)
                        BackHandler(enabled = state.camera) { state.camera = false }
                        when {
                            state.camera -> CameraScreen(state)
                            verdict == null -> MainScreen(state)
                            state.lesson != null -> LessonScreen(state.lesson!!, state)
                            state.xray -> XrayScreen(verdict) { state.xray = false }
                            else -> ResultScreen(verdict, state)
                        }
                    }
                    if (state.showWelcome) {
                        fun close() {
                            state.showWelcome = false
                            prefs.edit { putBoolean("welcomed", true) }
                        }
                        Welcome(
                            onExample = { close(); state.tryFirstExample() },
                            onClose = ::close,
                        )
                    }
                }
            }
        }
    }
}
