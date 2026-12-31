package com.eee28.aod

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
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

class TourbillonView(context: Context) : View(context), SensorEventListener {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val steel = intArrayOf(0xFFF4F4F4.toInt(), 0xFF55585E.toInt(), 0xFFD6D8DC.toInt(), 0xFF3A3C42.toInt(), 0xFFF4F4F4.toInt())
    private val case = SweepGradient(0f, 0f, steel, null)
    private val dial = RadialGradient(-30f, -40f, 150f, intArrayOf(0xFF34373E.toInt(), 0xFF101114.toInt(), 0xFF050506.toInt()), null, Shader.TileMode.CLAMP)
    private val metal = LinearGradient(-4f, 0f, 4f, 0f, intArrayOf(Color.WHITE, 0xFFD0D2D6.toInt(), 0xFF6C6F76.toInt()), floatArrayOf(0f, 0.5f, 0.51f), Shader.TileMode.CLAMP)

    // sunray brushing: two soft beams of light across the dial
    private val sunray = SweepGradient(0f, 0f, intArrayOf(0x00FFFFFF, 0x30FFFFFF, 0x00FFFFFF, 0x00FFFFFF, 0x30FFFFFF, 0x00FFFFFF, 0x00FFFFFF),
        floatArrayOf(0f, 0.12f, 0.24f, 0.5f, 0.62f, 0.74f, 1f))
    private val turn = Matrix()
    private var tilt = 0f
    private val sensors = context.getSystemService(SensorManager::class.java)

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        sensors.unregisterListener(this)
        if (isVisible) {
            sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
            invalidate()
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        tilt += ((event.values[0] * 12f + event.values[1] * 6f) - tilt) * 0.15f
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    // crest outline, in the same coordinates as the original artwork
    private val crest = Path().apply {
        outline(this, "40,255 450,28 450,118 115,300 119,513 237,456 238,520 115,575 111,722 231,774 232,842 48,765")
        outline(this, "258,291 450,186 450,271 330,338 330,503 450,435 450,511 330,578 329,819 396,850 396,920 270,857")
        outline(this, "478,28 893,257 893,331 558,158 558,201 893,386 893,473 558,289 557,474 718,398 796,441 479,586")
        outline(this, "417,627 444,575 598,502 640,525 640,634 622,656 481,751 481,796 640,719 640,790 417,892 417,744 440,716 572,624 572,586 481,624 481,648 417,678")
        outline(this, "661,568 688,520 822,452 893,488 893,564 858,599 893,619 893,693 863,723 699,797 661,784 661,691 688,664 661,646")
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(Color.BLACK)
        c.translate(width / 2f, height / 2f)
        val scale = minOf(width, height) * 0.46f / 100f
        c.scale(scale, scale)

        turn.setRotate(tilt)
        case.setLocalMatrix(turn)
        fill(case)
        c.drawCircle(0f, 0f, 100f, paint)
        fill(null, 0xFF17181C.toInt())
        c.drawCircle(0f, 0f, 93f, paint)
        fill(dial)
        c.drawCircle(0f, 0f, 90f, paint)
        turn.setRotate(-tilt * 1.6f - 20f)
        sunray.setLocalMatrix(turn)
        fill(sunray)
        c.drawCircle(0f, 0f, 90f, paint)

        ring(c, 6..66 step 3, 0.25f, 0x14FFFFFF)

        fill(null, 0xFF9A9DA4.toInt())
        c.save()
        for (i in 0 until 60) {
            c.drawRect(-0.25f, -88f, 0.25f, -84f, paint)
            c.rotate(6f)
        }
        c.restore()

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

        c.save()
        c.translate(-11f, -62f)
        c.scale(22f / 895f, 22f / 895f)
        c.translate(-20f, -10f)
        ring(c, IntRange.EMPTY, 14f, 0xFFB8BAC0.toInt())
        c.drawPath(crest, paint)
        c.restore()
        label(c, "TOURBILLON", 0f, -30f, 6f, 0xFF9A9DA4.toInt(), 0.3f)

        val now = Calendar.getInstance()
        val minute = now[Calendar.MINUTE]
        val second = now[Calendar.SECOND] + now[Calendar.MILLISECOND] / 1000f
        val date = now[Calendar.DAY_OF_MONTH]
        subdial(c, -46f, (now[Calendar.HOUR_OF_DAY] + minute / 60f) * 15f, "24", "12")
        subdial(c, 46f, date * 360f / 31f, "31", date.toString())

        tourbillon(c, second)
        hand(c, now[Calendar.HOUR] * 30 + minute / 2f, 48f, 5f)
        hand(c, minute * 6 + second / 10, 76f, 3.6f)

        fill(case)
        c.drawCircle(0f, 0f, 4.5f, paint)
        fill(null, Color.BLACK)
        c.drawCircle(0f, 0f, 1.5f, paint)

        if (isShown) postInvalidateDelayed(33)
    }

    private fun outline(path: Path, points: String) {
        points.split(" ").forEachIndexed { i, point ->
            val (x, y) = point.split(",").map { it.toFloat() }
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    private fun label(c: Canvas, value: String, x: Float, y: Float, size: Float, color: Int, spacing: Float = 0f) {
        fill(null, color)
        paint.textSize = size
        paint.textAlign = Paint.Align.CENTER
        paint.letterSpacing = spacing
        c.drawText(value, x, y, paint)
    }

    private fun subdial(c: Canvas, x: Float, degrees: Float, topText: String, bottomText: String) {
        c.save()
        c.translate(x, -2f)
        fill(null, 0xFF0A0B0D.toInt())
        c.drawCircle(0f, 0f, 18f, paint)
        ring(c, 18..18, 1.2f, 0xFF7C7F86.toInt())
        fill(null, 0xFF9A9DA4.toInt())
        c.save()
        for (i in 0 until 12) {
            c.drawRect(-0.25f, -16f, 0.25f, -13.5f, paint)
            c.rotate(30f)
        }
        c.restore()
        label(c, topText, 0f, -7f, 4.5f, 0xFF9A9DA4.toInt())
        label(c, bottomText, 0f, 11f, 6f, Color.WHITE)
        c.rotate(degrees)
        hand(c, 0f, 13f, 1.4f)
        fill(case)
        c.drawCircle(0f, 0f, 1.8f, paint)
        c.restore()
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
        paint.letterSpacing = 0f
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
