package com.eee28.aod

import android.app.Activity
import android.app.AlertDialog
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout

class ClockActivity : Activity() {
    companion object {
        var showing: ClockActivity? = null
    }

    private lateinit var clock: ClockView
    private lateinit var doubleTap: GestureDetector
    private lateinit var button: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // draw behind the camera cutout too
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        window.setDecorFitsSystemWindows(false)
        actionBar?.hide()
        clock = ClockView(this) { settings() }
        setContentView(clock)
        button = Button(this)
        button.text = "Settings"
        button.setOnClickListener { settings() }
        addContentView(button, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.END))
        doubleTap = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (showing != null) finish()
                return true
            }
        })
        apply(intent)
        if (clock.prefs.getBoolean("screenOff", false))
            startForegroundService(Intent(this, ScreenService::class.java))
        if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != 0)
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    private fun hideBars() {
        window.insetsController?.let {
            it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            it.hide(WindowInsets.Type.systemBars())
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideBars()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        apply(intent)
    }

    private fun apply(intent: Intent) {
        val aod = intent.getBooleanExtra("aod", false)
        showing = if (aod) this else null
        button.visibility = if (aod) View.GONE else View.VISIBLE
        setShowWhenLocked(aod)
        setTurnScreenOn(aod)
        val attributes = window.attributes
        attributes.screenBrightness = if (aod) 0.08f else -1f
        window.attributes = attributes
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        doubleTap.onTouchEvent(event)
        return super.dispatchTouchEvent(event)
    }

    override fun onDestroy() {
        if (showing === this) showing = null
        super.onDestroy()
    }

    private fun musicAccess() {
        val granted = getSystemService(NotificationManager::class.java)
            .isNotificationListenerAccessGranted(ComponentName(this, MediaListener::class.java))
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(if (granted) "Music access is on" else "Music access")
            .setMessage("1. Tap Notification access and try to turn on AOD Kotlin.\n" +
                "2. If Android blocks it, come back and tap App info. Open the three-dot menu and choose Allow restricted settings.\n" +
                "3. Tap Notification access again and turn it on.")
            .setPositiveButton("Notification access") { _, _ ->
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
            .setNeutralButton("App info") { _, _ ->
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            }
            .show()
    }

    private fun settings() {
        val p = clock.prefs
        val keys = arrayOf("layout", "face", "accent", "seconds", "island", "night")
        val names = arrayOf(
            arrayOf("Layout: Info", "Layout: Minimal"),
            arrayOf("Clock: Tourbillon", "Clock: Digital"),
            arrayOf("Accent: White", "Accent: Amber", "Accent: Red", "Accent: Green"),
            arrayOf("Second hand: On", "Second hand: Off"),
            arrayOf("Island: Top and bottom", "Island: Top", "Island: Bottom"),
            arrayOf("Night dimming: Off", "Night dimming: On"))
        val on = p.getBoolean("screenOff", false)
        val items = Array(keys.size) { names[it][p.getInt(keys[it], 0)] } + arrayOf(
            "Allow music access",
            "Allow display over other apps",
            if (on) "Screen-off clock: On" else "Screen-off clock: Off")
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Customize")
            .setItems(items) { _, i ->
                when (i) {
                    keys.size -> musicAccess()
                    keys.size + 1 -> startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")))
                    keys.size + 2 -> {
                        val service = Intent(this, ScreenService::class.java)
                        if (on) stopService(service) else startForegroundService(service)
                        p.edit().putBoolean("screenOff", !on).apply()
                        settings()
                    }
                    else -> {
                        p.edit().putInt(keys[i], (p.getInt(keys[i], 0) + 1) % names[i].size).apply()
                        clock.invalidate()
                        settings()
                    }
                }
            }
            .setPositiveButton("Done") { _, _ -> hideBars() }
            .show()
    }
}
