package com.eee28.aod;

import android.app.AlarmManager;
import android.content.Context;
import android.os.BatteryManager;
import android.text.format.DateFormat;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;

final class Clocks {
    /** What the clock page may ask the phone. */
    public static final class Phone {
        private final Context c;
        Phone(Context c) { this.c = c.getApplicationContext(); }

        @JavascriptInterface public String battery() {
            BatteryManager b = c.getSystemService(BatteryManager.class);
            return b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + "%" + (b.isCharging() ? ", charging" : "");
        }

        @JavascriptInterface public String alarm() {
            AlarmManager.AlarmClockInfo a = c.getSystemService(AlarmManager.class).getNextAlarmClock();
            if (a == null || a.getTriggerTime() - System.currentTimeMillis() > 24 * 3600_000L) return "";
            return DateFormat.getTimeFormat(c).format(a.getTriggerTime());
        }
    }

    static WebView view(Context c, boolean aod) {
        WebView w = new WebView(c);
        w.setBackgroundColor(0xFF000000);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        w.addJavascriptInterface(new Phone(c), "Phone");
        w.loadUrl("file:///android_asset/aod.html" + (aod ? "?aod" : ""));
        return w;
    }
}
