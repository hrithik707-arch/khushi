package com.khushi.ai;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.util.Calendar;

// Raat ke 10 baje Do Not Disturb (poora silent) ON, subah ke 4 baje (brahma muhurat se pehle) OFF.
public class DndScheduler {
    static final String PREFS = "khushi_dnd";
    static final String ACT_ON = "com.khushi.ai.DND_ON";
    static final String ACT_OFF = "com.khushi.ai.DND_OFF";

    public static boolean hasAccess(Context c) {
        if (Build.VERSION.SDK_INT < 23) return false;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        return nm != null && nm.isNotificationPolicyAccessGranted();
    }

    // on=true: poora silent (koi awaaz / notification nahi), on=false: normal
    public static void apply(Context c, boolean on) {
        if (!hasAccess(c)) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.setInterruptionFilter(on ? NotificationManager.INTERRUPTION_FILTER_NONE : NotificationManager.INTERRUPTION_FILTER_ALL);
    }

    public static void schedule(Context c, int onH, int onM, int offH, int offM) {
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().putBoolean("enabled", true).putInt("onH", onH).putInt("onM", onM)
                .putInt("offH", offH).putInt("offM", offM).apply();
        setAlarm(c, ACT_ON, onH, onM);
        setAlarm(c, ACT_OFF, offH, offM);
        // Pehli baar access milte hi, agar abhi raat ka time hai to turant silent kar do
        if (hasAccess(c) && !sp.getBoolean("applied", false)) {
            sp.edit().putBoolean("applied", true).apply();
            if (inWindow(onH, onM, offH, offM)) apply(c, true);
        }
    }

    public static void cancel(Context c) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("enabled", false).apply();
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.cancel(pi(c, ACT_ON));
        am.cancel(pi(c, ACT_OFF));
    }

    public static void rescheduleFromPrefs(Context c) {
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!sp.getBoolean("enabled", false)) return;
        setAlarm(c, ACT_ON, sp.getInt("onH", 22), sp.getInt("onM", 0));
        setAlarm(c, ACT_OFF, sp.getInt("offH", 4), sp.getInt("offM", 0));
    }

    // Kya abhi (on -> off) ke beech ka time hai (raat 10 se subah 4)
    static boolean inWindow(int onH, int onM, int offH, int offM) {
        Calendar n = Calendar.getInstance();
        int now = n.get(Calendar.HOUR_OF_DAY) * 60 + n.get(Calendar.MINUTE);
        int a = onH * 60 + onM, b = offH * 60 + offM;
        return a <= b ? (now >= a && now < b) : (now >= a || now < b);
    }

    private static PendingIntent pi(Context c, String act) {
        Intent i = new Intent(c, DndReceiver.class);
        i.setAction(act);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getBroadcast(c, ACT_ON.equals(act) ? 7101 : 7102, i, flags);
    }

    static void setAlarm(Context c, String act, int h, int m) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, h);
        cal.set(Calendar.MINUTE, m);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis() + 1000) cal.add(Calendar.DAY_OF_YEAR, 1);
        long t = cal.getTimeInMillis();
        PendingIntent p = pi(c, act);
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
            } else if (Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, t, p);
            }
        } catch (Exception e) {
            am.set(AlarmManager.RTC_WAKEUP, t, p);
        }
    }
}
