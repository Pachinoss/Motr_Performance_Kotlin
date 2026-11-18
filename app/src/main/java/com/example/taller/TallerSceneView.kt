package com.example.taller

import android.content.Context
import io.github.sceneview.SceneView

// El coche no necesita dibujarse a 60 fps mientras el usuario rellena un formulario.
internal class TallerSceneView(context: Context) : SceneView(context, cameraManipulator = null) {
    var loadingModel = true
    private var lastFrame = 0L
    private var activeUntil = 0L

    init {
        addOnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
            val scale = minOf(1f, 1.5f / resources.displayMetrics.density)
            val width = ((right - left) * scale).toInt().coerceAtLeast(1)
            val height = ((bottom - top) * scale).toInt().coerceAtLeast(1)
            holder.setFixedSize(width, height)
            requestRender()
        }
    }

    fun requestRender() {
        activeUntil = System.nanoTime() + 1_000_000_000L
    }

    override fun onFrame(frameTimeNanos: Long) {
        if (!isShown) return
        val moving = loadingModel || frameTimeNanos < activeUntil
        val interval = if (moving) 33_333_333L else 500_000_000L
        if (frameTimeNanos - lastFrame < interval) return
        lastFrame = frameTimeNanos
        super.onFrame(frameTimeNanos)
    }
}

