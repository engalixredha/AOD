package com.eee28.aod;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

/** Swipe to choose a clock, grant the permissions, switch the AOD on or off. */
public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setFitsSystemWindows(true);
        WebView web = Clocks.view(this, false);
        page.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));

        button(page, "1. Allow display over other apps", () -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));
        button(page, "2. Xiaomi: allow lock screen, pop-ups, autostart", () -> startActivity(new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
        button(page, "Turn AOD on", () -> {
            if (!Settings.canDrawOverlays(this)) { say("Do step 1 first"); return; }
            AodService.start(this);
            say("AOD is on. Press the power button.");
        });
        button(page, "Turn AOD off", () -> { AodService.stop(this); say("AOD is off"); });
        setContentView(page);

        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 1);
    }

    private void button(LinearLayout page, String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> action.run());
        page.addView(b);
    }

    private void say(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
