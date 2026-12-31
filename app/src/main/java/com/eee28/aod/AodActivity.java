package com.eee28.aod;

import android.app.Activity;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.WebView;
import android.widget.FrameLayout;

/** The dim clock drawn over the lock screen. Double tap, or the power button, closes it. */
public class AodActivity extends Activity implements SensorEventListener {
    static AodActivity showing;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WebView web;
    private int step;

    // moves the clock a little every minute so the AMOLED screen does not burn in
    private final Runnable shift = new Runnable() {
        @Override public void run() {
            int[][] p = {{0, 0}, {1, -2}, {-1, -1}, {1, 1}, {-1, 2}, {0, -3}, {0, 3}};
            float d = 6 * getResources().getDisplayMetrics().density;
            web.setTranslationX(p[step % p.length][0] * d);
            web.setTranslationY(p[step % p.length][1] * d);
            step++;
            handler.postDelayed(this, 60_000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        showing = this;
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = 0.01f;
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        getWindow().setAttributes(lp);
        getWindow().setDecorFitsSystemWindows(false);

        web = Clocks.view(this, true);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        root.addView(web);
        final GestureDetector taps = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onDoubleTap(MotionEvent e) { finish(); return true; }
        });
        View cover = new View(this);   // swallows touches so the page cannot be swiped by accident
        cover.setOnTouchListener((v, e) -> taps.onTouchEvent(e));
        root.addView(cover);
        setContentView(root);
        handler.post(shift);
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        WindowInsetsController c = getWindow().getInsetsController();
        if (focus && c != null) {
            c.hide(WindowInsets.Type.systemBars());
            c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    // in a pocket (something right in front of the screen) show pure black
    @Override protected void onResume() {
        super.onResume();
        SensorManager m = getSystemService(SensorManager.class);
        Sensor s = m.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        if (s != null) m.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL);
    }

    @Override protected void onPause() {
        getSystemService(SensorManager.class).unregisterListener(this);
        super.onPause();
    }

    @Override public void onSensorChanged(SensorEvent e) {
        boolean near = e.values[0] < Math.min(5f, e.sensor.getMaximumRange());
        web.setVisibility(near ? View.INVISIBLE : View.VISIBLE);
    }

    @Override public void onAccuracyChanged(Sensor s, int a) { }

    @Override protected void onDestroy() {
        handler.removeCallbacks(shift);
        if (showing == this) showing = null;
        web.destroy();
        super.onDestroy();
    }
}
