package com.eee28.aod;

import android.app.Activity;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;

final class Clocks {
    static WebView view(Activity a, boolean aod) {
        WebView w = new WebView(a);
        w.setBackgroundColor(0xFF000000);
        w.setOverScrollMode(View.OVER_SCROLL_NEVER);
        w.setOnLongClickListener(v -> true);
        w.setHapticFeedbackEnabled(false);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100);   // the layout must not change with the phone's font size
        w.addJavascriptInterface(new Phone(a), "Phone");   // only our own page is ever loaded
        w.loadUrl("file:///android_asset/aod.html" + (aod ? "?aod" : ""));
        return w;
    }
}
