package com.eee28.aod;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.webkit.WebView;
import android.widget.FrameLayout;

/** The app screen: choose a clock, choose what shows under it, set up, switch on or off. */
public class MainActivity extends Activity {
    private WebView web;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = Clocks.view(this, false);
        FrameLayout page = new FrameLayout(this);
        page.setBackgroundColor(0xFF000000);
        page.setFitsSystemWindows(true);
        page.addView(web);
        setContentView(page);

        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 1);
    }

    @Override protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }
}
