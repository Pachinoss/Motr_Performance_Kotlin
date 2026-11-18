package com.example.taller

import android.os.Bundle
import android.graphics.Color
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.example.taller.ui.TallerApp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var audi: AudiScene? = null
    private var sceneStarted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_MyApplication)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContentView(R.layout.activity_main)

        val layout = findViewById<View>(R.id.main)
        val scene = AudiScene(findViewById(R.id.audi_scene))
        audi = scene
        ViewCompat.setOnApplyWindowInsetsListener(layout) { view, insets ->
            val safeArea = insets.getInsets(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(left = safeArea.left, top = safeArea.top, right = safeArea.right)
            scene.showKeyboard(insets.isVisible(WindowInsetsCompat.Type.ime()))
            insets
        }

        findViewById<ComposeView>(R.id.taller_content).setContent {
            TallerApp(
                onRouteChanged = scene::showScreen,
                onHomeScrolled = scene::rotateWithScroll,
                onHomeDragged = scene::rotateWithDrag,
                hoodOpen = scene.hoodOpen,
                hoodAvailable = scene.hoodAvailable,
                onToggleHood = scene::toggleHood
            )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !sceneStarted) {
            sceneStarted = true
            window.decorView.post {
                lifecycleScope.launch { audi?.loadScene() }
            }
        }
    }

    override fun onDestroy() {
        audi?.cancelAnimations()
        super.onDestroy()
    }
}

