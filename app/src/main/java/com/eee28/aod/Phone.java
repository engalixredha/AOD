package com.eee28.aod;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import java.io.ByteArrayOutputStream;
import org.json.JSONException;
import org.json.JSONObject;

/** Everything the page may ask of the phone. */
public final class Phone {
    private final Activity a;

    Phone(Activity a) { this.a = a; }

    @JavascriptInterface public String battery() {
        BatteryManager b = a.getSystemService(BatteryManager.class);
        return b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + "%" + (b.isCharging() ? ", charging" : "");
    }

    @JavascriptInterface public String alarm() {
        AlarmManager.AlarmClockInfo next = a.getSystemService(AlarmManager.class).getNextAlarmClock();
        if (next == null || next.getTriggerTime() - System.currentTimeMillis() > 24 * 3600_000L) return "";
        return DateFormat.getTimeFormat(a).format(next.getTriggerTime());
    }

    // ---- what is playing (needs notification access)

    private ComponentName listener() { return new ComponentName(a, MediaListener.class); }

    private MediaController player() {
        try {
            MediaController paused = null;
            for (MediaController p : a.getSystemService(MediaSessionManager.class).getActiveSessions(listener())) {
                PlaybackState s = p.getPlaybackState();
                if (s == null || p.getMetadata() == null) continue;
                if (isPlaying(s)) return p;
                if (paused == null && s.getState() == PlaybackState.STATE_PAUSED) paused = p;
            }
            return paused;
        } catch (SecurityException e) {
            return null;
        }
    }

    private static boolean isPlaying(PlaybackState s) {
        return s.getState() == PlaybackState.STATE_PLAYING || s.getState() == PlaybackState.STATE_BUFFERING;
    }

    private static String text(MediaMetadata m, String first, String second) {
        String s = m.getString(first);
        if (s == null) s = m.getString(second);
        return s == null ? "" : s;
    }

    @JavascriptInterface public String media() {
        MediaController p = player();
        if (p == null) return "null";
        MediaMetadata m = p.getMetadata();
        PlaybackState s = p.getPlaybackState();
        if (m == null || s == null) return "null";
        long pos = Math.max(0, s.getPosition());
        if (s.getState() == PlaybackState.STATE_PLAYING && s.getLastPositionUpdateTime() > 0)
            pos += (long) ((SystemClock.elapsedRealtime() - s.getLastPositionUpdateTime()) * s.getPlaybackSpeed());
        long dur = m.getLong(MediaMetadata.METADATA_KEY_DURATION);
        if (dur > 0) pos = Math.min(pos, dur);
        try {
            return new JSONObject()
                    .put("title", text(m, MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE))
                    .put("artist", text(m, MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_ALBUM_ARTIST))
                    .put("playing", isPlaying(s)).put("pos", pos).put("dur", dur).toString();
        } catch (JSONException e) {
            return "null";
        }
    }

    @JavascriptInterface public String artwork() {
        MediaController p = player();
        MediaMetadata m = p == null ? null : p.getMetadata();
        if (m == null) return "";
        Bitmap art = m.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (art == null) art = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (art == null) art = m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        if (art == null) return "";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Bitmap.createScaledBitmap(art, 160, 160, true).compress(Bitmap.CompressFormat.JPEG, 80, out);
        return "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }

    @JavascriptInterface public void playPause() {
        MediaController p = player();
        if (p == null) return;
        PlaybackState s = p.getPlaybackState();
        if (s != null && isPlaying(s)) p.getTransportControls().pause();
        else p.getTransportControls().play();
    }

    @JavascriptInterface public void next() {
        MediaController p = player();
        if (p != null) p.getTransportControls().skipToNext();
    }

    @JavascriptInterface public void previous() {
        MediaController p = player();
        if (p != null) p.getTransportControls().skipToPrevious();
    }

    // ---- the AOD screen

    @JavascriptInterface public void close() { a.runOnUiThread(a::finish); }

    // ---- the app screen

    @JavascriptInterface public String status() {
        try {
            return new JSONObject()
                    .put("on", a.getSharedPreferences("aod", Context.MODE_PRIVATE).getBoolean("on", false))
                    .put("overlay", Settings.canDrawOverlays(a))
                    .put("music", a.getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(listener()))
                    .toString();
        } catch (JSONException e) {
            return "null";
        }
    }

    @JavascriptInterface public void setOn(boolean on) {
        if (!on) AodService.stop(a);
        else if (Settings.canDrawOverlays(a)) AodService.start(a);
    }

    @JavascriptInterface public void openOverlay() {
        a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.getPackageName())));
    }

    @JavascriptInterface public void openAppSettings() {
        a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName())));
    }

    @JavascriptInterface public void openMusicAccess() {
        a.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
    }
}
