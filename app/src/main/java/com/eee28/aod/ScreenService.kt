package com.eee28.aod

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.os.IBinder

class ScreenService : Service() {
    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val showing = ClockActivity.showing
            if (showing != null) {
                showing.finish()
                return
            }
            if (getSystemService(AudioManager::class.java).mode != AudioManager.MODE_NORMAL) return
            val battery = getSystemService(BatteryManager::class.java)
            if (!battery.isCharging && battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) <= 15) return
            startActivity(Intent(context, ClockActivity::class.java)
                .putExtra("aod", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("aod", "AOD running", NotificationManager.IMPORTANCE_MIN))
        startForeground(1, Notification.Builder(this, "aod")
            .setSmallIcon(R.drawable.icon).setContentTitle("AOD is on").build())
        registerReceiver(screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    override fun onDestroy() {
        unregisterReceiver(screenOff)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
