package com.eee28.aod;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.IBinder;

/** Stays alive in the background and opens the clock when the screen is switched off. */
public class AodService extends Service {
    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            // power pressed while the clock was showing: close it and leave the screen off
            if (AodActivity.showing != null) { AodActivity.showing.finish(); return; }
            // not during a call, and not on a nearly empty battery
            if (getSystemService(AudioManager.class).getMode() != AudioManager.MODE_NORMAL) return;
            BatteryManager b = getSystemService(BatteryManager.class);
            if (!b.isCharging() && b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) <= 15) return;
            startActivity(new Intent(c, AodActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    };

    static void start(Context c) {
        c.getSharedPreferences("aod", MODE_PRIVATE).edit().putBoolean("on", true).apply();
        c.startForegroundService(new Intent(c, AodService.class));
    }

    static void stop(Context c) {
        c.getSharedPreferences("aod", MODE_PRIVATE).edit().putBoolean("on", false).apply();
        c.stopService(new Intent(c, AodService.class));
    }

    @Override public void onCreate() {
        super.onCreate();
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("aod", "AOD running", NotificationManager.IMPORTANCE_MIN));
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        startForeground(1, new Notification.Builder(this, "aod")
                .setSmallIcon(R.drawable.icon).setContentTitle("AOD is on").setContentIntent(open).build());
        registerReceiver(screenOff, new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }

    @Override public int onStartCommand(Intent i, int flags, int id) { return START_STICKY; }

    @Override public void onDestroy() { unregisterReceiver(screenOff); super.onDestroy(); }

    @Override public IBinder onBind(Intent i) { return null; }
}
