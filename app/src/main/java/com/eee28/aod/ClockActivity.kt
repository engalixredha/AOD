package com.eee28.aod

import android.app.Activity
import android.graphics.Color
import android.os.Bundle

class ClockActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(ClockView(this).apply { setBackgroundColor(Color.BLACK) })
    }
}
