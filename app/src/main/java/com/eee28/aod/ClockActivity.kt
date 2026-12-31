package com.eee28.aod

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager

class ClockActivity : Activity() {
    private lateinit var clock: ClockView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        clock = ClockView(this) { settings() }
        setContentView(clock)
    }

    private fun settings() {
        val p = clock.prefs
        val keys = arrayOf("layout", "face", "accent", "seconds", "island", "night")
        val names = arrayOf(
            arrayOf("Layout: Info", "Layout: Minimal"),
            arrayOf("Clock: Analog", "Clock: Digital"),
            arrayOf("Accent: White", "Accent: Amber", "Accent: Red", "Accent: Green"),
            arrayOf("Second hand: On", "Second hand: Off"),
            arrayOf("Island: Top and bottom", "Island: Top", "Island: Bottom"),
            arrayOf("Night dimming: Off", "Night dimming: On"))
        val items = Array(keys.size) { names[it][p.getInt(keys[it], 0)] } + "Allow music access"
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Customize")
            .setItems(items) { _, i ->
                if (i == keys.size) {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                } else {
                    p.edit().putInt(keys[i], (p.getInt(keys[i], 0) + 1) % names[i].size).apply()
                    clock.invalidate()
                    settings()
                }
            }
            .setPositiveButton("Done", null)
            .show()
    }
}
