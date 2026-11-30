package com.khushi.ai;

import android.app.Notification;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import org.json.JSONArray;
import org.json.JSONObject;

// WhatsApp ki aayi hui notifications ko yaad rakhta hai, taaki Khushi padh ke bata sake.
public class WaNotifListener extends NotificationListenerService {
    static final String PREFS = "khushi_wa";
    static final String KEY = "inbox";

    @Override
    public void onListenerConnected() {
        try {
            StatusBarNotification[] a = getActiveNotifications();
            if (a != null) for (StatusBarNotification s : a) handle(this, s);
        } catch (Exception e) { }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        handle(this, sbn);
    }

    static synchronized void handle(Context c, StatusBarNotification sbn) {
        try {
            String pkg = sbn.getPackageName();
            if (!"com.whatsapp".equals(pkg) && !"com.whatsapp.w4b".equals(pkg)) return;
            Notification n = sbn.getNotification();
            if (n == null || n.extras == null) return;
            if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
            Bundle e = n.extras;
            CharSequence t = e.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence x = e.getCharSequence(Notification.EXTRA_TEXT);
            String title = t == null ? "" : t.toString().trim();
            String text = x == null ? "" : x.toString().trim();
            if (text.isEmpty()) return;
            String lt = text.toLowerCase();
            if (lt.contains("checking for new messages") || lt.matches("\\d+ new messages") || lt.matches("\\d+ messages from \\d+ chats")) return;
            long at = sbn.getPostTime();

            SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray old = new JSONArray(sp.getString(KEY, "[]"));
            JSONArray out = new JSONArray();
            long cutoff = System.currentTimeMillis() - 2L * 24 * 3600 * 1000;
            for (int i = 0; i < old.length(); i++) {
                JSONObject o = old.getJSONObject(i);
                if (o.getLong("at") < cutoff) continue;
                if (o.getLong("at") == at && o.getString("who").equals(title) && o.getString("text").equals(text)) return; // duplicate
                out.put(o);
            }
            JSONObject o = new JSONObject();
            o.put("who", title);
            o.put("text", text);
            o.put("at", at);
            out.put(o);
            // sirf aakhri 40 rakho
            JSONArray fin = new JSONArray();
            for (int i = Math.max(0, out.length() - 40); i < out.length(); i++) fin.put(out.get(i));
            sp.edit().putString(KEY, fin.toString()).apply();
        } catch (Exception ex) { }
    }
}
