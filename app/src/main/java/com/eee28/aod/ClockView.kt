package com.eee28.aod

import android.animation.ValueAnimator
import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.graphics.*
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.BatteryManager
import android.os.SystemClock
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.webkit.WebView
import android.widget.FrameLayout
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.sin

class ClockView(context: Context, private val openSettings: () -> Unit) : View(context) {
    val prefs = context.getSharedPreferences("ui", Context.MODE_PRIVATE)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var media: MediaController? = null
    private var open = 0f
    private var opened = false
    private var unit = 1f
    private val top = RectF()
    private val bottom = RectF()
    private val close = Runnable { expand(false) }
    private val exams = listOf("Probability" to "2027-01-05", "EM Fields" to "2027-01-10", "Digital Design" to "2027-01-14")
    private var tourbillon: WebView? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post {
            val root = parent as? ViewGroup ?: return@post
            if (tourbillon != null) return@post
            root.setBackgroundColor(Color.BLACK)
            val web = WebView(context)
            web.setBackgroundColor(Color.BLACK)
            web.settings.javaScriptEnabled = true
            web.settings.domStorageEnabled = true
            web.settings.textZoom = 100
            val scale = width / 360f
            root.addView(web, 0, FrameLayout.LayoutParams((345 * scale).toInt(), (360 * scale).toInt()))
            web.loadUrl("file:///android_asset/clocks.html?face=0")
            tourbillon = web
            invalidate()
        }
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) tourbillon?.onResume() else tourbillon?.onPause()
    }

    override fun onDetachedFromWindow() {
        tourbillon?.destroy()
        tourbillon = null
        super.onDetachedFromWindow()
    }

    private val gestures = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            tap(e.x / unit, e.y / unit)
            return true
        }
        override fun onLongPress(e: MotionEvent) = openSettings()
    })

    override fun onTouchEvent(event: MotionEvent) = gestures.onTouchEvent(event)

    private fun expand(value: Boolean) {
        opened = value
        removeCallbacks(close)
        if (value) postDelayed(close, 6000)
        ValueAnimator.ofFloat(open, if (value) 1f else 0f).apply {
            duration = 420
            interpolator = OvershootInterpolator(0.9f)
            addUpdateListener { open = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    private fun tap(x: Float, y: Float) {
        val card = when {
            bottom.contains(x, y) -> bottom
            top.contains(x, y) -> top
            else -> return
        }
        if (card === top && !opened) return expand(true)
        val controls = media?.transportControls ?: return
        if (y > card.bottom - 56) {
            val dx = x - card.centerX()
            when {
                dx < -40 -> controls.skipToPrevious()
                dx > 40 -> controls.skipToNext()
                media?.playbackState?.state == PlaybackState.STATE_PLAYING -> controls.pause()
                else -> controls.play()
            }
            if (card === top) expand(true)
        } else if (card === top) expand(false)
        invalidate()
    }

    private fun findMedia() {
        media = try {
            val manager = context.getSystemService(MediaSessionManager::class.java)
            val all = manager.getActiveSessions(ComponentName(context, MediaListener::class.java))
            all.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: all.firstOrNull()
        } catch (e: SecurityException) {
            null
        }
    }

    private fun text(c: Canvas, value: String, x: Float, y: Float, size: Float, color: Int,
                     align: Paint.Align = Paint.Align.CENTER, bold: Boolean = false) {
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.textSize = size
        paint.textAlign = align
        paint.typeface = Typeface.create(if (bold) "sans-serif-medium" else "sans-serif-light", Typeface.NORMAL)
        c.drawText(value, x, y, paint)
    }

    private fun box(c: Canvas, r: RectF, radius: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        c.drawRoundRect(r, radius, radius, paint)
    }

    override fun onDraw(c: Canvas) {
        findMedia()
        unit = width / 360f
        val h = height / unit
        val accent = intArrayOf(0xFFEEEEEE.toInt(), 0xFFFFB347.toInt(), 0xFFFF5A4F.toInt(), 0xFF5FD39A.toInt())[prefs.getInt("accent", 0)]
        val now = Calendar.getInstance()
        val minute = now[Calendar.MINUTE]
        val island = prefs.getInt("island", 0)
        val watch = prefs.getInt("face", 0) == 0
        val dx = minute % 3 * 3f - 3
        val dy = minute % 5 * 2f - 4
        val cy = h * if (media != null && island != 1) 0.34f else 0.42f
        tourbillon?.let {
            it.visibility = if (watch) VISIBLE else GONE
            it.translationX = (7.5f + dx) * unit
            it.translationY = (cy - 180 + dy) * unit
        }
        if (!watch) c.drawColor(Color.BLACK)
        c.scale(unit, unit)
        top.setEmpty()
        bottom.setEmpty()

        c.save()
        c.translate(dx, dy)
        if (!watch) text(c, SimpleDateFormat("HH:mm", Locale.UK).format(now.time), 180f, cy + 34, 104f, accent)
        text(c, SimpleDateFormat("EEEE, d MMMM", Locale.UK).format(now.time), 180f, cy + 188, 18f, Color.LTGRAY)
        if (prefs.getInt("layout", 0) == 0) info(c, cy + 228, accent)
        c.restore()

        if (media != null) {
            if (island != 1) {
                bottom.set(14f, h - 200, 346f, h - 14)
                card(c, bottom, 1f, accent)
            }
            if (island != 2) {
                val w = 180 + 152 * open
                top.set(180 - w / 2, 34f, 180 + w / 2, 34 + 38 + 148 * open)
                card(c, top, open, accent)
            }
        }
        if (prefs.getInt("night", 0) == 1) c.drawColor(0xA6000000.toInt())

        val playing = media?.playbackState?.state == PlaybackState.STATE_PLAYING
        postInvalidateDelayed(if (playing) 100L else 1000 - System.currentTimeMillis() % 1000)
    }

    private fun info(c: Canvas, y: Float, accent: Int) {
        val battery = context.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val items = mutableListOf("$battery%" to "battery")
        val format = SimpleDateFormat("yyyy-MM-dd HH", Locale.US)
        val next = exams.firstOrNull { format.parse(it.second + " 09")!!.time > System.currentTimeMillis() }
        if (next != null) {
            val days = (format.parse(next.second + " 09")!!.time - System.currentTimeMillis()) / 86400000 + 1
            items.add(0, "${days}d" to next.first)
        }
        context.getSystemService(AlarmManager::class.java).nextAlarmClock?.let {
            items.add(SimpleDateFormat("HH:mm", Locale.UK).format(Date(it.triggerTime)) to "alarm")
        }
        val w = 320f / items.size
        items.forEachIndexed { i, item ->
            val x = 20 + w * (i + 0.5f)
            text(c, item.first, x, y, 24f, accent, bold = true)
            text(c, item.second, x, y + 20, 12f, Color.GRAY)
        }
    }

    private fun card(c: Canvas, r: RectF, amount: Float, accent: Int) {
        val player = media ?: return
        val data = player.metadata
        val state = player.playbackState
        val playing = state?.state == PlaybackState.STATE_PLAYING
        val art = data?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: data?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val radius = 19 + 19 * amount
        box(c, r, radius, 0xFF121214.toInt())
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        paint.color = 0xFF33343A.toInt()
        c.drawRoundRect(r, radius, radius, paint)

        val size = (28 + 36 * amount).coerceAtLeast(28f)
        val pad = (5 + 11 * amount).coerceAtLeast(5f)
        val cover = RectF(r.left + pad, r.top + pad, r.left + pad + size, r.top + pad + size)
        box(c, cover, size / 4, 0xFF2A2A2E.toInt())
        if (art != null) {
            c.save()
            c.clipPath(Path().apply { addRoundRect(cover, size / 4, size / 4, Path.Direction.CW) })
            paint.color = Color.WHITE
            c.drawBitmap(art, null, cover, paint)
            c.restore()
        }

        val phase = SystemClock.elapsedRealtime() / 160.0
        for (i in 0..3) {
            val tall = if (playing) 4 + 10 * abs(sin(phase + i * 1.3)).toFloat() else 4f
            val x = r.right - 36 + i * 6
            box(c, RectF(x, r.top + 19 - tall / 2, x + 3, r.top + 19 + tall / 2), 2f, accent)
        }
        if (amount < 0.8f) return

        c.save()
        c.clipRect(cover.right + 12, r.top, r.right - 46, r.top + 80)
        text(c, data?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Unknown", cover.right + 12, r.top + 42, 18f, Color.WHITE, Paint.Align.LEFT, true)
        text(c, data?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "", cover.right + 12, r.top + 64, 13f, Color.GRAY, Paint.Align.LEFT)
        c.restore()

        val length = data?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        var position = state?.position ?: 0L
        if (playing && state != null) position += ((SystemClock.elapsedRealtime() - state.lastPositionUpdateTime) * state.playbackSpeed).toLong()
        val done = if (length > 0) (position.toFloat() / length).coerceIn(0f, 1f) else 0f
        val y = r.top + 100
        box(c, RectF(r.left + 20, y, r.right - 20, y + 4), 2f, 0xFF333338.toInt())
        box(c, RectF(r.left + 20, y, r.left + 20 + (r.width() - 40) * done, y + 4), 2f, accent)

        val x = r.centerX()
        val by = r.bottom - 32
        paint.style = Paint.Style.FILL
        paint.color = accent
        c.drawCircle(x, by, 22f, paint)
        if (playing) {
            box(c, RectF(x - 7, by - 9, x - 2, by + 9), 1f, Color.BLACK)
            box(c, RectF(x + 2, by - 9, x + 7, by + 9), 1f, Color.BLACK)
        } else triangle(c, x + 2, by, 1f, Color.BLACK)
        triangle(c, x - 84, by, -1f, Color.WHITE)
        triangle(c, x + 84, by, 1f, Color.WHITE)
    }

    private fun triangle(c: Canvas, x: Float, y: Float, direction: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        c.drawPath(Path().apply {
            moveTo(x - 7 * direction, y - 10)
            lineTo(x + 9 * direction, y)
            lineTo(x - 7 * direction, y + 10)
            close()
        }, paint)
    }
}
