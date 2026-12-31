package com.eee28.aod

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// restarts the screen-off clock after a reboot or an app update
class StartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        if (context.getSharedPreferences("ui", Context.MODE_PRIVATE).getBoolean("screenOff", false))
            context.startForegroundService(Intent(context, ScreenService::class.java))
    }
}
