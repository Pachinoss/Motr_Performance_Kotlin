package com.example.taller

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

class GarageBackdrop(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val paint = Paint()
    private var shutter: Shader? = null
    private var sides: Shader? = null
    private var floor: Shader? = null

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        val stripeHeight = 36f * resources.displayMetrics.density
        shutter = LinearGradient(
            0f, 0f, 0f, stripeHeight,
            intArrayOf(0xFF101114.toInt(), 0xFF53565B.toInt(), 0xFF2D3035.toInt(),
                0xFF24262B.toInt(), 0xFF14161A.toInt()),
            floatArrayOf(0f, 4f / 36f, 7f / 36f, 33f / 36f, 1f),
            Shader.TileMode.REPEAT
        )
        sides = LinearGradient(
            0f, 0f, width.toFloat(), 0f,
            intArrayOf(0x99000000.toInt(), Color.TRANSPARENT, Color.TRANSPARENT, 0x99000000.toInt()),
            floatArrayOf(0f, .25f, .75f, 1f), Shader.TileMode.CLAMP
        )
        floor = LinearGradient(
            0f, height * .55f, 0f, height.toFloat(),
            Color.TRANSPARENT, 0xFF050506.toInt(), Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        paint.shader = shutter
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = sides
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = floor
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }
}
