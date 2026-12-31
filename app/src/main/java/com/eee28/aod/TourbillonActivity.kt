package com.eee28.aod

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.view.View
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.sin

class TourbillonActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TourbillonView(this))
    }
}

class TourbillonView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val steel = intArrayOf(0xFFF4F4F4.toInt(), 0xFF55585E.toInt(), 0xFFD6D8DC.toInt(), 0xFF3A3C42.toInt(), 0xFFF4F4F4.toInt())
    private val case = SweepGradient(0f, 0f, steel, null)
    private val dial = RadialGradient(-30f, -40f, 150f, intArrayOf(0xFF34373E.toInt(), 0xFF101114.toInt(), 0xFF050506.toInt()), null, Shader.TileMode.CLAMP)
    private val metal = LinearGradient(-4f, 0f, 4f, 0f, intArrayOf(Color.WHITE, 0xFFD0D2D6.toInt(), 0xFF6C6F76.toInt()), floatArrayOf(0f, 0.5f, 0.51f), Shader.TileMode.CLAMP)

    override fun onDraw(c: Canvas) {
        c.drawColor(Color.BLACK)
        c.translate(width / 2f, height / 2f)
        val scale = minOf(width, height) * 0.46f / 100f
        c.scale(scale, scale)

        fill(case)
        c.drawCircle(0f, 0f, 100f, paint)
        fill(null, 0xFF17181C.toInt())
        c.drawCircle(0f, 0f, 93f, paint)
        fill(dial)
        c.drawCircle(0f, 0f, 90f, paint)

        ring(c, 6..66 step 3, 0.25f, 0x14FFFFFF)

        paint.style = Paint.Style.FILL
        paint.color = 0xFF9A9DA4.toInt()
        for (i in 0 until 60) {
            c.drawRect(-0.25f, -88f, 0.25f, -84f, paint)
            c.rotate(6f)
        }

        for (i in 0 until 12) {
            if (i == 6) continue
            c.save()
            c.rotate(i * 30f)
            fill(metal)
            paint.setShadowLayer(2f, 0.8f, 1.5f, Color.BLACK)
            if (i == 0) {
                c.drawRect(-5f, -81f, -1f, -66f, paint)
                c.drawRect(1f, -81f, 5f, -66f, paint)
            } else c.drawRect(-2.2f, -81f, 2.2f, -68f, paint)
            c.restore()
        }

        val now = Calendar.getInstance()
        val minute = now[Calendar.MINUTE]
        val second = now[Calendar.SECOND] + now[Calendar.MILLISECOND] / 1000f
        tourbillon(c, second)
        hand(c, now[Calendar.HOUR] * 30 + minute / 2f, 48f, 5f)
        hand(c, minute * 6 + second / 10, 76f, 3.6f)

        fill(case)
        c.drawCircle(0f, 0f, 4.5f, paint)
        fill(null, Color.BLACK)
        c.drawCircle(0f, 0f, 1.5f, paint)

        if (isShown) postInvalidateDelayed(33)
    }

    private fun tourbillon(c: Canvas, second: Float) {
        c.save()
        c.translate(0f, 50f)
        fill(case)
        c.drawCircle(0f, 0f, 29f, paint)
        fill(null, 0xFF030304.toInt())
        c.drawCircle(0f, 0f, 26f, paint)

        // balance wheel swings back and forth, three full swings a second
        c.save()
        c.rotate(second * 6f + 140f * sin(second * 3f * 2f * PI.toFloat()))
        ring(c, 15..15, 2f, 0xFFC9A45C.toInt())
        fill(null, 0xFFC9A45C.toInt())
        c.drawRect(-15f, -0.8f, 15f, 0.8f, paint)
        for (i in 0 until 4) {
            c.drawCircle(0f, -16.5f, 1.5f, paint)
            c.rotate(90f)
        }
        ring(c, 3..7 step 1, 0.35f, 0xFF8FA6C8.toInt())
        c.restore()

        // the cage turns once a minute and carries the seconds pointer
        c.rotate(second * 6f)
        for (i in 0 until 3) {
            fill(metal)
            paint.setShadowLayer(2f, 1f, 1.5f, Color.BLACK)
            c.drawRoundRect(-1.8f, -24f, 1.8f, 0f, 1.8f, 1.8f, paint)
            fill(null, 0xFFB0283C.toInt())
            c.drawCircle(0f, -20f, 1.6f, paint)
            c.rotate(120f)
        }
        fill(case)
        c.drawCircle(0f, 0f, 3.5f, paint)
        fill(null, Color.WHITE)
        c.drawCircle(0f, -24f, 1.6f, paint)
        c.restore()
    }

    private fun ring(c: Canvas, radii: IntProgression, width: Float, color: Int) {
        fill(null, color)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = width
        for (r in radii) c.drawCircle(0f, 0f, r.toFloat(), paint)
    }

    private fun fill(shader: Shader?, color: Int = Color.WHITE) {
        paint.style = Paint.Style.FILL
        paint.clearShadowLayer()
        paint.color = color
        paint.shader = shader
    }

    private fun hand(c: Canvas, degrees: Float, length: Float, half: Float) {
        c.save()
        c.rotate(degrees)
        fill(metal)
        paint.setShadowLayer(2.5f, 1.2f, 2f, Color.BLACK)
        c.drawPath(Path().apply {
            moveTo(0f, -length)
            lineTo(half, 0f)
            lineTo(0f, length * 0.18f)
            lineTo(-half, 0f)
            close()
        }, paint)
        c.restore()
    }
}
