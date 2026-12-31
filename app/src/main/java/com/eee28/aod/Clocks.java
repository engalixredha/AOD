package com.eee28.aod;

import android.content.Context;
import android.webkit.WebSettings;
import android.webkit.WebView;

final class Clocks {
    static WebView view(Context c, boolean aod) {
        WebView w = new WebView(c);
        w.setBackgroundColor(0xFF000000);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        w.loadUrl("file:///android_asset/clocks.html" + (aod ? "?aod" : ""));
        return w;
    }
}
