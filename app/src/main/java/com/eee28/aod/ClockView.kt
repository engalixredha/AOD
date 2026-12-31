package com.eee28.aod

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import java.util.Calendar

class ClockView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val tick = object : Runnable {
        override fun run() {
            invalidate()
            postDelayed(this, 1000 - System.currentTimeMillis() % 1000)
        }
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        removeCallbacks(tick)
        if (isVisible) post(tick)
    }

    override fun onDraw(canvas: Canvas) {
        val now = Calendar.getInstance()
        val radius = minOf(width, height) * 0.42f
        canvas.translate(width / 2f, height / 2f)
        canvas.scale(radius / 100f, radius / 100f)

        paint.style = Paint.Style.STROKE
        paint.color = Color.DKGRAY
        paint.strokeWidth = 1.2f
        canvas.drawCircle(0f, 0f, 100f, paint)

        for (i in 0 until 60) {
            val major = i % 5 == 0
            line(canvas, i * 6f, if (major) 84f else 91f, 95f, if (major) 2.4f else 0.7f, Color.LTGRAY)
        }

        val minute = now[Calendar.MINUTE]
        val second = now[Calendar.SECOND]
        line(canvas, now[Calendar.HOUR] * 30f + minute * 0.5f, -10f, 52f, 5f, Color.WHITE)
        line(canvas, minute * 6f + second * 0.1f, -12f, 78f, 3.4f, Color.WHITE)
        line(canvas, second * 6f, -18f, 86f, 1f, Color.GRAY)

        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        canvas.drawCircle(0f, 0f, 3.5f, paint)
    }

    private fun line(canvas: Canvas, degrees: Float, from: Float, to: Float, width: Float, color: Int) {
        paint.color = color
        paint.strokeWidth = width
        canvas.save()
        canvas.rotate(degrees)
        canvas.drawLine(0f, -from, 0f, -to, paint)
        canvas.restore()
    }
}
